package com.payment.backoffice.auth.application;

import com.payment.common.core.exception.ApplicationException;
import com.payment.backoffice.auth.application.port.in.LoginUseCase;
import com.payment.backoffice.auth.application.AuthExceptions.SessionReplacedException;
import com.payment.backoffice.auth.application.port.out.AccessTokenReader;
import com.payment.backoffice.auth.application.port.out.BackofficeSessions;
import com.payment.backoffice.auth.application.port.out.IdentityProvider;
import com.payment.backoffice.auth.domain.ClientInfo;
import com.payment.backoffice.auth.domain.IssuedTokens;
import com.payment.backoffice.auth.domain.TokenClaims;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Login API on top of the identity provider. The provider checks the password and issues the tokens; this
 * application never stores passwords. The provider call runs outside any transaction; the audit writes after it
 * are short transactions of their own.
 * <p>
 * Backoffice rules on top: only an enabled backoffice user gets tokens (else the provider session is closed again),
 * and a user has one session: a login replaces the previous session, whose next request and refresh get 401.
 */
@Service
class AuthService implements LoginUseCase {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final IdentityProvider identityProvider;
    private final AccessTokenReader tokenReader;
    private final BackofficeSessions sessions;
    private final AuthAuditService audit;

    AuthService(IdentityProvider identityProvider, AccessTokenReader tokenReader, BackofficeSessions sessions,
                AuthAuditService audit) {
        this.identityProvider = identityProvider;
        this.tokenReader = tokenReader;
        this.sessions = sessions;
        this.audit = audit;
    }

    @Override
    public IssuedTokens login(String username, String password, ClientInfo client) {
        IssuedTokens tokens;
        try {
            tokens = identityProvider.passwordGrant(username, password);
            TokenClaims claims = tokenReader.read(tokens.accessToken());
            startSession(claims, tokens);
        } catch (ApplicationException ex) {
            audit.recordLoginFailure(username, ex.getCode(), client);
            throw ex;
        }
        audit.recordLogin(username, tokens, client);
        log.info("User logged in: {}", username);
        return tokens;
    }

    @Override
    public IssuedTokens refresh(String refreshToken, ClientInfo client) {
        IssuedTokens tokens = identityProvider.refreshGrant(refreshToken);
        TokenClaims claims = tokenReader.read(tokens.accessToken());
        if (!sessions.isCurrent(claims.username(), claims.sessionId())) {
            endQuietly(tokens);
            throw new SessionReplacedException();
        }
        audit.recordRefresh(refreshToken, tokens, client);
        return tokens;
    }

    @Override
    public void logout(String refreshToken) {
        identityProvider.logout(refreshToken);
        audit.recordLogout(refreshToken);
    }

    /** Not a backoffice user: the provider session just opened is closed again, no tokens are handed out. */
    private void startSession(TokenClaims claims, IssuedTokens tokens) {
        try {
            sessions.loginStarted(claims.username(), claims.sessionId());
        } catch (ApplicationException ex) {
            endQuietly(tokens);
            throw ex;
        }
    }

    private void endQuietly(IssuedTokens tokens) {
        try {
            identityProvider.logout(tokens.refreshToken());
        } catch (RuntimeException ex) {
            log.warn("Could not end the identity provider session: {}", ex.getMessage());
        }
    }
}
