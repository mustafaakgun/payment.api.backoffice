package com.payment.backoffice.access.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class EndpointCheckTest {

    @Test
    @DisplayName("Stored authorities of endpoints no longer in the code; open and closed endpoints of the code")
    void check() {
        EndpointCheck check = EndpointCheck.of(List.of(
                        ApiEndpoint.of("GET", "/api/sample-items", Set.of("auth:ADMIN")),
                        ApiEndpoint.of("GET", "/api/old", Set.of("auth:ADMIN")),
                        ApiEndpoint.of("GET", "/api/access/users", Set.of("auth:ADMIN"))),
                List.of("GET /api/sample-items", "GET /api/access/users", "POST /api/sample-items", "GET /api/access/new"));

        assertThat(check.stale()).containsExactly("GET /api/old");
        assertThat(check.unrestricted()).containsExactly("POST /api/sample-items");
        assertThat(check.closed()).containsExactly("GET /api/access/new");
    }
}
