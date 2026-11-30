package com.payment.backoffice.auth.adapter.out.persistence;

import com.payment.common.persistence.AuditIgnored;
import com.payment.common.persistence.AuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/** Insert-only log of failed logins; a log itself, so not copied into the change history. */
@AuditIgnored
@Entity
@Table(schema = "security", name = "auth_login_failures")
class LoginFailureEntity extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "username")
    private String username;

    @Column(name = "reason")
    private String reason;

    @Column(name = "client_ip")
    private String clientIp;

    @Column(name = "user_agent")
    private String userAgent;

    @Column(name = "occurred_at")
    private Instant occurredAt;

    protected LoginFailureEntity() {
    }

    LoginFailureEntity(String username, String reason, String clientIp, String userAgent, Instant occurredAt) {
        this.username = username;
        this.reason = reason;
        this.clientIp = clientIp;
        this.userAgent = userAgent;
        this.occurredAt = occurredAt;
    }
}
