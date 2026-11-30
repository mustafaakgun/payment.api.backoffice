package com.payment.backoffice.access.application;

import com.payment.backoffice.access.AccessProperties;
import com.payment.backoffice.access.application.port.in.CurrentAccess;
import com.payment.backoffice.access.application.port.in.EvictAccessUseCase;
import com.payment.backoffice.access.application.port.in.FindMenuQuery;
import com.payment.backoffice.access.application.port.in.MenuItemView;
import com.payment.backoffice.access.application.port.in.ResolveAccessQuery;
import com.payment.backoffice.access.application.port.in.MenuCatalogView;
import com.payment.backoffice.access.application.port.in.UserSessionsUseCase;
import com.payment.backoffice.access.application.port.out.MenuCatalogStore;
import com.payment.backoffice.access.application.port.out.AuthorityStore;
import com.payment.backoffice.access.application.port.out.BackofficeUserStore;
import com.payment.backoffice.access.domain.MenuCatalog;
import com.payment.backoffice.access.domain.Authority;
import com.payment.backoffice.access.domain.BackofficeUser;
import com.payment.backoffice.access.domain.MenuNode;
import com.payment.backoffice.access.domain.Menu;
import com.payment.backoffice.access.domain.UserAccess;
import com.payment.common.core.exception.ForbiddenOperationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * The access of every request: user, the authorities held today, kept per user for {@code app.access.cache-ttl}.
 * Changes evict the cache entry (or all of them) at once, so a change of an authority or of who holds it applies at the user's next
 * request; the session check uses the same entry, which a login evicts.
 */
@Service
class AccessService implements UserSessionsUseCase, ResolveAccessQuery, FindMenuQuery, EvictAccessUseCase {

    private static final Logger log = LoggerFactory.getLogger(AccessService.class);

    private final BackofficeUserStore users;
    private final AuthorityStore authorities;
    private final MenuCatalogStore catalogStore;
    private final Duration ttl;
    private final Clock clock;
    private final TransactionTemplate readTx;
    private final TransactionTemplate writeTx;
    private final EndpointAccessService endpoints;
    private final Map<String, Cached> cache = new ConcurrentHashMap<>();

    AccessService(BackofficeUserStore users, AuthorityStore authorities, MenuCatalogStore catalogStore,
                  EndpointAccessService endpoints, AccessProperties properties,
                  PlatformTransactionManager transactionManager) {
        this.users = users;
        this.endpoints = endpoints;
        this.authorities = authorities;
        this.catalogStore = catalogStore;
        this.ttl = properties.cacheTtl();
        this.clock = Clock.systemDefaultZone();
        this.readTx = new TransactionTemplate(transactionManager);
        this.readTx.setReadOnly(true);
        this.writeTx = new TransactionTemplate(transactionManager);
    }

    @Override
    public void loginStarted(String username, String sessionId) {
        writeTx.executeWithoutResult(status -> {
            BackofficeUser user = users.findByUsername(username == null ? "" : username)
                    .filter(BackofficeUser::enabled)
                    .orElseThrow(() -> new ForbiddenOperationException("access.not-a-backoffice-user",
                            "This account may not use the backoffice"));
            user.startSession(sessionId, clock.instant());
            users.save(user);
        });
        evict(username);
        log.info("Backoffice session started: {}", username);
    }

    @Override
    public boolean isCurrent(String username, String sessionId) {
        return username != null && load(username).map(a -> a.user().isCurrentSession(sessionId)).orElse(false);
    }

    @Override
    public Optional<CurrentAccess> resolve(String username) {
        return load(username).map(AccessService::view);
    }

    @Override
    public List<MenuItemView> menu(String username) {
        return load(username)
                .map(access -> loadCatalog().menuFor(access.menus()).stream()
                        .map(AccessService::menuItem).toList())
                .orElse(List.of());
    }

    @Override
    public MenuCatalogView catalog() {
        MenuCatalog catalog = loadCatalog();
        return new MenuCatalogView(catalogNodes(catalog, null));
    }

    @Override
    public Set<String> menuKeys() {
        return loadCatalog().menus().stream().map(Menu::key).collect(Collectors.toSet());
    }

    @Override
    public void evictAll() {
        cache.clear();
        endpoints.evict();
        log.info("Access cache cleared");
    }

    void evict(String username) {
        if (username != null) {
            cache.remove(username);
        }
    }

    MenuCatalog loadCatalog() {
        return readTx.execute(status -> catalogStore.load());
    }

    private Optional<UserAccess> load(String username) {
        Instant now = clock.instant();
        Cached cached = cache.get(username);
        if (cached != null && cached.until().isAfter(now)) {
            return cached.access();
        }
        Optional<UserAccess> access = readTx.execute(status -> users.findByUsername(username).map(user -> {
            Map<String, Authority> byCode = authorities.findAll().stream()
                    .collect(Collectors.toMap(Authority::code, Function.identity()));
            return UserAccess.of(user, users.authorities(username), byCode, LocalDate.now(clock));
        }));
        cache.put(username, new Cached(Objects.requireNonNull(access), now.plus(ttl)));
        return access;
    }

    private static CurrentAccess view(UserAccess access) {
        BackofficeUser user = access.user();
        return new CurrentAccess(user.username(), user.displayName(), user.enabled(), user.passwordChangeRequired(),
                user.currentSessionId(),
                access.authorities().stream()
                        .map(g -> new CurrentAccess.AuthorityGrant(g.code(), g.name(), g.validTo())).toList(),
                access.menus(), access.endpointAuthorities());
    }

    private static MenuItemView menuItem(MenuNode node) {
        Menu menu = node.menu();
        return new MenuItemView(menu.key(), menu.titleKey(), menu.route(), menu.icon(), menu.management(),
                node.readOnly(), node.children().stream().map(AccessService::menuItem).toList());
    }

    private static List<MenuCatalogView.CatalogNode> catalogNodes(MenuCatalog catalog, String parentKey) {
        return catalog.menus().stream()
                .filter(menu -> Objects.equals(parentKey, menu.parentKey()))
                .map(menu -> new MenuCatalogView.CatalogNode(menu.key(), menu.kind().name(),
                        menu.titleKey(), menu.route(), menu.icon(), menu.management(),

                        catalogNodes(catalog, menu.key())))
                .toList();
    }

    private record Cached(Optional<UserAccess> access, Instant until) {
    }
}
