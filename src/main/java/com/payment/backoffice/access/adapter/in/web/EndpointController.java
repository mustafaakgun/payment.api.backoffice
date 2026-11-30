package com.payment.backoffice.access.adapter.in.web;

import com.payment.backoffice.access.application.port.in.CodeEndpoint;
import com.payment.backoffice.access.application.port.in.EndpointView;
import com.payment.backoffice.access.application.port.in.ManageEndpointsUseCase;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Set;

/**
 * The endpoints page ({@code access.endpoints}): every endpoint of the backoffice (from the code) and the authorities
 * that may call it. An endpoint without authorities is open to every enabled user; the access module's own endpoints
 * ({@code protected}) are changed by migrations only.
 */
@RestController
@RequestMapping("/api/access/endpoints")
class EndpointController {

    private final ManageEndpointsUseCase endpoints;
    private final HandlerEndpoints handlerEndpoints;

    EndpointController(ManageEndpointsUseCase endpoints, HandlerEndpoints handlerEndpoints) {
        this.endpoints = endpoints;
        this.handlerEndpoints = handlerEndpoints;
    }

    /** {@code restricted}: with / without authorities; omitted = both. */
    @GetMapping
    List<EndpointView> findAll(@RequestParam(required = false) Boolean restricted) {
        return endpoints.find(inCode(), restricted);
    }

    /**
     * {@code authorities}: {@code auth:<CODE>}, any one allows the call; empty = open to every user (the rows are
     * removed). The endpoint is named as in the code: {@code POST} + {@code /api/config-clients/{name}/password}.
     */
    @PutMapping("/authorities")
    EndpointView replaceAuthorities(@Valid @RequestBody AuthoritiesRequest request) {
        return endpoints.replaceAuthorities(inCode(), request.httpMethod(), request.pathPattern(),
                request.authorities());
    }

    private List<CodeEndpoint> inCode() {
        return handlerEndpoints.all().stream()
                .map(e -> new CodeEndpoint(e.httpMethod(), e.pathPattern(), e.handler()))
                .toList();
    }

    record AuthoritiesRequest(@NotBlank @Size(max = 10) String httpMethod,
                              @NotBlank @Size(max = 300) String pathPattern,
                              @NotNull @Size(max = 50) Set<String> authorities) {
    }
}
