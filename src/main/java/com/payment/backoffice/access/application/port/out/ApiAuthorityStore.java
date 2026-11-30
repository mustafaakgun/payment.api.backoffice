package com.payment.backoffice.access.application.port.out;

import com.payment.backoffice.access.domain.ApiEndpoint;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/** This application's rows of {@code security.api_authorities}: only restricted endpoints are stored. */
public interface ApiAuthorityStore {

    /** Every restricted endpoint of this application with its authorities. */
    List<ApiEndpoint> findAll();

    Optional<ApiEndpoint> find(String httpMethod, String pathPattern);

    /** Stores exactly these authorities for the endpoint; empty removes its rows. */
    void replace(String httpMethod, String pathPattern, Set<String> authorities);
}
