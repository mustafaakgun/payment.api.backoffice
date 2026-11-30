package com.payment.backoffice.auth.adapter.out.access;

import com.payment.backoffice.access.application.port.in.UserSessionsUseCase;
import com.payment.backoffice.auth.application.port.out.BackofficeSessions;
import org.springframework.stereotype.Component;

/** {@link BackofficeSessions} through the access module's public API. */
@Component
class AccessSessionsAdapter implements BackofficeSessions {

    private final UserSessionsUseCase sessions;

    AccessSessionsAdapter(UserSessionsUseCase sessions) {
        this.sessions = sessions;
    }

    @Override
    public void loginStarted(String username, String sessionId) {
        sessions.loginStarted(username, sessionId);
    }

    @Override
    public boolean isCurrent(String username, String sessionId) {
        return sessions.isCurrent(username, sessionId);
    }
}
