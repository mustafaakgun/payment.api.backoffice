package com.payment.backoffice.access.adapter.in.web;

import com.payment.backoffice.access.application.port.in.CreateUserCommand;
import com.payment.backoffice.access.application.port.in.CreatedUser;
import com.payment.backoffice.access.application.port.in.FindUsersQuery;
import com.payment.backoffice.access.application.port.in.ManageUsersUseCase;
import com.payment.backoffice.access.application.port.in.UserAuthorityCommand;
import com.payment.backoffice.access.application.port.in.UpdateUserCommand;
import com.payment.backoffice.access.application.port.in.UserView;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PagedModel;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/** Backoffice users and their authorities. A temporary password is in the response once, never cached. */
@RestController
@RequestMapping("/api/access/users")
class UserController {

    private final ManageUsersUseCase manageUsers;
    private final FindUsersQuery findUsers;

    UserController(ManageUsersUseCase manageUsers, FindUsersQuery findUsers) {
        this.manageUsers = manageUsers;
        this.findUsers = findUsers;
    }

    @GetMapping
    PagedModel<UserView> find(@RequestParam(required = false) String search, Pageable pageable) {
        return new PagedModel<>(findUsers.find(search, pageable));
    }

    @GetMapping("/{username}")
    UserView findByUsername(@PathVariable String username) {
        return findUsers.findByUsername(username);
    }

    @PostMapping
    ResponseEntity<CreatedUser> create(@Valid @RequestBody CreateUserRequest request) {
        CreatedUser created = manageUsers.create(
                new CreateUserCommand(request.username(), request.displayName(), request.email(), request.source()));
        return ResponseEntity.status(HttpStatus.CREATED).cacheControl(CacheControl.noStore()).body(created);
    }

    @PutMapping("/{username}")
    UserView update(@PathVariable String username, @Valid @RequestBody UpdateUserRequest request,
                    Authentication authentication) {
        return manageUsers.update(username,
                new UpdateUserCommand(request.displayName(), request.email(), request.enabled(), request.version()),
                authentication.getName());
    }

    @PutMapping("/{username}/authorities")
    UserView replaceAuthorities(@PathVariable String username,
                                @Valid @RequestBody List<@Valid UserAuthorityRequest> authorities,
                                Authentication authentication) {
        return manageUsers.replaceAuthorities(username, authorities.stream()
                .map(m -> new UserAuthorityCommand(m.authority(), m.validFrom(), m.validTo())).toList(),
                authentication.getName());
    }

    @PostMapping("/{username}/password-reset")
    ResponseEntity<TemporaryPasswordResponse> resetPassword(@PathVariable String username) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(new TemporaryPasswordResponse(manageUsers.resetPassword(username)));
    }

    /** {@code source}: {@code LOCAL} (default) or {@code LDAP}. */
    record CreateUserRequest(@NotBlank @Size(max = 100) String username,
                             @NotBlank @Size(max = 255) String displayName,
                             @NotBlank @Email @Size(max = 320) String email,
                             String source) {
    }

    record UpdateUserRequest(@NotBlank @Size(max = 255) String displayName,
                             @NotBlank @Email @Size(max = 320) String email,
                             @NotNull Boolean enabled,
                             @NotNull Integer version) {
    }

    record UserAuthorityRequest(@NotBlank String authority, LocalDate validFrom, LocalDate validTo) {
    }

    record TemporaryPasswordResponse(String temporaryPassword) {

        @Override
        public String toString() {
            return "TemporaryPasswordResponse[temporaryPassword=***]";
        }
    }
}
