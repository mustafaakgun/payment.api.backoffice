package com.payment.backoffice.access.adapter.in.security;

import com.payment.backoffice.access.application.port.in.CurrentAccess;
import com.payment.backoffice.access.application.port.in.ResolveAccessQuery;
import com.payment.backoffice.access.security.Authorities;
import com.payment.backoffice.access.security.SessionReplacedException;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Turns a validated Keycloak token into the backoffice's authorities: not from the token's roles but from the
 * user's authorities in this application's schema (cached briefly), so a change applies at the next request.
 * <ul>
 *   <li>unknown or disabled user: no authority at all (every endpoint 403);</li>
 *   <li>token of a replaced session (a later login of the same user): 401 {@code auth.session-replaced};</li>
 *   <li>else {@value Authorities#USER} and {@code auth:<CODE>} per authority of today (what the endpoints name) -
 *       while the password must be changed only {@value Authorities#USER} and
 *       {@value Authorities#PASSWORD_CHANGE_REQUIRED}.</li>
 * </ul>
 * The principal name is the user name ({@code preferred_username}).
 */
@Component
class BackofficeAuthenticationConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    static final String USERNAME_CLAIM = "preferred_username";
    static final String SESSION_CLAIM = "sid";

    private final ResolveAccessQuery access;

    BackofficeAuthenticationConverter(ResolveAccessQuery access) {
        this.access = access;
    }

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        String username = jwt.getClaimAsString(USERNAME_CLAIM);
        if (username == null || username.isBlank()) {
            return new JwtAuthenticationToken(jwt, List.of(), jwt.getSubject());
        }
        Optional<CurrentAccess> current = access.resolve(username);
        if (current.isEmpty() || !current.get().enabled()) {
            return new JwtAuthenticationToken(jwt, List.of(), username);
        }
        String sessionId = jwt.getClaimAsString(SESSION_CLAIM);
        if (sessionId == null || !sessionId.equals(current.get().currentSessionId())) {
            throw new SessionReplacedException();
        }
        return new JwtAuthenticationToken(jwt, authorities(current.get()), username);
    }

    private static List<GrantedAuthority> authorities(CurrentAccess access) {
        List<GrantedAuthority> authorities = new ArrayList<>();
        authorities.add(new SimpleGrantedAuthority(Authorities.USER));
        if (access.passwordChangeRequired()) {
            authorities.add(new SimpleGrantedAuthority(Authorities.PASSWORD_CHANGE_REQUIRED));
        }
        access.endpointAuthorities().forEach(authority -> authorities.add(new SimpleGrantedAuthority(authority)));

        return authorities;
    }
}
