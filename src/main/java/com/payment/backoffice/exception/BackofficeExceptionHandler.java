package com.payment.backoffice.exception;

import com.payment.backoffice.access.security.SessionReplacedException;
import com.payment.common.web.ApiExceptionHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * The common Problem Details handler plus the security failures, which also reach it from the filter chain
 * ({@code SecurityConfig}): 401 {@code auth.unauthenticated} (or {@code auth.session-replaced} when a later login
 * replaced the session) and 403 {@code auth.forbidden}. The reason is logged, never returned.
 */
@RestControllerAdvice
class BackofficeExceptionHandler extends ApiExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(BackofficeExceptionHandler.class);

    static final String UNAUTHENTICATED = "auth.unauthenticated";
    static final String FORBIDDEN = "auth.forbidden";

    @ExceptionHandler
    ResponseEntity<ProblemDetail> handleAuthentication(AuthenticationException ex) {
        log.debug("Authentication failed: {}", ex.getMessage());
        if (ex instanceof SessionReplacedException) {
            return problem(HttpStatus.UNAUTHORIZED, SessionReplacedException.CODE,
                    "The session was ended by a newer login of the same user, please log in again");
        }
        return problem(HttpStatus.UNAUTHORIZED, UNAUTHENTICATED, "Authentication is required to access this resource");
    }

    @ExceptionHandler
    ResponseEntity<ProblemDetail> handleAccessDenied(AccessDeniedException ex) {
        log.warn("Access denied: {}", ex.getMessage());
        return problem(HttpStatus.FORBIDDEN, FORBIDDEN, "You do not have permission to access this resource");
    }

    private static ResponseEntity<ProblemDetail> problem(HttpStatus status, String code, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setProperty(CODE_PROPERTY, code);
        return ResponseEntity.status(status).body(problem);
    }
}
