package com.payment.backoffice.auth.domain;

/** Tokens issued by the identity provider. {@code refreshToken} may be absent on a refresh. */
public record IssuedTokens(String accessToken, String refreshToken, long expiresIn, long refreshExpiresIn) {

    @Override
    public String toString() {
        return "IssuedTokens[accessToken=***, refreshToken=***, expiresIn=" + expiresIn + ", refreshExpiresIn="
                + refreshExpiresIn + "]";
    }
}
