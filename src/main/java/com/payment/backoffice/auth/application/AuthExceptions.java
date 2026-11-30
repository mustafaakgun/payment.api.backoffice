package com.payment.backoffice.auth.application;

import com.payment.common.core.exception.ApplicationException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Failures of the login use cases; the identity provider adapter maps its errors to these. Turned into
 * Problem Details by {@code WebExceptionHandler}.
 */
public final class AuthExceptions {

    public static final String INVALID_CREDENTIALS = "auth.invalid-credentials";
    public static final String INVALID_REFRESH_TOKEN = "auth.invalid-refresh-token";
    public static final String PROVIDER_UNAVAILABLE = "auth.provider-unavailable";
    public static final String SESSION_REPLACED = "auth.session-replaced";

    private AuthExceptions() {
    }

    /** 401 - wrong username/password, or the account is disabled. Deliberately does not say which. */
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    public static class InvalidCredentialsException extends ApplicationException {
        public InvalidCredentialsException() {
            super(INVALID_CREDENTIALS, "Invalid username or password");
        }
    }

    /** 401 - refresh token expired, revoked (logged out) or not valid. The client must log in again. */
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    public static class InvalidRefreshTokenException extends ApplicationException {
        public InvalidRefreshTokenException() {
            super(INVALID_REFRESH_TOKEN, "Refresh token is invalid or expired, please log in again");
        }
    }

    /** 401 - a later login of the same user replaced this session: one session per user. */
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    public static class SessionReplacedException extends ApplicationException {
        public SessionReplacedException() {
            super(SESSION_REPLACED, "The session was ended by a newer login of the same user, please log in again");
        }
    }

    /** 503 - the identity provider cannot be reached or answered unexpectedly. Message hidden, monitored. */
    @ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
    public static class IdentityProviderUnavailableException extends ApplicationException {
        public IdentityProviderUnavailableException(String message, Throwable cause) {
            super(PROVIDER_UNAVAILABLE, message, cause);
        }
    }
}
