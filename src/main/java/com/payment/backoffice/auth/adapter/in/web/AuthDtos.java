package com.payment.backoffice.auth.adapter.in.web;

import com.payment.backoffice.auth.domain.IssuedTokens;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Request and response bodies of the login API ({@code /api/auth/**}). */
final class AuthDtos {

    private AuthDtos() {
    }

    record LoginRequest(@NotBlank @Size(max = 255) String username,
                        @NotBlank @Size(max = 255) String password) {

        /** Never print the password (e.g. in logs or debugger views). */
        @Override
        public String toString() {
            return "LoginRequest[username=" + username + ", password=***]";
        }
    }

    record RefreshTokenRequest(@NotBlank String refreshToken) {

        @Override
        public String toString() {
            return "RefreshTokenRequest[refreshToken=***]";
        }
    }

    record TokenResponse(String accessToken, String refreshToken, long expiresIn, long refreshExpiresIn,
                         String tokenType) {

        static TokenResponse of(IssuedTokens tokens) {
            return new TokenResponse(tokens.accessToken(), tokens.refreshToken(), tokens.expiresIn(),
                    tokens.refreshExpiresIn(), "Bearer");
        }
    }
}
