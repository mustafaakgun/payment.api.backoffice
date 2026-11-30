package com.payment.backoffice.access.application;

import com.payment.backoffice.access.AccessProperties;
import com.payment.backoffice.access.application.port.in.CheckEndpointsUseCase;
import com.payment.backoffice.access.application.port.in.CodeEndpoint;
import com.payment.backoffice.access.application.port.in.EndpointAuthorizationQuery;
import com.payment.backoffice.access.application.port.in.EndpointView;
import com.payment.backoffice.access.application.port.in.ManageEndpointsUseCase;
import com.payment.backoffice.access.application.port.out.ApiAuthorityStore;
import com.payment.backoffice.access.application.port.out.AuthorityStore;
import com.payment.backoffice.access.domain.ApiEndpoint;
import com.payment.backoffice.access.domain.Authority;
import com.payment.backoffice.access.domain.EndpointCheck;
import com.payment.common.core.exception.ResourceNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * The authorities of this application's endpoints ({@code security.api_authorities}; rows only for restricted
 * endpoints, the endpoints themselves come from the code). Every request reads them from a snapshot kept for
 * {@code app.access.cache-ttl}; a change through this application drops it at once, so it applies at the next request.
 */
@Service
class EndpointAccessService implements CheckEndpointsUseCase, EndpointAuthorizationQuery, ManageEndpointsUseCase {

    private static final Logger log = LoggerFactory.getLogger(EndpointAccessService.class);

    private final ApiAuthorityStore apiAuthorities;
    private final AuthorityStore authorityStore;
    private final Duration ttl;
    private final Clock clock;
    private final TransactionTemplate readTx;
    private final TransactionTemplate writeTx;
    private volatile Snapshot snapshot;

    EndpointAccessService(ApiAuthorityStore apiAuthorities, AuthorityStore authorityStore, AccessProperties properties,
                          PlatformTransactionManager transactionManager) {
        this.apiAuthorities = apiAuthorities;
        this.authorityStore = authorityStore;
        this.ttl = properties.cacheTtl();
        this.clock = Clock.systemDefaultZone();
        this.readTx = new TransactionTemplate(transactionManager);
        this.readTx.setReadOnly(true);
        this.writeTx = new TransactionTemplate(transactionManager);
    }

    @Override
    public void check(List<CodeEndpoint> inCode) {
        EndpointCheck check = EndpointCheck.of(snapshot().byKey().values(),
                inCode.stream().map(e -> ApiEndpoint.key(e.httpMethod(), e.pathPattern())).toList());
        if (!check.stale().isEmpty()) {
            log.warn("Endpoint authorities of endpoints no longer in the code (a changed path is open until it is "
                    + "restricted again; clear them in the endpoints page): {}", check.stale());
        }
        if (!check.closed().isEmpty()) {
            log.warn("Access endpoints without authorities, closed to everyone until a migration names an authority: {}",
                    check.closed());
        }
        if (!check.unrestricted().isEmpty()) {
            log.warn("Endpoints open to every backoffice user (no row in security.api_authorities): {}",
                    check.unrestricted());
        }
        log.info("Endpoints checked: {} in the code, {} restricted", inCode.size(), snapshot().byKey().size());
    }

    @Override
    public boolean allows(String httpMethod, String pathPattern, Collection<String> authorities) {
        ApiEndpoint endpoint = snapshot().byKey().get(ApiEndpoint.key(httpMethod, pathPattern));
        if (endpoint == null) {
            return !ApiEndpoint.isProtected(pathPattern);
        }
        return endpoint.allows(authorities);
    }

    @Override
    public List<String> allowedRestricted(Collection<String> authorities) {
        return snapshot().byKey().values().stream()
                .filter(e -> e.isRestricted() && e.allows(authorities))
                .map(ApiEndpoint::key)
                .sorted()
                .toList();
    }

    @Override
    public List<EndpointView> find(List<CodeEndpoint> inCode, Boolean restricted) {
        Map<String, ApiEndpoint> stored = readTx.execute(status -> byKey(apiAuthorities.findAll()));
        List<EndpointView> views = new ArrayList<>();
        for (CodeEndpoint code : inCode) {
            ApiEndpoint endpoint = stored.remove(ApiEndpoint.key(code.httpMethod(), code.pathPattern()));
            views.add(view(endpoint == null ? ApiEndpoint.of(code.httpMethod(), code.pathPattern(), Set.of()) : endpoint,
                    code.handler(), true));
        }
        stored.values().forEach(endpoint -> views.add(view(endpoint, null, false)));
        return views.stream()
                .filter(v -> restricted == null || !v.authorities().isEmpty() == restricted)
                .sorted(Comparator.comparing(EndpointView::pathPattern).thenComparing(EndpointView::httpMethod))
                .toList();
    }

    @Override
    public EndpointView replaceAuthorities(List<CodeEndpoint> inCode, String httpMethod, String pathPattern,
                                           Set<String> authorities) {
        CodeEndpoint code = inCode.stream()
                .filter(e -> e.httpMethod().equals(httpMethod) && e.pathPattern().equals(pathPattern))
                .findFirst().orElse(null);
        EndpointView view = writeTx.execute(status -> {
            Optional<ApiEndpoint> stored = apiAuthorities.find(httpMethod, pathPattern);
            if (code == null && (stored.isEmpty() || !authorities.isEmpty())) {
                throw new ResourceNotFoundException("Endpoint", ApiEndpoint.key(httpMethod, pathPattern));
            }
            ApiEndpoint endpoint = stored.orElseGet(() -> ApiEndpoint.of(httpMethod, pathPattern, Set.of()));
            Set<String> knownAuthorities = authorityStore.findAll().stream().map(Authority::code)
                    .collect(Collectors.toSet());
            endpoint.replaceAuthorities(authorities, knownAuthorities);
            apiAuthorities.replace(httpMethod, pathPattern, endpoint.authorities());
            return view(endpoint, code == null ? null : code.handler(), code != null);
        });
        evict();
        log.info("Endpoint authorities changed: {} {} -> {}", httpMethod, pathPattern, view.authorities());
        return view;
    }

    /** The next request reads the authorities again. */
    void evict() {
        snapshot = null;
    }

    private Snapshot snapshot() {
        Instant now = clock.instant();
        Snapshot current = snapshot;
        if (current != null && current.until().isAfter(now)) {
            return current;
        }
        Map<String, ApiEndpoint> byKey = readTx.execute(status -> byKey(apiAuthorities.findAll()));
        Snapshot loaded = new Snapshot(Map.copyOf(byKey), now.plus(ttl));
        snapshot = loaded;
        return loaded;
    }

    private static Map<String, ApiEndpoint> byKey(List<ApiEndpoint> endpoints) {
        return endpoints.stream().collect(Collectors.toMap(ApiEndpoint::key, Function.identity(), (a, b) -> a,
                HashMap::new));
    }

    private static EndpointView view(ApiEndpoint e, String handler, boolean inCode) {
        return new EndpointView(e.httpMethod(), e.pathPattern(), handler, inCode, e.isProtected(), e.authorities());
    }

    private record Snapshot(Map<String, ApiEndpoint> byKey, Instant until) {
    }
}
