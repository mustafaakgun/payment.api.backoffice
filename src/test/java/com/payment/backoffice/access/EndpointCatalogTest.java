package com.payment.backoffice.access;

import com.payment.backoffice.BackofficeIntegrationTestBase;
import com.payment.backoffice.access.adapter.in.web.EndpointCatalog;
import com.payment.backoffice.access.application.port.in.FindScreensQuery;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.assertj.core.api.Assertions.assertThat;

/** The code's endpoint requirements against the migrations: nothing unprotected, nothing unknown. */
class EndpointCatalogTest extends BackofficeIntegrationTestBase {

    @Autowired
    EndpointCatalog catalog;

    @Autowired
    FindScreensQuery screens;

    @Test
    @DisplayName("Every endpoint states its requirement; every screen and permission it names exists")
    void everyEndpointIsProtectedByKnownGrants() {
        var endpoints = catalog.endpoints();
        assertThat(endpoints).isNotEmpty();
        assertThat(endpoints).filteredOn(e -> e.kind().equals("NONE")).isEmpty();
        assertThat(endpoints).filteredOn(e -> e.kind().equals("SCREEN"))
                .allSatisfy(e -> assertThat(screens.screenKeys()).contains(e.screen()));
        assertThat(endpoints).filteredOn(e -> e.kind().equals("PERMISSION"))
                .allSatisfy(e -> assertThat(screens.permissionCodes()).contains(e.permission()));
        assertThat(endpoints).filteredOn(e -> e.kind().equals("PUBLIC"))
                .allSatisfy(e -> assertThat(e.path()).startsWith("/api/auth/"));
    }
}
