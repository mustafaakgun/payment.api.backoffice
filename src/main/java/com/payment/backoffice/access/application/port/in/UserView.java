package com.payment.backoffice.access.application.port.in;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/** A backoffice user with their authorities (also the expired and future ones). */
public record UserView(String username, String displayName, String email, String source, boolean enabled,
                       boolean passwordChangeRequired, Instant lastLoginAt, Integer version,
                       List<UserAuthorityView> authorities) {

    public record UserAuthorityView(String authority, LocalDate validFrom, LocalDate validTo) {
    }
}
