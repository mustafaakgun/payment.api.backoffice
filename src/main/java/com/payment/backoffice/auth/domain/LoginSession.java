package com.payment.backoffice.auth.domain;

import java.time.Instant;

/**
 * Audit record of one login session at the identity provider. Holds the SHA-256 hash of the session's current
 * refresh token, never the token itself. {@code id} is {@code null} until stored.
 */
public final class LoginSession {

    private final Long id;
    private final String subject;
    private final String username;
    private final String sessionId;
    private String accessTokenJti;
    private String refreshTokenHash;
    private Instant refreshExpiresAt;
    private Instant lastRefreshedAt;
    private Instant revokedAt;
    private final ClientInfo client;

    private LoginSession(Long id, String subject, String username, String sessionId, String accessTokenJti,
                         String refreshTokenHash, Instant refreshExpiresAt, Instant lastRefreshedAt,
                         Instant revokedAt, ClientInfo client) {
        this.id = id;
        this.subject = subject;
        this.username = username;
        this.sessionId = sessionId;
        this.accessTokenJti = accessTokenJti;
        this.refreshTokenHash = refreshTokenHash;
        this.refreshExpiresAt = refreshExpiresAt;
        this.lastRefreshedAt = lastRefreshedAt;
        this.revokedAt = revokedAt;
        this.client = client;
    }

    public static LoginSession open(String subject, String username, String sessionId, String accessTokenJti,
                                    String refreshTokenHash, Instant refreshExpiresAt, ClientInfo client) {
        return new LoginSession(null, subject, username, sessionId, accessTokenJti, refreshTokenHash,
                refreshExpiresAt, null, null, client);
    }

    /** Rebuilds a stored session; no validation, the stored state is trusted. */
    public static LoginSession restore(Long id, String subject, String username, String sessionId,
                                       String accessTokenJti, String refreshTokenHash, Instant refreshExpiresAt,
                                       Instant lastRefreshedAt, Instant revokedAt, ClientInfo client) {
        return new LoginSession(id, subject, username, sessionId, accessTokenJti, refreshTokenHash,
                refreshExpiresAt, lastRefreshedAt, revokedAt, client);
    }

    /** A refresh issued new tokens: the stored hash and expiry now belong to the new refresh token. */
    public void rotate(String newRefreshTokenHash, String newAccessTokenJti, Instant newRefreshExpiresAt,
                       Instant now) {
        this.refreshTokenHash = newRefreshTokenHash;
        this.accessTokenJti = newAccessTokenJti;
        this.refreshExpiresAt = newRefreshExpiresAt;
        this.lastRefreshedAt = now;
    }

    /** Logged out. The first logout time is kept if it is reported twice. */
    public void revoke(Instant now) {
        if (revokedAt == null) {
            revokedAt = now;
        }
    }

    public Long id() { return id; }
    public String subject() { return subject; }
    public String username() { return username; }
    public String sessionId() { return sessionId; }
    public String accessTokenJti() { return accessTokenJti; }
    public String refreshTokenHash() { return refreshTokenHash; }
    public Instant refreshExpiresAt() { return refreshExpiresAt; }
    public Instant lastRefreshedAt() { return lastRefreshedAt; }
    public Instant revokedAt() { return revokedAt; }
    public ClientInfo client() { return client; }
}
