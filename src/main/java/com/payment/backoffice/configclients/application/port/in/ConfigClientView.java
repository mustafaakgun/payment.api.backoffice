package com.payment.backoffice.configclients.application.port.in;

/** A client application of the config-server; its password is never shown again after it was issued. */
public record ConfigClientView(String name, boolean enabled, Integer version) {
}
