package com.payment.backoffice.access.adapter.out.persistence;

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
@Table(schema = "backoffice", name = "users")
class BackofficeUserEntity extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "username")
    private String username;

    @Column(name = "keycloak_id")
    private String keycloakId;

    @Column(name = "display_name")
    private String displayName;

    @Column(name = "email")
    private String email;

    @Column(name = "source")
    private String source;

    @Column(name = "enabled")
    private Boolean enabled;

    @Column(name = "password_change_required")
    private Boolean passwordChangeRequired;

    @Column(name = "current_session_id")
    private String currentSessionId;

    @Column(name = "last_login_at")
    private Instant lastLoginAt;

    @Version
    @Column(name = "version")
    private Integer version;

    Long getId() { return id; }
    String getUsername() { return username; }
    String getKeycloakId() { return keycloakId; }
    String getDisplayName() { return displayName; }
    String getEmail() { return email; }
    String getSource() { return source; }
    Boolean getEnabled() { return enabled; }
    Boolean getPasswordChangeRequired() { return passwordChangeRequired; }
    String getCurrentSessionId() { return currentSessionId; }
    Instant getLastLoginAt() { return lastLoginAt; }
    Integer getVersion() { return version; }

    void setUsername(String username) { this.username = username; }
    void setKeycloakId(String keycloakId) { this.keycloakId = keycloakId; }
    void setDisplayName(String displayName) { this.displayName = displayName; }
    void setEmail(String email) { this.email = email; }
    void setSource(String source) { this.source = source; }
    void setEnabled(Boolean enabled) { this.enabled = enabled; }
    void setPasswordChangeRequired(Boolean passwordChangeRequired) { this.passwordChangeRequired = passwordChangeRequired; }
    void setCurrentSessionId(String currentSessionId) { this.currentSessionId = currentSessionId; }
    void setLastLoginAt(Instant lastLoginAt) { this.lastLoginAt = lastLoginAt; }
    void setVersion(Integer version) { this.version = version; }
}
