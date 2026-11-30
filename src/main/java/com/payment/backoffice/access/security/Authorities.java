package com.payment.backoffice.access.security;

/**
 * Names of the granted authorities the backoffice works with. Every enabled user has {@link #USER}; a user who may
 * work also has {@code auth:<CODE>} per authority of today (what the endpoints name, {@code security.api_authorities});
 * a user who must change the password first has {@link #PASSWORD_CHANGE_REQUIRED} instead.
 */
public final class Authorities {

    /** Every enabled backoffice user. */
    public static final String USER = "backoffice:user";
    /** The user must change the password before anything else: only {@code /api/me/**}. */
    public static final String PASSWORD_CHANGE_REQUIRED = "backoffice:password-change-required";

    private Authorities() {
    }
}
