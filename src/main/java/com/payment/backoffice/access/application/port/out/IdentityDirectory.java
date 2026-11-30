package com.payment.backoffice.access.application.port.out;

import java.util.Optional;

/**
 * The users at the identity provider (Keycloak, realm backoffice): passwords live there, never here. With LDAP the
 * provider reads them from the directory; then users are not created and passwords not set through this port.
 * Implementations map a password the provider's policy rejects to {@code access.password-policy}.
 */
public interface IdentityDirectory {

    /** Creates a local user with this password (e-mail required by the provider's user profile); returns its id. */
    String createUser(String username, String displayName, String email, String password);

    Optional<String> findUserId(String username);

    void setPassword(String userId, String password);

    void setEnabled(String userId, boolean enabled);

    /** True when the provider accepts this user name and password (any session it opens is closed again). */
    boolean passwordMatches(String username, String password);
}
