package com.payment.backoffice.auth.application.port.in;

import java.time.Instant;

/** Retention of the login audit. */
public interface PurgeAuthAuditUseCase {

    /**
     * Deletes sessions whose refresh token expired, and failed logins, before {@code now} minus the retention.
     *
     * @return the number of deleted rows (sessions + failures)
     */
    int deleteOlderThanRetention(Instant now);
}
