package com.payment.backoffice.configclients.application;

import com.payment.backoffice.configclients.application.port.in.ConfigClientView;
import com.payment.backoffice.configclients.application.port.in.IssuedClientPassword;
import com.payment.backoffice.configclients.application.port.in.ManageConfigClientsUseCase;
import com.payment.backoffice.configclients.application.port.out.ConfigServerClients;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * The config-server keeps the clients; the backoffice decides who may change them (endpoint authorities) and
 * records who did ({@code currentUser} of the log line, {@code audit.api_calls}). No password is ever logged.
 */
@Service
class ConfigClientService implements ManageConfigClientsUseCase {

    private static final Logger log = LoggerFactory.getLogger(ConfigClientService.class);

    private final ConfigServerClients configServer;

    ConfigClientService(ConfigServerClients configServer) {
        this.configServer = configServer;
    }

    @Override
    public List<ConfigClientView> findAll() {
        return configServer.findAll();
    }

    @Override
    public IssuedClientPassword register(String name) {
        IssuedClientPassword issued = configServer.register(name);
        log.info("Config client registered: {}", issued.name());
        return issued;
    }

    @Override
    public IssuedClientPassword resetPassword(String name) {
        IssuedClientPassword issued = configServer.resetPassword(name);
        log.info("Config client password reset: {}", issued.name());
        return issued;
    }

    @Override
    public ConfigClientView changeEnabled(String name, boolean enabled, Integer version) {
        ConfigClientView view = configServer.changeEnabled(name, enabled, version);
        log.info("Config client {}: {}", enabled ? "enabled" : "disabled", name);
        return view;
    }
}
