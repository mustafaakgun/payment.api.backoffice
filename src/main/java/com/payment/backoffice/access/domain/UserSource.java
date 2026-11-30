package com.payment.backoffice.access.domain;

/** Where a user's password lives: Keycloak's own users now, the directory (LDAP through Keycloak) later. */
public enum UserSource {
    LOCAL,
    LDAP
}
