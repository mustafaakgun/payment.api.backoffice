package com.payment.backoffice.auth.application.port.out;

import com.payment.backoffice.auth.domain.TokenClaims;

/** Verifies an access token issued by the identity provider and returns its claims. */
public interface AccessTokenReader {

    TokenClaims read(String accessToken);
}
