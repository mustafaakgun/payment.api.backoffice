package com.payment.backoffice.access.domain;

import com.payment.common.core.exception.ConflictException;
import com.payment.common.core.util.Guard;

import java.time.Instant;
import java.util.regex.Pattern;

/**
 * A backoffice user. The password is at the identity provider (Keycloak); here are the name, whether the user may
 * work, the one session they may use ({@code currentSessionId}, the provider's {@code sid}) and whether they must
 * first change the password an administrator gave them. {@code id} and {@code version} are null until stored.
 */
public final class BackofficeUser {

    private static final Pattern USERNAME = Pattern.compile("[a-z0-9][a-z0-9._-]{2,99}");

    private final Long id;
    private final String username;
    private String keycloakId;
    private String displayName;
    private String email;
    private final UserSource source;
    private boolean enabled;
    private boolean passwordChangeRequired;
    private String currentSessionId;
    private Instant lastLoginAt;
    private final Integer version;

    private BackofficeUser(Long id, String username, String keycloakId, String displayName, String email,
                           UserSource source, boolean enabled, boolean passwordChangeRequired,
                           String currentSessionId, Instant lastLoginAt, Integer version) {
        this.id = id;
        this.username = username;
        this.keycloakId = keycloakId;
        this.displayName = displayName;
        this.email = email;
        this.source = source;
        this.enabled = enabled;
        this.passwordChangeRequired = passwordChangeRequired;
        this.currentSessionId = currentSessionId;
        this.lastLoginAt = lastLoginAt;
        this.version = version;
    }

    /**
     * A new, enabled user. A {@code LOCAL} user gets a password from the administrator and must change it at the
     * first login; an {@code LDAP} user keeps the directory's password.
     */
    public static BackofficeUser register(String username, String displayName, String email, UserSource source) {
        Guard.notBlank(username, "username");
        Guard.check(USERNAME.matcher(username).matches(), "access.username.invalid",
                "user name must be 3-100 lower case letters, digits, '.', '_' or '-', starting with a letter or digit");
        Guard.notNull(source, "source");
        return new BackofficeUser(null, username, null, displayName(displayName), email(email), source, true,
                source == UserSource.LOCAL, null, null, null);
    }

    /** Rebuilds a stored user; no validation, the stored state is trusted. */
    public static BackofficeUser restore(Long id, String username, String keycloakId, String displayName,
                                         String email, UserSource source, boolean enabled,
                                         boolean passwordChangeRequired, String currentSessionId,
                                         Instant lastLoginAt, Integer version) {
        return new BackofficeUser(id, username, keycloakId, displayName, email, source, enabled,
                passwordChangeRequired, currentSessionId, lastLoginAt, version);
    }

    /** The identity provider's id of the user, known once the user exists there. */
    public void linkIdentity(String keycloakId) {
        this.keycloakId = Guard.notBlank(keycloakId, "keycloakId");
    }

    /** {@code expectedVersion} is the version the caller read; a stale one ends in 409. */
    public void change(String displayName, String email, boolean enabled, Integer expectedVersion) {
        Guard.notNull(expectedVersion, "version");
        if (!expectedVersion.equals(version)) {
            throw new ConflictException("access.version.stale",
                    "the user was changed in the meantime (version " + version + "): read it again");
        }
        this.displayName = displayName(displayName);
        this.email = email(email);
        this.enabled = enabled;
    }

    /** A login: this session becomes the only one; the previous session stops working. */
    public void startSession(String sessionId, Instant now) {
        Guard.check(enabled, "access.user-disabled", "the user is disabled");
        this.currentSessionId = Guard.notBlank(sessionId, "sessionId");
        this.lastLoginAt = now;
    }

    public boolean isCurrentSession(String sessionId) {
        return sessionId != null && sessionId.equals(currentSessionId);
    }

    /** The administrator gave the user a new password: it must be changed before anything else. */
    public void requirePasswordChange() {
        Guard.check(source == UserSource.LOCAL, "access.password-not-managed",
                "the password of a directory (LDAP) user is changed in the directory");
        this.passwordChangeRequired = true;
    }

    public void passwordChanged() {
        this.passwordChangeRequired = false;
    }

    private static String displayName(String displayName) {
        Guard.notBlank(displayName, "displayName");
        Guard.check(displayName.length() <= 255, "access.display-name.too-long",
                "display name must be at most 255 characters");
        return displayName.trim();
    }

    /** Required: Keycloak's user profile asks for it, a user without one cannot log in ("not fully set up"). */
    private static String email(String email) {
        Guard.notBlank(email, "email");
        Guard.check(email.length() <= 320 && email.indexOf('@') > 0, "access.email.invalid", "invalid e-mail address");
        return email.trim();
    }

    public Long id() { return id; }
    public String username() { return username; }
    public String keycloakId() { return keycloakId; }
    public String displayName() { return displayName; }
    public String email() { return email; }
    public UserSource source() { return source; }
    public boolean enabled() { return enabled; }
    public boolean passwordChangeRequired() { return passwordChangeRequired; }
    public String currentSessionId() { return currentSessionId; }
    public Instant lastLoginAt() { return lastLoginAt; }
    public Integer version() { return version; }
}
