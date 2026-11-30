package com.payment.backoffice.access;

import com.payment.backoffice.BackofficeIntegrationTestBase;
import com.payment.backoffice.access.adapter.in.web.HandlerEndpoints;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The migrations' endpoint authorities against the code: every row names an endpoint of the code (a seed row with a
 * wrong path fails here), every endpoint of the access module is restricted, public endpoints are left out.
 */
class EndpointRegistryTest extends BackofficeIntegrationTestBase {

    @Autowired
    HandlerEndpoints handlerEndpoints;

    @Test
    @DisplayName("Every stored endpoint authority names an endpoint of the code; public endpoints are not in the code list")
    void storedAuthoritiesMatchTheCode() {
        List<String> inCode = inCode();
        List<String> stored = jdbc.queryForList("SELECT DISTINCT http_method || ' ' || path_pattern "
                + "FROM security.api_authorities WHERE app_name = 'backoffice-api'", String.class);

        assertThat(stored).isNotEmpty();
        assertThat(inCode).containsAll(stored);
        assertThat(inCode).noneMatch(key -> key.contains("/api/auth/"));
    }

    @Test
    @DisplayName("User, authority and endpoint management are restricted by the migrations")
    void accessEndpointsAreRestricted() {
        List<String> restricted = jdbc.queryForList("SELECT DISTINCT http_method || ' ' || path_pattern "
                + "FROM security.api_authorities WHERE app_name = 'backoffice-api'", String.class);
        assertThat(inCode().stream().filter(key -> key.contains(" /api/access/")))
                .isNotEmpty()
                .allSatisfy(key -> assertThat(restricted).contains(key));
    }

    private List<String> inCode() {
        return handlerEndpoints.all().stream().map(e -> e.httpMethod() + " " + e.pathPattern()).toList();
    }
}
