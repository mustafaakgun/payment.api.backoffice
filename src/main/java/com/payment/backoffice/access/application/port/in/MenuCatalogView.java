package com.payment.backoffice.access.application.port.in;

import java.util.List;

/** The menu entries an authority can be given (its pages), as the menu tree. */
public record MenuCatalogView(List<CatalogNode> menus) {

    public record CatalogNode(String key, String kind, String titleKey, String route, String icon, boolean management,
                              List<CatalogNode> children) {
    }
}
