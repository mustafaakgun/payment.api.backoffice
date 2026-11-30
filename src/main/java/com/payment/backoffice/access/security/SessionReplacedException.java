package com.payment.backoffice.access.security;

import org.springframework.security.core.AuthenticationException;

/** 401: a later login of the same user replaced the session of this token (one session per user). */
public class SessionReplacedException extends AuthenticationException {

    public static final String CODE = "auth.session-replaced";

    public SessionReplacedException() {
        super("The session was ended by a newer login of the same user");
    }
}
