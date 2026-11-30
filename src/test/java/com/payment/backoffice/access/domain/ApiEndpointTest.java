package com.payment.backoffice.access.domain;

import com.payment.common.core.exception.ApplicationException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ApiEndpointTest {

    static final Set<String> AUTHORITIES = Set.of("PRODUCT_READ", "PRODUCT_MANAGE");

    @Test
    @DisplayName("Without authorities open to every user who may work; with authorities any one of them allows")
    void allows() {
        ApiEndpoint products = ApiEndpoint.of("GET", "/api/products", Set.of());
        assertThat(products.allows(Set.of())).isTrue();

        products.replaceAuthorities(Set.of("auth:PRODUCT_READ", "auth:PRODUCT_MANAGE"), AUTHORITIES);
        assertThat(products.allows(Set.of("auth:PRODUCT_MANAGE", "backoffice:user"))).isTrue();
        assertThat(products.allows(Set.of("auth:OTHER"))).isFalse();
        assertThat(products.allows(Set.of())).isFalse();
    }

    @Test
    @DisplayName("The access module's endpoints: closed without authorities, changed by migrations only")
    void protectedEndpoints() {
        ApiEndpoint users = ApiEndpoint.of("GET", "/api/access/users", Set.of());
        assertThat(users.isProtected()).isTrue();
        assertThat(users.allows(Set.of("auth:PRODUCT_READ"))).isFalse();
        assertThatThrownBy(() -> users.replaceAuthorities(Set.of("auth:PRODUCT_READ"), AUTHORITIES))
                .extracting(e -> ((ApplicationException) e).getCode()).isEqualTo("access.endpoints.protected");
    }

    @Test
    @DisplayName("Authorities are auth:<CODE> of existing authorities")
    void replaceAuthorities_checks() {
        ApiEndpoint products = ApiEndpoint.of("POST", "/api/products", Set.of());
        assertThatThrownBy(() -> products.replaceAuthorities(Set.of("PRODUCT_READ"), AUTHORITIES))
                .extracting(e -> ((ApplicationException) e).getCode()).isEqualTo("access.authority.invalid");
        assertThatThrownBy(() -> products.replaceAuthorities(Set.of("auth:NOBODY"), AUTHORITIES))
                .extracting(e -> ((ApplicationException) e).getCode()).isEqualTo("access.unknown-authority");
    }
}
