package com.payment.backoffice.configclients.application.port.out;

import com.payment.backoffice.configclients.application.port.in.ConfigClientView;
import com.payment.backoffice.configclients.application.port.in.IssuedClientPassword;

import java.util.List;

/**
 * The config-server's client management API. Its refusals arrive as the common exceptions (409, 404, 400); an
 * unreachable or refusing config-server as {@code ConfigServerUnavailableException} (503).
 */
public interface ConfigServerClients {

    List<ConfigClientView> findAll();

    IssuedClientPassword register(String name);

    IssuedClientPassword resetPassword(String name);

    ConfigClientView changeEnabled(String name, boolean enabled, Integer version);
}
