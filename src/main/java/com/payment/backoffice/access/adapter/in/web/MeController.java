package com.payment.backoffice.access.adapter.in.web;

import com.payment.backoffice.access.application.port.in.CurrentAccess;
import com.payment.backoffice.access.application.port.in.EndpointAuthorizationQuery;
import com.payment.backoffice.access.application.port.in.MenuItemView;
import com.payment.backoffice.access.application.port.in.MyAccountUseCase;
import com.payment.backoffice.access.application.port.in.ResolveAccessQuery;
import com.payment.common.core.exception.ResourceNotFoundException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Set;

/**
 * The caller: who they are, what they may do (the UI shows menus, buttons and fields from this) and their own
 * password. Open to every enabled backoffice user, also while the password must still be changed.
 * {@code endpoints}: the restricted endpoints the user's authorities may call ({@code POST /api/config-clients/{name}/password}); every
 * endpoint without authorities is open to them as well.
 */
@RestController
@RequestMapping("/api/me")
class MeController {

    private final ResolveAccessQuery access;
    private final EndpointAuthorizationQuery endpoints;
    private final MyAccountUseCase account;

    MeController(ResolveAccessQuery access, EndpointAuthorizationQuery endpoints, MyAccountUseCase account) {
        this.access = access;
        this.endpoints = endpoints;
        this.account = account;
    }

    @GetMapping
    MeResponse me(Authentication authentication) {
        CurrentAccess current = access.resolve(authentication.getName())
                .orElseThrow(() -> new ResourceNotFoundException("User", authentication.getName()));
        return new MeResponse(current.username(), current.displayName(), current.passwordChangeRequired(),
                current.authorities(), current.menus(),
                endpoints.allowedRestricted(current.endpointAuthorities()));
    }

    @GetMapping("/menu")
    List<MenuItemView> menu(Authentication authentication) {
        return access.menu(authentication.getName());
    }

    @PutMapping("/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void changePassword(@Valid @RequestBody PasswordChangeRequest request, Authentication authentication) {
        account.changePassword(authentication.getName(), request.currentPassword(), request.newPassword());
    }

    record MeResponse(String username, String displayName, boolean passwordChangeRequired,
                      List<CurrentAccess.AuthorityGrant> authorities, Set<String> menus, List<String> endpoints) {
    }

    record PasswordChangeRequest(@NotBlank @Size(max = 255) String currentPassword,
                                 @NotBlank @Size(max = 255) String newPassword) {

        @Override
        public String toString() {
            return "PasswordChangeRequest[currentPassword=***, newPassword=***]";
        }
    }
}
