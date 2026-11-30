package com.payment.backoffice.access.adapter.out.persistence;

import com.payment.backoffice.access.ApplicationNameProperties;
import com.payment.backoffice.access.application.port.out.ApiAuthorityStore;
import com.payment.backoffice.access.domain.ApiEndpoint;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

/** This application's rows ({@code app_name} = {@code spring.application.name}) of {@code security.api_authorities}. */
@Component
class ApiAuthorityPersistenceAdapter implements ApiAuthorityStore {

    private final ApiAuthorityRepository rows;
    private final String appName;

    ApiAuthorityPersistenceAdapter(ApiAuthorityRepository rows, ApplicationNameProperties application) {
        this.rows = rows;
        this.appName = Objects.requireNonNull(application.name(), "spring.application.name");
    }

    @Override
    public List<ApiEndpoint> findAll() {
        Map<String, List<ApiAuthorityEntity>> byKey = rows.findByAppName(appName).stream()
                .collect(Collectors.groupingBy(r -> ApiEndpoint.key(r.getHttpMethod(), r.getPathPattern()),
                        LinkedHashMap::new, Collectors.toList()));
        return byKey.values().stream().map(ApiAuthorityPersistenceAdapter::toDomain).toList();
    }

    @Override
    public Optional<ApiEndpoint> find(String httpMethod, String pathPattern) {
        List<ApiAuthorityEntity> found = rows.findByAppNameAndHttpMethodAndPathPattern(appName, httpMethod,
                pathPattern);
        return found.isEmpty() ? Optional.empty() : Optional.of(toDomain(found));
    }

    /** Rows that stay the same are kept, so the change history shows only what changed. */
    @Override
    public void replace(String httpMethod, String pathPattern, Set<String> authorities) {
        List<ApiAuthorityEntity> present = rows.findByAppNameAndHttpMethodAndPathPattern(appName, httpMethod,
                pathPattern);
        present.stream().filter(r -> !authorities.contains(r.getAuthority())).forEach(rows::delete);
        Set<String> kept = present.stream().map(ApiAuthorityEntity::getAuthority).collect(Collectors.toSet());
        authorities.stream().filter(a -> !kept.contains(a))
                .forEach(a -> rows.save(new ApiAuthorityEntity(appName, httpMethod, pathPattern, a)));
        rows.flush();
    }

    private static ApiEndpoint toDomain(List<ApiAuthorityEntity> endpointRows) {
        ApiAuthorityEntity first = endpointRows.getFirst();
        Set<String> authorities = endpointRows.stream().map(ApiAuthorityEntity::getAuthority)
                .collect(Collectors.toCollection(TreeSet::new));
        return ApiEndpoint.of(first.getHttpMethod(), first.getPathPattern(), authorities);
    }
}
