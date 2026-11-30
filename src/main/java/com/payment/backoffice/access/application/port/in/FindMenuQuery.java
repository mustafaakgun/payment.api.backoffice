package com.payment.backoffice.access.application.port.in;

import java.util.Set;

public interface FindMenuQuery {

    MenuCatalogView catalog();

    /** Menu keys that exist. */
    Set<String> menuKeys();
}
