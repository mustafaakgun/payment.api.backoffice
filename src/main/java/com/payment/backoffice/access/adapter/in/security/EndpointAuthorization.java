package com.payment.backoffice.access.adapter.in.security;

import com.payment.backoffice.access.adapter.in.web.HandlerEndpoints;
import com.payment.backoffice.access.application.port.in.EndpointAuthorizationQuery;
import com.payment.backoffice.access.security.Authorities;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.authorization.AuthorizationResult;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * The rule of every request that is not public ({@code SecurityConfig}: {@code anyRequest().access(...)}):
 * <ol>
 *   <li>a token of an enabled backoffice user ({@value Authorities#USER}), else 401 without a token, 403 with one;</li>
 *   <li>a user who must change the password first: only {@value #SELF_PATH}/**;</li>
 *   <li>the endpoint's authorities ({@code security.api_authorities}): none = open (the access module's own endpoints:
 *       closed), else any one of them.</li>
  * </ol>
 */
@Component
class EndpointAuthorization implements AuthorizationManager<RequestAuthorizationContext> {

    static final String SELF_PATH = "/api/me";

    private static final AuthorizationDecision GRANTED = new AuthorizationDecision(true);
    private static final AuthorizationDecision DENIED = new AuthorizationDecision(false);

    private final HandlerEndpoints handlerEndpoints;
    private final EndpointAuthorizationQuery endpoints;

    EndpointAuthorization(HandlerEndpoints handlerEndpoints, EndpointAuthorizationQuery endpoints) {
        this.handlerEndpoints = handlerEndpoints;
        this.endpoints = endpoints;
    }

    @Override
    public AuthorizationResult authorize(Supplier<? extends Authentication> authentication,
                                         RequestAuthorizationContext context) {
        Authentication caller = authentication.get();
        if (caller == null || !caller.isAuthenticated() || caller instanceof AnonymousAuthenticationToken) {
            return DENIED;
        }
        Set<String> authorities = caller.getAuthorities().stream().map(GrantedAuthority::getAuthority)
                .collect(Collectors.toSet());
        if (!authorities.contains(Authorities.USER)) {
            return DENIED;
        }
        if (authorities.contains(Authorities.PASSWORD_CHANGE_REQUIRED) && !isSelf(context)) {
            return DENIED;
        }
        return handlerEndpoints.of(context.getRequest())
                .map(endpoint -> endpoints.allows(endpoint.httpMethod(), endpoint.pathPattern(), authorities)
                        ? GRANTED : DENIED)
                .orElse(GRANTED);
    }

    private static boolean isSelf(RequestAuthorizationContext context) {
        String path = context.getRequest().getRequestURI().substring(context.getRequest().getContextPath().length());
        return path.equals(SELF_PATH) || path.startsWith(SELF_PATH + "/");
    }
}
