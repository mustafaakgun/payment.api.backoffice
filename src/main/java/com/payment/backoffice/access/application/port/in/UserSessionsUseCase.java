package com.payment.backoffice.access.application.port.in;

/** One session per user: a login makes its session the current one. */
public interface UserSessionsUseCase {

    /**
     * @throws com.payment.common.core.exception.ForbiddenOperationException {@code access.not-a-backoffice-user}
     *                                                                        when there is no enabled user of that name
     */
    void loginStarted(String username, String sessionId);

    boolean isCurrent(String username, String sessionId);
}
