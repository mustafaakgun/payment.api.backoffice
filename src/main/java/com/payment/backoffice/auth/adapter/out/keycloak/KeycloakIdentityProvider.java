package com.payment.backoffice.auth.adapter.out.keycloak;

import com.payment.backoffice.auth.AuthProperties;
import com.payment.backoffice.auth.application.AuthExceptions.IdentityProviderUnavailableException;
import com.payment.backoffice.auth.application.AuthExceptions.InvalidCredentialsException;
import com.payment.backoffice.auth.application.AuthExceptions.InvalidRefreshTokenException;
import com.payment.backoffice.auth.application.port.out.IdentityProvider;
import com.payment.backoffice.auth.domain.IssuedTokens;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;

import java.util.function.Supplier;

/** {@link IdentityProvider} on Keycloak's OpenID Connect endpoints. */
@Component
class KeycloakIdentityProvider implements IdentityProvider {

    private static final Logger log = LoggerFactory.getLogger(KeycloakIdentityProvider.class);

    private final OidcTokenClient client;
    private final AuthProperties properties;

    KeycloakIdentityProvider(OidcTokenClient client, AuthProperties properties) {
        this.client = client;
        this.properties = properties;
    }

    @Override
    public IssuedTokens passwordGrant(String username, String password) {
        MultiValueMap<String, String> form = clientForm("password");
        form.add("username", username);
        form.add("password", password);
        form.add("scope", "openid");
        return call(() -> client.token(form), InvalidCredentialsException::new).toIssuedTokens();
    }

    @Override
    public IssuedTokens refreshGrant(String refreshToken) {
        MultiValueMap<String, String> form = clientForm("refresh_token");
        form.add("refresh_token", refreshToken);
        return call(() -> client.token(form), InvalidRefreshTokenException::new).toIssuedTokens();
    }

    @Override
    public void logout(String refreshToken) {
        MultiValueMap<String, String> form = clientForm(null);
        form.add("refresh_token", refreshToken);
        call(() -> {
            client.logout(form);
            return null;
        }, InvalidRefreshTokenException::new);
    }

    private MultiValueMap<String, String> clientForm(String grantType) {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        if (grantType != null) {
            form.add("grant_type", grantType);
        }
        form.add("client_id", properties.clientId());
        if (properties.hasClientSecret()) {
            form.add("client_secret", properties.clientSecret());
        }
        return form;
    }

    /**
     * Calls the provider and maps its errors: 400/401 (OAuth2 {@code invalid_grant}, ...) are the caller's
     * fault and become {@code rejected}; anything else (unreachable, 5xx, misconfigured client) is a 503.
     */
    private <T> T call(Supplier<T> action, Supplier<? extends RuntimeException> rejected) {
        try {
            return action.get();
        } catch (HttpClientErrorException ex) {
            if (ex.getStatusCode().isSameCodeAs(HttpStatus.BAD_REQUEST)
                    || ex.getStatusCode().isSameCodeAs(HttpStatus.UNAUTHORIZED)) {
                log.debug("Identity provider rejected the request: {} {}", ex.getStatusCode(),
                        ex.getResponseBodyAsString());
                throw rejected.get();
            }
            throw new IdentityProviderUnavailableException(
                    "Identity provider answered " + ex.getStatusCode() + ": " + ex.getResponseBodyAsString(), ex);
        } catch (RestClientException ex) {
            throw new IdentityProviderUnavailableException("Identity provider call failed: " + ex.getMessage(), ex);
        }
    }
}
