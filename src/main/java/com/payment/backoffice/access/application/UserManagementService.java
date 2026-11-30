package com.payment.backoffice.access.application;

import com.payment.backoffice.access.application.port.in.CreateUserCommand;
import com.payment.backoffice.access.application.port.in.CreatedUser;
import com.payment.backoffice.access.application.port.in.FindUsersQuery;
import com.payment.backoffice.access.application.port.in.ManageUsersUseCase;
import com.payment.backoffice.access.application.port.in.UserAuthorityCommand;
import com.payment.backoffice.access.application.port.in.MyAccountUseCase;
import com.payment.backoffice.access.application.port.in.UpdateUserCommand;
import com.payment.backoffice.access.application.port.in.UserView;
import com.payment.backoffice.access.application.port.out.AuthorityStore;
import com.payment.backoffice.access.application.port.out.BackofficeUserStore;
import com.payment.backoffice.access.application.port.out.IdentityDirectory;
import com.payment.backoffice.access.domain.Authority;
import com.payment.backoffice.access.domain.BackofficeUser;
import com.payment.backoffice.access.domain.UserAuthority;
import com.payment.backoffice.access.domain.TemporaryPassword;
import com.payment.backoffice.access.domain.UserSource;
import com.payment.common.core.exception.BusinessRuleException;
import com.payment.common.core.exception.ConflictException;
import com.payment.common.core.exception.ForbiddenOperationException;
import com.payment.common.core.exception.ResourceNotFoundException;
import com.payment.common.core.util.Guard;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Users, authorities and passwords. The identity provider is called outside the transactions; a new user is created
 * there first, so a failure leaves no backoffice row without an identity. Every change evicts the user's access.
 * <p>
 * Rules: nobody changes their own authorities or disables themselves, and the last administrator (an enabled user
 * with an open-ended {@value Authority#ADMIN} authority) stays one.
 */
@Service
class UserManagementService implements ManageUsersUseCase, FindUsersQuery, MyAccountUseCase {

    private static final Logger log = LoggerFactory.getLogger(UserManagementService.class);

    private final BackofficeUserStore users;
    private final AuthorityStore authorityStore;
    private final IdentityDirectory directory;
    private final AccessService access;
    private final TransactionTemplate readTx;
    private final TransactionTemplate writeTx;

    UserManagementService(BackofficeUserStore users, AuthorityStore authorityStore, IdentityDirectory directory,
                          AccessService access, PlatformTransactionManager transactionManager) {
        this.users = users;
        this.authorityStore = authorityStore;
        this.directory = directory;
        this.access = access;
        this.readTx = new TransactionTemplate(transactionManager);
        this.readTx.setReadOnly(true);
        this.writeTx = new TransactionTemplate(transactionManager);
    }

    @Override
    public CreatedUser create(CreateUserCommand command) {
        UserSource source = source(command.source());
        BackofficeUser user = BackofficeUser.register(command.username(), command.displayName(), command.email(),
                source);
        if (readTx.execute(status -> users.findByUsername(user.username()).isPresent())) {
            throw new ConflictException("access.user-exists", "a backoffice user with this name already exists");
        }
        String password = null;
        if (source == UserSource.LOCAL) {
            password = TemporaryPassword.generate();
            user.linkIdentity(directory.createUser(user.username(), user.displayName(), user.email(), password));
        } else {
            user.linkIdentity(directory.findUserId(user.username()).orElseThrow(() -> new BusinessRuleException(
                    "access.identity-not-found", "the directory has no user " + user.username())));
        }
        BackofficeUser saved = writeTx.execute(status -> users.save(user));
        log.info("Backoffice user created: {} ({})", saved.username(), source);
        return new CreatedUser(view(saved, List.of()), password);
    }

    @Override
    public UserView update(String username, UpdateUserCommand command, String actor) {
        if (!command.enabled()) {
            Guard.check(!username.equals(actor), "access.self-change", "you cannot disable yourself");
        }
        BackofficeUser saved = writeTx.execute(status -> {
            BackofficeUser user = load(username);
            boolean wasEnabled = user.enabled();
            user.change(command.displayName(), command.email(), command.enabled(), command.version());
            if (wasEnabled && !user.enabled()) {
                keepLastAdmin(username, users.authorities(username), List.of());
            }
            return users.save(user);
        });
        if (saved.keycloakId() != null && saved.source() == UserSource.LOCAL) {
            directory.setEnabled(saved.keycloakId(), saved.enabled());
        }
        access.evict(username);
        return readTx.execute(status -> view(saved, users.authorities(username)));
    }

    @Override
    public UserView replaceAuthorities(String username, List<UserAuthorityCommand> commands, String actor) {
        Guard.check(!username.equals(actor), "access.self-change", "you cannot change your own authorities");
        LocalDate today = LocalDate.now();
        List<UserAuthority> authorities = commands.stream()
                .map(c -> new UserAuthority(c.authority(), c.validFrom() != null ? c.validFrom() : today, c.validTo()))
                .toList();
        Set<String> seen = new HashSet<>();
        authorities.forEach(m -> Guard.check(seen.add(m.authorityCode()), "access.user-authority.duplicate",
                "authority " + m.authorityCode() + " is listed twice"));
        UserView view = writeTx.execute(status -> {
            BackofficeUser user = load(username);
            Set<String> known = new HashSet<>();
            authorityStore.findAll().forEach(g -> known.add(g.code()));
            authorities.forEach(m -> Guard.check(known.contains(m.authorityCode()), "access.unknown-authority",
                    "unknown authority: " + m.authorityCode()));
            keepLastAdmin(username, users.authorities(username), authorities);
            users.replaceAuthorities(username, authorities);
            return view(user, authorities);
        });
        access.evict(username);
        log.info("Authorities of {} replaced: {}", username, seen);
        return view;
    }

    @Override
    public String resetPassword(String username) {
        BackofficeUser user = readTx.execute(status -> load(username));
        user.requirePasswordChange();
        String password = TemporaryPassword.generate();
        directory.setPassword(user.keycloakId(), password);
        writeTx.executeWithoutResult(status -> {
            BackofficeUser current = load(username);
            current.requirePasswordChange();
            users.save(current);
        });
        access.evict(username);
        log.info("Temporary password issued for {}", username);
        return password;
    }

    @Override
    public void changePassword(String username, String currentPassword, String newPassword) {
        BackofficeUser user = readTx.execute(status -> load(username));
        Guard.check(user.source() == UserSource.LOCAL, "access.password-not-managed",
                "the password of a directory (LDAP) user is changed in the directory");
        Guard.check(!currentPassword.equals(newPassword), "access.password-unchanged",
                "the new password must differ from the current one");
        if (!directory.passwordMatches(username, currentPassword)) {
            throw new BusinessRuleException("access.wrong-password", "the current password is wrong");
        }
        directory.setPassword(user.keycloakId(), newPassword);
        writeTx.executeWithoutResult(status -> {
            BackofficeUser current = load(username);
            current.passwordChanged();
            users.save(current);
        });
        access.evict(username);
        log.info("Password changed by {}", username);
    }

    @Override
    public Page<UserView> find(String search, Pageable pageable) {
        return readTx.execute(status -> users.find(search == null || search.isBlank() ? null : search, pageable)
                .map(user -> view(user, users.authorities(user.username()))));
    }

    @Override
    public UserView findByUsername(String username) {
        return readTx.execute(status -> view(load(username), users.authorities(username)));
    }

    /**
     * The user is the last administrator and the change would end that: refused. An administrator is an enabled
     * user with an open-ended {@value Authority#ADMIN} authority valid today.
     */
    private void keepLastAdmin(String username, List<UserAuthority> before, List<UserAuthority> after) {
        LocalDate today = LocalDate.now();
        boolean adminBefore = before.stream()
                .anyMatch(m -> Authority.ADMIN.equals(m.authorityCode()) && m.isOpenEndedOn(today));
        if (!adminBefore) {
            return;
        }
        boolean adminAfter = after.stream()
                .anyMatch(m -> Authority.ADMIN.equals(m.authorityCode()) && m.isOpenEndedOn(today));
        List<String> admins = users.openEndedHolders(Authority.ADMIN, today);
        boolean othersRemain = admins.stream().anyMatch(other -> !other.equals(username));
        if (!adminAfter && !othersRemain) {
            throw new ForbiddenOperationException("access.last-admin",
                    "the last administrator cannot lose the " + Authority.ADMIN + " authority or be disabled");
        }
    }

    private BackofficeUser load(String username) {
        return users.findByUsername(username).orElseThrow(() -> new ResourceNotFoundException("User", username));
    }

    private static UserSource source(String source) {
        if (source == null || source.isBlank()) {
            return UserSource.LOCAL;
        }
        try {
            return UserSource.valueOf(source.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new BusinessRuleException("access.source.invalid", "source must be LOCAL or LDAP");
        }
    }

    private static UserView view(BackofficeUser user, List<UserAuthority> authorities) {
        return new UserView(user.username(), user.displayName(), user.email(), user.source().name(), user.enabled(),
                user.passwordChangeRequired(), user.lastLoginAt(), user.version(),
                authorities.stream()
                        .map(m -> new UserView.UserAuthorityView(m.authorityCode(), m.validFrom(), m.validTo()))
                        .toList());
    }
}
