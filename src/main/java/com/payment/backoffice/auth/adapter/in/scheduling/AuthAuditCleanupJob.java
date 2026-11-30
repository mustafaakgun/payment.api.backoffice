package com.payment.backoffice.auth.adapter.in.scheduling;

import com.payment.common.core.context.AuditContext;
import com.payment.backoffice.auth.application.port.in.PurgeAuthAuditUseCase;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;

/** Daily retention of the login audit, as the system user. A failure is logged; the next run retries. */
@Component
class AuthAuditCleanupJob {

    private static final Logger log = LoggerFactory.getLogger(AuthAuditCleanupJob.class);

    private final PurgeAuthAuditUseCase purge;

    AuthAuditCleanupJob(PurgeAuthAuditUseCase purge) {
        this.purge = purge;
    }

    @Scheduled(cron = "${app.auth.audit-cleanup-cron:0 30 3 * * *}")
    void cleanup() {
        AuditContext.runAsSystem(() -> {
            try {
                purge.deleteOlderThanRetention(Instant.now());
            } catch (RuntimeException ex) {
                log.error("Auth audit cleanup failed", ex);
            }
        });
    }
}
