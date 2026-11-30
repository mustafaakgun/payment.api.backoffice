package com.payment.backoffice.access.adapter.in.web;

import com.payment.backoffice.access.application.port.in.FindMenuQuery;
import com.payment.backoffice.access.application.port.in.MenuCatalogView;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** What an authority can be given (the authorities page's matrix): the menu tree, groups and pages. */
@RestController
class MenuController {

    private final FindMenuQuery menus;

    MenuController(FindMenuQuery menus) {
        this.menus = menus;
    }

    @GetMapping("/api/access/menu")
    MenuCatalogView menus() {
        return menus.catalog();
    }
}
