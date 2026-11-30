package com.payment.backoffice.access.domain;

import com.payment.common.core.exception.ApplicationException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ApiEndpointTest {

    static final Set<String> AUTHORITIES = Set.of("ITEM_READ", "ITEM_MANAGE");

    @Test
    @DisplayName("Without authorities open to every user who may work; with authorities any one of them allows")
    void allows() {
        ApiEndpoint items = ApiEndpoint.of("GET", "/api/sample-items", Set.of());
        assertThat(items.allows(Set.of())).isTrue();

        items.replaceAuthorities(Set.of("auth:ITEM_READ", "auth:ITEM_MANAGE"), AUTHORITIES);
        assertThat(items.allows(Set.of("auth:ITEM_MANAGE", "backoffice:user"))).isTrue();
        assertThat(items.allows(Set.of("auth:OTHER"))).isFalse();
        assertThat(items.allows(Set.of())).isFalse();
    }

    @Test
    @DisplayName("The access module's endpoints: closed without authorities, changed by migrations only")
    void protectedEndpoints() {
        ApiEndpoint users = ApiEndpoint.of("GET", "/api/access/users", Set.of());
        assertThat(users.isProtected()).isTrue();
        assertThat(users.allows(Set.of("auth:ITEM_READ"))).isFalse();
        assertThatThrownBy(() -> users.replaceAuthorities(Set.of("auth:ITEM_READ"), AUTHORITIES))
                .extracting(e -> ((ApplicationException) e).getCode()).isEqualTo("access.endpoints.protected");
    }

    @Test
    @DisplayName("Authorities are auth:<CODE> of existing authorities")
    void replaceAuthorities_checks() {
        ApiEndpoint items = ApiEndpoint.of("POST", "/api/sample-items", Set.of());
        assertThatThrownBy(() -> items.replaceAuthorities(Set.of("ITEM_READ"), AUTHORITIES))
                .extracting(e -> ((ApplicationException) e).getCode()).isEqualTo("access.authority.invalid");
        assertThatThrownBy(() -> items.replaceAuthorities(Set.of("auth:NOBODY"), AUTHORITIES))
                .extracting(e -> ((ApplicationException) e).getCode()).isEqualTo("access.unknown-authority");
    }
}
