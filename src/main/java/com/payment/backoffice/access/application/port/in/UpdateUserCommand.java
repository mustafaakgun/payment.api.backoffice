package com.payment.backoffice.access.application.port.in;

/** {@code version} = the version the caller read; a stale one ends in 409. */
public record UpdateUserCommand(String displayName, String email, boolean enabled, Integer version) {
}
