package com.payment.backoffice.auth.domain;

import java.time.Instant;

/**
 * A failed login attempt. {@code username} is as typed (may not exist); {@code reason} is the error code the
 * caller received, e.g. {@code auth.invalid-credentials}. The password is never part of it.
 */
public record LoginFailure(String username, String reason, ClientInfo client, Instant occurredAt) {
}
