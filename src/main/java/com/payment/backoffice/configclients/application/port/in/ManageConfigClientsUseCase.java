package com.payment.backoffice.configclients.application.port.in;

import java.util.List;

/** The config-server's client applications, managed from the backoffice. Changes apply at the client's next call. */
public interface ManageConfigClientsUseCase {

    List<ConfigClientView> findAll();

    /** A taken name is {@code config-clients.name-taken} (409); a reserved or invalid name 400. */
    IssuedClientPassword register(String name);

    /** The old password stops working at once; an unknown name is 404. */
    IssuedClientPassword resetPassword(String name);

    /** {@code version} as last read: a stale one is 409. */
    ConfigClientView changeEnabled(String name, boolean enabled, Integer version);
}
