package com.payment.backoffice.access.application.port.out;

import com.payment.backoffice.access.domain.MenuCatalog;

/** The menu entries written by the migrations. */
public interface MenuCatalogStore {

    MenuCatalog load();
}
