package com.payment.backoffice.access.adapter.out.keycloak;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * The user directory at Keycloak ({@code app.access.keycloak.*}).
 *
 * @param issuerUri         the realm ({@code http://host/realms/backoffice}); the Admin API is
 *                          {@code http://host/admin/realms/backoffice}
 * @param adminClientId     confidential client with a service account allowed to manage users
 *                          ({@code realm-management}: {@code manage-users}, {@code view-users})
 * @param adminClientSecret its secret, from the environment (never committed)
 * @param loginClientId     the client the current password is checked with (the login client)
 */
@Validated
@ConfigurationProperties("app.access.keycloak")
record KeycloakDirectoryProperties(@NotBlank String issuerUri, @NotBlank String adminClientId,
                                   @NotBlank String adminClientSecret, @NotBlank String loginClientId) {

    String adminBaseUri() {
        return trim(issuerUri).replace("/realms/", "/admin/realms/");
    }

    String tokenUri() {
        return trim(issuerUri) + "/protocol/openid-connect/token";
    }

    String logoutUri() {
        return trim(issuerUri) + "/protocol/openid-connect/logout";
    }

    private static String trim(String uri) {
        return uri.endsWith("/") ? uri.substring(0, uri.length() - 1) : uri;
    }

    @Override
    public String toString() {
        return "KeycloakDirectoryProperties[issuerUri=" + issuerUri + ", adminClientId=" + adminClientId
                + ", adminClientSecret=***, loginClientId=" + loginClientId + "]";
    }
}
