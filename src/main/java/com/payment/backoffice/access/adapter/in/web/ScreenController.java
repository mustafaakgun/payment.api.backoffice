package com.payment.backoffice.access.adapter.in.web;

import com.payment.backoffice.access.application.port.in.FindScreensQuery;
import com.payment.backoffice.access.application.port.in.ScreenCatalogView;
import com.payment.backoffice.access.security.Level;
import com.payment.backoffice.access.security.RequiresAccess;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * What a group can be granted (the group screen's matrix), and which endpoint needs what (from the code's
 * annotations).
 */
@RestController
@RequestMapping("/api/access")
class ScreenController {

    private final FindScreensQuery screens;
    private final EndpointCatalog endpoints;

    ScreenController(FindScreensQuery screens, EndpointCatalog endpoints) {
        this.screens = screens;
        this.endpoints = endpoints;
    }

    @RequiresAccess(screen = AccessCodes.GROUPS, level = Level.READ)
    @GetMapping("/screens")
    ScreenCatalogView screens() {
        return screens.catalog();
    }

    @RequiresAccess(screen = AccessCodes.GROUPS, level = Level.READ)
    @GetMapping("/catalog")
    List<EndpointCatalog.Endpoint> catalog() {
        return endpoints.endpoints();
    }
}
