package com.payment.backoffice.auth.adapter.in.web;

import com.payment.backoffice.auth.adapter.in.web.AuthDtos.LoginRequest;
import com.payment.backoffice.auth.adapter.in.web.AuthDtos.RefreshTokenRequest;
import com.payment.backoffice.auth.adapter.in.web.AuthDtos.TokenResponse;
import com.payment.backoffice.access.security.PublicEndpoint;
import com.payment.backoffice.auth.application.port.in.LoginUseCase;
import com.payment.backoffice.auth.domain.ClientInfo;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Login API: {@code login}, {@code refresh} and {@code logout} are public (see {@code SecurityConfig}); who the
 * caller is and what they may do is {@code GET /api/me} (access module). Token responses are never cached
 * (RFC 6749 section 5.1).
 */
@RestController
@RequestMapping("/api/auth")
class AuthController {

    private final LoginUseCase login;

    AuthController(LoginUseCase login) {
        this.login = login;
    }

    @PublicEndpoint
    @PostMapping("/login")
    ResponseEntity<TokenResponse> login(@Valid @RequestBody LoginRequest request, HttpServletRequest httpRequest) {
        return noStore(TokenResponse.of(login.login(request.username(), request.password(), clientOf(httpRequest))));
    }

    @PublicEndpoint
    @PostMapping("/refresh")
    ResponseEntity<TokenResponse> refresh(@Valid @RequestBody RefreshTokenRequest request,
                                          HttpServletRequest httpRequest) {
        return noStore(TokenResponse.of(login.refresh(request.refreshToken(), clientOf(httpRequest))));
    }

    @PublicEndpoint
    @PostMapping("/logout")
    ResponseEntity<Void> logout(@Valid @RequestBody RefreshTokenRequest request) {
        login.logout(request.refreshToken());
        return ResponseEntity.noContent().build();
    }

    private static ClientInfo clientOf(HttpServletRequest request) {
        return new ClientInfo(request.getRemoteAddr(), request.getHeader(HttpHeaders.USER_AGENT));
    }

    private static ResponseEntity<TokenResponse> noStore(TokenResponse body) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .header("Pragma", "no-cache")
                .body(body);
    }
}
