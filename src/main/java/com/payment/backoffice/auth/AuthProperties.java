package com.payment.backoffice.auth;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

/**
 * Login API settings ({@code app.auth.*}).
 *
 * @param issuerUri    OpenID Connect issuer (same issuer the resource server trusts); the token and logout
 *                     endpoints are {@code <issuerUri>/protocol/openid-connect/...}
 * @param clientId     client the backend logs users in with (must allow the password grant)
 * @param clientSecret secret of a confidential client; empty for a public client
 * @param auditRetention how long login audit rows are kept (sessions: after their refresh token expired;
 *                       failed logins: after they happened)
 */
@Validated
@ConfigurationProperties("app.auth")
public record AuthProperties(@NotBlank String issuerUri, @NotBlank String clientId, String clientSecret,
                             @DefaultValue("P90D") Duration auditRetention) {

    public boolean hasClientSecret() {
        return clientSecret != null && !clientSecret.isBlank();
    }
}
