package com.payment.backoffice.configclients.application.port.in;

/**
 * A password the config-server has just issued: shown once to the operator, who sets it as the application's
 * {@code CONFIG_CLIENT_PASSWORD}. Never logged or stored by the backoffice.
 */
public record IssuedClientPassword(String name, String password) {

    @Override
    public String toString() {
        return "IssuedClientPassword[name=" + name + ", password=******]";
    }
}
