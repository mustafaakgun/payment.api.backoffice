package com.payment.backoffice.security;

import com.payment.common.core.context.AuditContext;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Right after the token is validated: the user name (the principal name, {@code preferred_username}) goes to the
 * {@code currentUser} log field and to the {@code AuditContext} (audit columns, {@code audit.api_calls}). Not a
 * {@code @Component}: added to the security chain only.
 */
class CurrentUserFilter extends OncePerRequestFilter {

    static final String CURRENT_USER = "currentUser";

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        boolean user = authentication != null && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken);
        if (user) {
            MDC.put(CURRENT_USER, authentication.getName());
            AuditContext.setUser(authentication.getName());
        }
        try {
            chain.doFilter(request, response);
        } finally {
            if (user) {
                MDC.remove(CURRENT_USER);
            }
        }
    }
}
