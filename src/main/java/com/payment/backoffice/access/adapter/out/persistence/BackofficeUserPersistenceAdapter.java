package com.payment.backoffice.access.adapter.out.persistence;

import com.payment.backoffice.access.application.port.out.BackofficeUserStore;
import com.payment.backoffice.access.domain.BackofficeUser;
import com.payment.backoffice.access.domain.UserAuthority;
import com.payment.backoffice.access.domain.UserSource;
import com.payment.common.core.exception.ConflictException;
import com.payment.common.core.exception.ResourceNotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
class BackofficeUserPersistenceAdapter implements BackofficeUserStore {

    private final BackofficeUserRepository users;
    private final UserAuthorityRepository userAuthorities;
    private final AuthorityRepository authorityRows;

    BackofficeUserPersistenceAdapter(BackofficeUserRepository users, UserAuthorityRepository userAuthorities,
                                     AuthorityRepository authorityRows) {
        this.users = users;
        this.userAuthorities = userAuthorities;
        this.authorityRows = authorityRows;
    }

    @Override
    public Optional<BackofficeUser> findByUsername(String username) {
        return users.findByUsername(username).map(BackofficeUserPersistenceAdapter::toDomain);
    }

    @Override
    public Page<BackofficeUser> find(String search, Pageable pageable) {
        Page<BackofficeUserEntity> page = search == null ? users.findAll(pageable) : users.search(search, pageable);
        return page.map(BackofficeUserPersistenceAdapter::toDomain);
    }

    @Override
    public BackofficeUser save(BackofficeUser user) {
        BackofficeUserEntity entity;
        if (user.id() == null) {
            entity = new BackofficeUserEntity();
            entity.setUsername(user.username());
            entity.setSource(user.source().name());
        } else {
            entity = users.findById(user.id()).orElseThrow(() -> new ResourceNotFoundException("User", user.username()));
            if (!Objects.equals(entity.getVersion(), user.version())) {
                throw new ConflictException("access.version.stale", "the user was changed in the meantime");
            }
        }
        entity.setKeycloakId(user.keycloakId());
        entity.setDisplayName(user.displayName());
        entity.setEmail(user.email());
        entity.setEnabled(user.enabled());
        entity.setPasswordChangeRequired(user.passwordChangeRequired());
        entity.setCurrentSessionId(user.currentSessionId());
        entity.setLastLoginAt(user.lastLoginAt());
        return toDomain(users.saveAndFlush(entity));
    }

    @Override
    public List<UserAuthority> authorities(String username) {
        return users.findByUsername(username).map(user -> {
            Map<Long, String> codes = authorityCodes();
            return userAuthorities.findByUserId(user.getId()).stream()
                    .map(m -> new UserAuthority(codes.get(m.getAuthorityId()), m.getValidFrom(), m.getValidTo()))
                    .sorted(Comparator.comparing(UserAuthority::authorityCode))
                    .toList();
        }).orElse(List.of());
    }

    /** Keeps the rows of unchanged authorities (their history stays readable), updates periods, adds and removes rows. */
    @Override
    public void replaceAuthorities(String username, List<UserAuthority> authorities) {
        BackofficeUserEntity user = users.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User", username));
        Map<String, Long> ids = authorityRows.findAll().stream()
                .collect(Collectors.toMap(AuthorityEntity::getCode, AuthorityEntity::getId));
        Map<Long, UserAuthorityEntity> existing = userAuthorities.findByUserId(user.getId()).stream()
                .collect(Collectors.toMap(UserAuthorityEntity::getAuthorityId, Function.identity()));
        Map<Long, UserAuthority> wanted = new HashMap<>();
        authorities.forEach(m -> wanted.put(ids.get(m.authorityCode()), m));

        existing.forEach((authorityId, entity) -> {
            if (!wanted.containsKey(authorityId)) {
                userAuthorities.delete(entity);
            }
        });
        wanted.forEach((authorityId, userAuthority) -> {
            UserAuthorityEntity entity = existing.get(authorityId);
            if (entity == null) {
                entity = new UserAuthorityEntity();
                entity.setAuthorityId(authorityId);
                entity.setUserId(user.getId());
            }
            entity.setValidFrom(userAuthority.validFrom());
            entity.setValidTo(userAuthority.validTo());
            userAuthorities.save(entity);
        });
        userAuthorities.flush();
    }

    @Override
    public List<String> openEndedHolders(String authorityCode, LocalDate day) {
        return userAuthorities.openEndedHolders(authorityCode, day);
    }

    private Map<Long, String> authorityCodes() {
        return authorityRows.findAll().stream()
                .collect(Collectors.toMap(AuthorityEntity::getId, AuthorityEntity::getCode));
    }

    private static BackofficeUser toDomain(BackofficeUserEntity e) {
        return BackofficeUser.restore(e.getId(), e.getUsername(), e.getKeycloakId(), e.getDisplayName(), e.getEmail(),
                UserSource.valueOf(e.getSource()), Boolean.TRUE.equals(e.getEnabled()),
                Boolean.TRUE.equals(e.getPasswordChangeRequired()), e.getCurrentSessionId(), e.getLastLoginAt(),
                e.getVersion());
    }
}
