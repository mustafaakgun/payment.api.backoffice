package com.payment.backoffice.access.domain;

import com.payment.common.core.exception.ForbiddenOperationException;
import com.payment.common.core.util.Guard;

import java.util.Collection;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;

/**
 * An endpoint of this application (HTTP method + path as in the code) and the authorities that may call it
 * ({@code security.api_authorities}, e.g. {@code auth:CONFIG_CLIENTS}, any one allows). Only restricted endpoints have
 * rows: without authorities an endpoint is open to every user who may work. The endpoints of the access module
 * ({@value #PROTECTED_PREFIX}) are kept by migrations only and closed without authorities, so nobody can open user or
 * authority management by mistake.
 */
public final class ApiEndpoint {

    public static final String AUTHORITY_PREFIX = "auth:";
    public static final String PROTECTED_PREFIX = "/api/access/";
    private static final Pattern AUTHORITY_PATTERN = Pattern.compile("auth:[A-Z][A-Z0-9_]{1,49}");

    private final String httpMethod;
    private final String pathPattern;
    private Set<String> authorities;

    private ApiEndpoint(String httpMethod, String pathPattern, Set<String> authorities) {
        this.httpMethod = Guard.notBlank(httpMethod, "httpMethod");
        this.pathPattern = Guard.notBlank(pathPattern, "pathPattern");
        this.authorities = new TreeSet<>(authorities);
    }

    /** An endpoint with the authorities stored for it (none = open); no validation, the stored state is trusted. */
    public static ApiEndpoint of(String httpMethod, String pathPattern, Set<String> authorities) {
        return new ApiEndpoint(httpMethod, pathPattern, authorities);
    }

    /** {@code GET /api/config-clients/{name}}: what identifies the endpoint. */
    public static String key(String httpMethod, String pathPattern) {
        return httpMethod + " " + pathPattern;
    }

    public String key() {
        return key(httpMethod, pathPattern);
    }

    /** User, authority and endpoint management: changed by migrations only, closed without authorities. */
    public boolean isProtected() {
        return isProtected(pathPattern);
    }

    public static boolean isProtected(String pathPattern) {
        return pathPattern.startsWith(PROTECTED_PREFIX);
    }

    public boolean isRestricted() {
        return !authorities.isEmpty();
    }

    /** Whether a caller (who may work) with these authorities may call it. */
    public boolean allows(Collection<String> callerAuthorities) {
        if (authorities.isEmpty()) {
            return !isProtected();
        }
        return callerAuthorities.stream().anyMatch(authorities::contains);
    }

    /**
     * Replaces the authorities: {@code auth:<CODE>} of existing authorities (any one of them allows the call); empty =
     * open to every user who may work. Not for protected endpoints.
     */
    public void replaceAuthorities(Set<String> newAuthorities, Set<String> knownAuthorities) {
        if (isProtected()) {
            throw new ForbiddenOperationException("access.endpoints.protected",
                    key() + " belongs to user and authority management and is changed by migrations only");
        }
        Guard.notNull(newAuthorities, "authorities");
        for (String authority : newAuthorities) {
            Guard.check(authority != null && AUTHORITY_PATTERN.matcher(authority).matches(), "access.authority.invalid",
                    "an authority is auth:<CODE>, e.g. auth:CONFIG_CLIENTS: " + authority);
            String code = authority.substring(AUTHORITY_PREFIX.length());
            Guard.check(knownAuthorities.contains(code), "access.unknown-authority", "unknown authority: " + code);
        }
        this.authorities = new TreeSet<>(newAuthorities);
    }

    public String httpMethod() { return httpMethod; }
    public String pathPattern() { return pathPattern; }
    public Set<String> authorities() { return Set.copyOf(authorities); }
}
