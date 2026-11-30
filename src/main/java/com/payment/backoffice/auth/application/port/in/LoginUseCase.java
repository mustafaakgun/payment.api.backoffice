package com.payment.backoffice.auth.application.port.in;

import com.payment.backoffice.auth.domain.ClientInfo;
import com.payment.backoffice.auth.domain.IssuedTokens;

/** Login, refresh and logout at the identity provider; every outcome is audited (best effort). */
public interface LoginUseCase {

    /** @throws com.payment.backoffice.auth.application.AuthExceptions.InvalidCredentialsException on wrong credentials */
    IssuedTokens login(String username, String password, ClientInfo client);

    /** @throws com.payment.backoffice.auth.application.AuthExceptions.InvalidRefreshTokenException for a bad refresh token */
    IssuedTokens refresh(String refreshToken, ClientInfo client);

    /** @throws com.payment.backoffice.auth.application.AuthExceptions.InvalidRefreshTokenException for a bad refresh token */
    void logout(String refreshToken);
}
