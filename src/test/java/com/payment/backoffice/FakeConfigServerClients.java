package com.payment.backoffice;

import com.payment.backoffice.configclients.application.port.in.ConfigClientView;
import com.payment.backoffice.configclients.application.port.in.IssuedClientPassword;
import com.payment.backoffice.configclients.application.port.out.ConfigServerClients;
import com.payment.common.core.exception.ConflictException;
import com.payment.common.core.exception.ResourceNotFoundException;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentSkipListMap;

/**
 * The config-server's client API in memory, for the backoffice's integration tests (one context: part of
 * {@link BackofficeIntegrationTestBase}). Answers like the config-server: 409 for a taken name or a stale version,
 * 404 for an unknown one. The REST adapter itself is tested against a mock server
 * ({@code RestConfigServerClientsTest}).
 */
public class FakeConfigServerClients implements ConfigServerClients {

    private final Map<String, ConfigClientView> clients = new ConcurrentSkipListMap<>();

    public void clear() {
        clients.clear();
    }

    @Override
    public List<ConfigClientView> findAll() {
        return List.copyOf(clients.values());
    }

    @Override
    public IssuedClientPassword register(String name) {
        if (clients.putIfAbsent(name, new ConfigClientView(name, true, 0)) != null) {
            throw new ConflictException("config-clients.conflict", "Client name already exists");
        }
        return new IssuedClientPassword(name, UUID.randomUUID().toString());
    }

    @Override
    public IssuedClientPassword resetPassword(String name) {
        ConfigClientView client = existing(name);
        clients.put(name, new ConfigClientView(name, client.enabled(), client.version() + 1));
        return new IssuedClientPassword(name, UUID.randomUUID().toString());
    }

    @Override
    public ConfigClientView changeEnabled(String name, boolean enabled, Integer version) {
        ConfigClientView client = existing(name);
        if (!client.version().equals(version)) {
            throw new ConflictException("config-clients.conflict", "changed meanwhile");
        }
        ConfigClientView changed = new ConfigClientView(name, enabled, version + 1);
        clients.put(name, changed);
        return changed;
    }

    private ConfigClientView existing(String name) {
        ConfigClientView client = clients.get(name);
        if (client == null) {
            throw new ResourceNotFoundException("config client", name);
        }
        return client;
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class Config {

        @Bean
        @Primary
        FakeConfigServerClients fakeConfigServerClients() {
            return new FakeConfigServerClients();
        }
    }
}
