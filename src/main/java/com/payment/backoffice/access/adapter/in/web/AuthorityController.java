package com.payment.backoffice.access.adapter.in.web;

import com.payment.backoffice.access.application.port.in.AuthorityCommand;
import com.payment.backoffice.access.application.port.in.AuthorityView;
import com.payment.backoffice.access.application.port.in.ManageAuthoritiesUseCase;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Set;

/**
 * Authorities: the menu entries of their holders. Which endpoints an authority may call is
 * set on the endpoints ({@code /api/access/endpoints}). A change applies at each holder's next request.
 */
@RestController
@RequestMapping("/api/access/authorities")
class AuthorityController {

    private final ManageAuthoritiesUseCase authorities;

    AuthorityController(ManageAuthoritiesUseCase authorities) {
        this.authorities = authorities;
    }

    @GetMapping
    List<AuthorityView> findAll() {
        return authorities.findAll();
    }

    @GetMapping("/{code}")
    AuthorityView findByCode(@PathVariable String code) {
        return authorities.findByCode(code);
    }

    @PostMapping
    ResponseEntity<AuthorityView> create(@Valid @RequestBody CreateAuthorityRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authorities.create(request.code(),
                new AuthorityCommand(request.name(), request.description(), true, request.menus(), null)));
    }

    @PutMapping("/{code}")
    AuthorityView update(@PathVariable String code, @Valid @RequestBody UpdateAuthorityRequest request) {
        return authorities.update(code, new AuthorityCommand(request.name(), request.description(), request.enabled(),
                request.menus(), request.version()));
    }

    record CreateAuthorityRequest(@NotBlank @Size(max = 50) String code,
                              @NotBlank @Size(max = 200) String name,
                              @Size(max = 500) String description,
                              Set<String> menus) {
    }

    record UpdateAuthorityRequest(@NotBlank @Size(max = 200) String name,
                              @Size(max = 500) String description,
                              @NotNull Boolean enabled,
                              Set<String> menus,
                                  @NotNull Integer version) {
    }
}
