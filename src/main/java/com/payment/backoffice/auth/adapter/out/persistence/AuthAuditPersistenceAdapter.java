package com.payment.backoffice.auth.adapter.out.persistence;

import com.payment.backoffice.auth.application.port.out.AuthAuditStore;
import com.payment.backoffice.auth.domain.ClientInfo;
import com.payment.backoffice.auth.domain.LoginFailure;
import com.payment.backoffice.auth.domain.LoginSession;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Optional;

/** {@link AuthAuditStore} on JPA (schema {@code security}). */
@Component
class AuthAuditPersistenceAdapter implements AuthAuditStore {

    private final LoginSessionRepository sessions;
    private final LoginFailureRepository failures;

    AuthAuditPersistenceAdapter(LoginSessionRepository sessions, LoginFailureRepository failures) {
        this.sessions = sessions;
        this.failures = failures;
    }

    @Override
    public void saveSession(LoginSession session) {
        LoginSessionEntity entity = session.id() == null
                ? new LoginSessionEntity(session.subject(), session.username(), session.sessionId(),
                        session.client().ip(), session.client().userAgent())
                : sessions.findById(session.id()).orElseThrow(() ->
                        new IllegalStateException("Login session row disappeared: " + session.id()));
        entity.update(session.accessTokenJti(), session.refreshTokenHash(), session.refreshExpiresAt(),
                session.lastRefreshedAt(), session.revokedAt());
        sessions.save(entity);
    }

    @Override
    public Optional<LoginSession> findSessionByRefreshTokenHash(String refreshTokenHash) {
        return sessions.findByRefreshTokenHash(refreshTokenHash).map(AuthAuditPersistenceAdapter::toDomain);
    }

    @Override
    public Optional<LoginSession> findLatestSessionBySessionId(String sessionId) {
        return sessions.findFirstBySessionIdOrderByInsertedAtDesc(sessionId).map(AuthAuditPersistenceAdapter::toDomain);
    }

    @Override
    public void saveFailure(LoginFailure failure) {
        failures.save(new LoginFailureEntity(failure.username(), failure.reason(), failure.client().ip(),
                failure.client().userAgent(), failure.occurredAt()));
    }

    @Override
    public int deleteSessionsExpiredBefore(Instant cutoff) {
        return sessions.deleteExpiredBefore(cutoff);
    }

    @Override
    public int deleteFailuresBefore(Instant cutoff) {
        return failures.deleteOccurredBefore(cutoff);
    }

    private static LoginSession toDomain(LoginSessionEntity entity) {
        return LoginSession.restore(entity.getId(), entity.getSubject(), entity.getUsername(), entity.getSessionId(),
                entity.getAccessTokenJti(), entity.getRefreshTokenHash(), entity.getRefreshExpiresAt(),
                entity.getLastRefreshedAt(), entity.getRevokedAt(),
                new ClientInfo(entity.getClientIp(), entity.getUserAgent()));
    }
}
