package com.payment.backoffice.auth.adapter.out.keycloak;

import com.payment.backoffice.auth.application.port.out.AccessTokenReader;
import com.payment.backoffice.auth.domain.TokenClaims;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.stereotype.Component;

/** {@link AccessTokenReader} with the resource server's {@link JwtDecoder} (same issuer, signature checked). */
@Component
class JwtAccessTokenReader implements AccessTokenReader {

    private final JwtDecoder jwtDecoder;

    JwtAccessTokenReader(JwtDecoder jwtDecoder) {
        this.jwtDecoder = jwtDecoder;
    }

    @Override
    public TokenClaims read(String accessToken) {
        Jwt jwt = jwtDecoder.decode(accessToken);
        return new TokenClaims(jwt.getSubject(), jwt.getClaimAsString("preferred_username"),
                jwt.getClaimAsString("sid"), jwt.getId(), jwt.getIssuedAt());
    }
}
