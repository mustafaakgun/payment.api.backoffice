package com.payment.backoffice.access.application;

import com.payment.backoffice.access.application.port.in.AuthorityCommand;
import com.payment.backoffice.access.application.port.in.AuthorityView;
import com.payment.backoffice.access.application.port.in.ManageAuthoritiesUseCase;
import com.payment.backoffice.access.application.port.out.MenuCatalogStore;
import com.payment.backoffice.access.application.port.out.AuthorityStore;
import com.payment.backoffice.access.domain.MenuCatalog;
import com.payment.backoffice.access.domain.Authority;
import com.payment.common.core.exception.ConflictException;
import com.payment.common.core.exception.ResourceNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Authorities with their menu entries, checked against the menu catalog. A change applies to every holder at their
 * next request. Which endpoints an authority may call is kept with the endpoints ({@code EndpointAccessService}).
 */
@Service
class AuthorityManagementService implements ManageAuthoritiesUseCase {

    private static final Logger log = LoggerFactory.getLogger(AuthorityManagementService.class);

    private final AuthorityStore authorities;
    private final MenuCatalogStore catalogStore;
    private final AccessService access;
    private final TransactionTemplate readTx;
    private final TransactionTemplate writeTx;

    AuthorityManagementService(AuthorityStore authorities, MenuCatalogStore catalogStore, AccessService access,
                           PlatformTransactionManager transactionManager) {
        this.authorities = authorities;
        this.catalogStore = catalogStore;
        this.access = access;
        this.readTx = new TransactionTemplate(transactionManager);
        this.readTx.setReadOnly(true);
        this.writeTx = new TransactionTemplate(transactionManager);
    }

    @Override
    public AuthorityView create(String code, AuthorityCommand command) {
        AuthorityView view = writeTx.execute(status -> {
            MenuCatalog catalog = catalogStore.load();
            Authority authority = Authority.create(code, command.name(), command.description(),
                    menus(command), catalog);
            if (authorities.findByCode(authority.code()).isPresent()) {
                throw new ConflictException("access.authority-exists", "an authority with this code already exists");
            }
            return view(authorities.save(authority), 0);
        });
        log.info("Access authority created: {}", code);
        return view;
    }

    @Override
    public AuthorityView update(String code, AuthorityCommand command) {
        AuthorityView view = writeTx.execute(status -> {
            MenuCatalog catalog = catalogStore.load();
            Authority authority = load(code);
            authority.change(command.name(), command.description(), command.enabled(), menus(command),
                    command.version(), catalog);
            return view(authorities.save(authority), authorities.holderCounts().getOrDefault(code, 0L));
        });
        access.evictAll();
        log.info("Access authority changed: {}", code);
        return view;
    }

    @Override
    public List<AuthorityView> findAll() {
        return readTx.execute(status -> {
            Map<String, Long> counts = authorities.holderCounts();
            return authorities.findAll().stream().map(g -> view(g, counts.getOrDefault(g.code(), 0L))).toList();
        });
    }

    @Override
    public AuthorityView findByCode(String code) {
        return readTx.execute(status -> view(load(code), authorities.holderCounts().getOrDefault(code, 0L)));
    }

    private Authority load(String code) {
        return authorities.findByCode(code).orElseThrow(() -> new ResourceNotFoundException("Authority", code));
    }

    private static Set<String> menus(AuthorityCommand command) {
        return command.menus() == null ? Set.of() : command.menus();
    }

    private static AuthorityView view(Authority authority, long holderCount) {
        return new AuthorityView(authority.code(), authority.name(), authority.description(), authority.enabled(),
                authority.menus(), holderCount, authority.version());
    }
}
