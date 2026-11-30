package com.payment.backoffice.auth.application.port.out;

import com.payment.backoffice.auth.domain.IssuedTokens;

/**
 * The OpenID Connect provider (Keycloak). Implementations map the provider's errors to
 * {@link com.payment.backoffice.auth.application.AuthExceptions}: a rejected grant to the "invalid" exceptions, anything else
 * (unreachable, 5xx, misconfiguration) to {@code IdentityProviderUnavailableException}.
 */
public interface IdentityProvider {

    IssuedTokens passwordGrant(String username, String password);

    IssuedTokens refreshGrant(String refreshToken);

    void logout(String refreshToken);
}
