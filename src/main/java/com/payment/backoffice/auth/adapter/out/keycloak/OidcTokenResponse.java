package com.payment.backoffice.auth.adapter.out.keycloak;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.payment.backoffice.auth.domain.IssuedTokens;

/** Token endpoint response of the identity provider (snake_case, as defined by RFC 6749). */
@JsonIgnoreProperties(ignoreUnknown = true)
record OidcTokenResponse(
        @JsonProperty("access_token") String accessToken,
        @JsonProperty("refresh_token") String refreshToken,
        @JsonProperty("expires_in") long expiresIn,
        @JsonProperty("refresh_expires_in") long refreshExpiresIn,
        @JsonProperty("token_type") String tokenType) {

    IssuedTokens toIssuedTokens() {
        return new IssuedTokens(accessToken, refreshToken, expiresIn, refreshExpiresIn);
    }
}
