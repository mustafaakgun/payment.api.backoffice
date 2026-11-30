package com.payment.backoffice.configclients.adapter.in.web;

import com.payment.backoffice.configclients.application.port.in.ConfigClientView;
import com.payment.backoffice.configclients.application.port.in.IssuedClientPassword;
import com.payment.backoffice.configclients.application.port.in.ManageConfigClientsUseCase;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.http.CacheControl;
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

/**
 * The config clients page: list, register, enable/disable (the authorities are set on the endpoints,
 * {@code security.api_authorities}); a new password for an existing client has an endpoint of its own, since it stops the running application's next config read until it gets the new one.
 * A password is in the response once and never cached.
 */
@RestController
@RequestMapping("/api/config-clients")
class ConfigClientController {

    private final ManageConfigClientsUseCase manageClients;

    ConfigClientController(ManageConfigClientsUseCase manageClients) {
        this.manageClients = manageClients;
    }

    @GetMapping
    List<ConfigClientView> findAll() {
        return manageClients.findAll();
    }

    @PostMapping
    ResponseEntity<IssuedClientPassword> register(@Valid @RequestBody RegisterClientRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).cacheControl(CacheControl.noStore())
                .body(manageClients.register(request.name()));
    }

    @PostMapping("/{name}/password")
    ResponseEntity<IssuedClientPassword> resetPassword(@PathVariable String name) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(manageClients.resetPassword(name));
    }

    @PutMapping("/{name}")
    ConfigClientView update(@PathVariable String name, @Valid @RequestBody UpdateClientRequest request) {
        return manageClients.changeEnabled(name, request.enabled(), request.version());
    }

    /** The application's {@code spring.application.name}. */
    record RegisterClientRequest(@NotBlank @Size(max = 100) @Pattern(regexp = "[a-z0-9][a-z0-9-]*") String name) {
    }

    record UpdateClientRequest(@NotNull Boolean enabled, @NotNull Integer version) {
    }
}
