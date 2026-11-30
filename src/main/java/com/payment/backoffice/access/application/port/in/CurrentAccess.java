package com.payment.backoffice.access.application.port.in;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

/**
 * What a user may do today. {@code menus} and {@code endpointAuthorities} (what the endpoints name,
 * {@code auth:<CODE>}) are empty while the user is disabled or must change the password first.
 */
public record CurrentAccess(String username, String displayName, boolean enabled, boolean passwordChangeRequired,
                            String currentSessionId, List<AuthorityGrant> authorities, Set<String> menus,
                            Set<String> endpointAuthorities) {

    /** An authority the user holds today, and until when (null = no end). */
    public record AuthorityGrant(String code, String name, LocalDate validTo) {
    }
}
