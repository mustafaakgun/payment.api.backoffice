package com.payment.backoffice.auth.adapter.out.persistence;

import com.payment.common.persistence.AuditMasked;
import com.payment.common.persistence.AuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;

@Entity
@Table(schema = "security", name = "auth_sessions")
class LoginSessionEntity extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "subject")
    private String subject;

    @Column(name = "username")
    private String username;

    @Column(name = "session_id")
    private String sessionId;

    @Column(name = "access_token_jti")
    private String accessTokenJti;

    /** A hash, but still a lookup key for a live token: never copied into the change history. */
    @AuditMasked
    @Column(name = "refresh_token_hash")
    private String refreshTokenHash;

    @Column(name = "refresh_expires_at")
    private Instant refreshExpiresAt;

    @Column(name = "last_refreshed_at")
    private Instant lastRefreshedAt;

    @Column(name = "revoked_at")
    private Instant revokedAt;

    @Column(name = "client_ip")
    private String clientIp;

    @Column(name = "user_agent")
    private String userAgent;

    @Version
    @Column(name = "version")
    private Integer version;

    protected LoginSessionEntity() {
    }

    LoginSessionEntity(String subject, String username, String sessionId, String clientIp, String userAgent) {
        this.subject = subject;
        this.username = username;
        this.sessionId = sessionId;
        this.clientIp = clientIp;
        this.userAgent = userAgent;
    }

    void update(String accessTokenJti, String refreshTokenHash, Instant refreshExpiresAt, Instant lastRefreshedAt,
                Instant revokedAt) {
        this.accessTokenJti = accessTokenJti;
        this.refreshTokenHash = refreshTokenHash;
        this.refreshExpiresAt = refreshExpiresAt;
        this.lastRefreshedAt = lastRefreshedAt;
        this.revokedAt = revokedAt;
    }

    Long getId() { return id; }
    String getSubject() { return subject; }
    String getUsername() { return username; }
    String getSessionId() { return sessionId; }
    String getAccessTokenJti() { return accessTokenJti; }
    String getRefreshTokenHash() { return refreshTokenHash; }
    Instant getRefreshExpiresAt() { return refreshExpiresAt; }
    Instant getLastRefreshedAt() { return lastRefreshedAt; }
    Instant getRevokedAt() { return revokedAt; }
    String getClientIp() { return clientIp; }
    String getUserAgent() { return userAgent; }
}
