package com.payment.backoffice.auth.domain;

import java.time.Instant;

/** What the audit needs from a signature-checked access token. {@code username} and {@code sessionId} may be null. */
public record TokenClaims(String subject, String username, String sessionId, String jti, Instant issuedAt) {
}
