package com.payment.backoffice.auth.application.port.out;

import com.payment.backoffice.auth.domain.LoginFailure;
import com.payment.backoffice.auth.domain.LoginSession;

import java.time.Instant;
import java.util.Optional;

/** Persistence of the login audit. Called inside the application service's transaction. */
public interface AuthAuditStore {

    /** Inserts a new session or writes the changes of a stored one. */
    void saveSession(LoginSession session);

    Optional<LoginSession> findSessionByRefreshTokenHash(String refreshTokenHash);

    /** The newest session row of an identity provider session id. */
    Optional<LoginSession> findLatestSessionBySessionId(String sessionId);

    void saveFailure(LoginFailure failure);

    int deleteSessionsExpiredBefore(Instant cutoff);

    int deleteFailuresBefore(Instant cutoff);
}
