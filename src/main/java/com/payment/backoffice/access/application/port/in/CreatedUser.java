package com.payment.backoffice.access.application.port.in;

/** A new user and, for a {@code LOCAL} user, the temporary password, shown once (null for {@code LDAP}). */
public record CreatedUser(UserView user, String temporaryPassword) {

    @Override
    public String toString() {
        return "CreatedUser[user=" + user.username() + ", temporaryPassword=***]";
    }
}
