package com.payment.backoffice.auth.application;

import com.payment.backoffice.auth.AuthProperties;
import com.payment.backoffice.auth.application.port.in.PurgeAuthAuditUseCase;
import com.payment.backoffice.auth.application.port.out.AccessTokenReader;
import com.payment.backoffice.auth.application.port.out.AuthAuditStore;
import com.payment.backoffice.auth.domain.ClientInfo;
import com.payment.backoffice.auth.domain.IssuedTokens;
import com.payment.backoffice.auth.domain.LoginFailure;
import com.payment.backoffice.auth.domain.LoginSession;
import com.payment.backoffice.auth.domain.TokenClaims;
import com.payment.backoffice.auth.domain.TokenHasher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

/**
 * Writes the login audit: one {@link LoginSession} per login session (updated on refresh and logout) and one
 * {@link LoginFailure} per failed login. Raw tokens and passwords are never stored.
 * <p>
 * Auditing is best effort: a failed audit write is logged at ERROR and never fails the login, refresh or logout
 * it describes, so a database problem cannot lock users out.
 */
@Service
class AuthAuditService implements PurgeAuthAuditUseCase {

    private static final Logger log = LoggerFactory.getLogger(AuthAuditService.class);

    private final AuthAuditStore store;
    private final AccessTokenReader tokenReader;
    private final Duration retention;
    private final TransactionTemplate writeTx;

    AuthAuditService(AuthAuditStore store, AccessTokenReader tokenReader, AuthProperties properties,
                     PlatformTransactionManager transactionManager) {
        this.store = store;
        this.tokenReader = tokenReader;
        this.retention = properties.auditRetention();
        this.writeTx = new TransactionTemplate(transactionManager);
        this.writeTx.setTimeout(5); // seconds
    }

    /** Successful login: a new session row. */
    void recordLogin(String typedUsername, IssuedTokens tokens, ClientInfo client) {
        audit("login", () -> {
            TokenInfo info = TokenInfo.of(tokenReader.read(tokens.accessToken()), tokens, typedUsername);
            LoginSession session = LoginSession.open(info.subject(), info.username(), info.sessionId(), info.jti(),
                    TokenHasher.sha256(tokens.refreshToken()), info.refreshExpiresAt(), client);
            writeTx.executeWithoutResult(status -> store.saveSession(session));
        });
    }

    /** Failed login: {@code reason} is the exception code the caller received. */
    void recordLoginFailure(String typedUsername, String reason, ClientInfo client) {
        LoginFailure failure = new LoginFailure(typedUsername, reason, client, Instant.now());
        audit("login failure", () -> writeTx.executeWithoutResult(status -> store.saveFailure(failure)));
    }

    /**
     * Successful refresh: the session row now holds the new refresh token's hash. The row is found by the old
     * token's hash, else by the provider's session id; a session without a row yet gets one.
     */
    void recordRefresh(String oldRefreshToken, IssuedTokens tokens, ClientInfo client) {
        audit("refresh", () -> {
            TokenInfo info = TokenInfo.of(tokenReader.read(tokens.accessToken()), tokens, null);
            // the provider normally returns a new refresh token; if it does not, the old one stays current
            String current = tokens.refreshToken() != null ? tokens.refreshToken() : oldRefreshToken;
            String newHash = TokenHasher.sha256(current);

            writeTx.executeWithoutResult(status -> {
                Optional<LoginSession> existing = store.findSessionByRefreshTokenHash(TokenHasher.sha256(oldRefreshToken))
                        .or(() -> info.sessionId() == null ? Optional.empty()
                                : store.findLatestSessionBySessionId(info.sessionId()));
                LoginSession session = existing.orElseGet(() -> LoginSession.open(info.subject(), info.username(),
                        info.sessionId(), info.jti(), newHash, info.refreshExpiresAt(), client));
                if (existing.isPresent()) {
                    session.rotate(newHash, info.jti(), info.refreshExpiresAt(), info.issuedAt());
                }
                store.saveSession(session);
            });
        });
    }

    /** Successful logout: the session row is marked revoked. */
    void recordLogout(String refreshToken) {
        audit("logout", () -> writeTx.executeWithoutResult(status -> store
                .findSessionByRefreshTokenHash(TokenHasher.sha256(refreshToken))
                .ifPresentOrElse(session -> {
                    session.revoke(Instant.now());
                    store.saveSession(session);
                }, () -> log.debug("Logout of a session without an audit row"))));
    }

    @Override
    public int deleteOlderThanRetention(Instant now) {
        Instant cutoff = now.minus(retention);
        Integer deleted = writeTx.execute(status ->
                store.deleteSessionsExpiredBefore(cutoff) + store.deleteFailuresBefore(cutoff));
        log.info("Auth audit cleanup: deleted {} rows older than {}", deleted, cutoff);
        return deleted == null ? 0 : deleted;
    }

    /**
     * Runs an audit write and swallows its failure on purpose: the audited action already succeeded at the
     * identity provider, and must not be reported as failed because the audit row could not be written.
     */
    private static void audit(String action, Runnable write) {
        try {
            write.run();
        } catch (RuntimeException ex) {
            log.error("Auth audit write failed ({}); the {} itself was not affected", action, action, ex);
        }
    }

    /** What the audit needs from a token response. */
    private record TokenInfo(String subject, String username, String sessionId, String jti, Instant issuedAt,
                             Instant refreshExpiresAt) {

        static TokenInfo of(TokenClaims claims, IssuedTokens tokens, String fallbackUsername) {
            Instant issuedAt = claims.issuedAt() != null ? claims.issuedAt() : Instant.now();
            // Keycloak sends refresh_expires_in = 0 for tokens without an expiry (offline tokens)
            long refreshSeconds = Math.max(tokens.refreshExpiresIn(), tokens.expiresIn());
            String username = claims.username() != null ? claims.username()
                    : fallbackUsername != null ? fallbackUsername : claims.subject();
            return new TokenInfo(claims.subject(), username, claims.sessionId(), claims.jti(), issuedAt,
                    issuedAt.plusSeconds(refreshSeconds));
        }
    }
}
