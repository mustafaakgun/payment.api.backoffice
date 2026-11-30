package com.payment.backoffice.auth.application.port.out;

/**
 * The backoffice side of a login: only an enabled backoffice user may log in, and a user has one session at a time.
 * The session id is the identity provider's ({@code sid} of the access token).
 */
public interface BackofficeSessions {

    /**
     * Makes this session the user's only current session; the previous one stops working at its next request.
     *
     * @throws com.payment.common.core.exception.ForbiddenOperationException when the user is not an enabled
     *                                                                        backoffice user
     */
    void loginStarted(String username, String sessionId);

    /** True while this session is the user's current one (no later login replaced it). */
    boolean isCurrent(String username, String sessionId);
}
