package com.payment.backoffice.access.application.port.out;

import com.payment.backoffice.access.domain.AccessCatalog;

/** The screens and permissions written by the migrations. */
public interface AccessCatalogStore {

    AccessCatalog load();
}
