package com.payment.backoffice.access.application.port.in;

/** {@code source}: {@code LOCAL} (password at Keycloak) or {@code LDAP} (the user already exists in the directory). */
public record CreateUserCommand(String username, String displayName, String email, String source) {
}
