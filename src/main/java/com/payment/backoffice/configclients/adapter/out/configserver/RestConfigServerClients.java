package com.payment.backoffice.configclients.adapter.out.configserver;

import com.payment.backoffice.configclients.application.ConfigServerUnavailableException;
import com.payment.backoffice.configclients.application.port.in.ConfigClientView;
import com.payment.backoffice.configclients.application.port.in.IssuedClientPassword;
import com.payment.backoffice.configclients.application.port.out.ConfigServerClients;
import com.payment.common.core.exception.ConflictException;
import com.payment.common.core.exception.InvalidRequestException;
import com.payment.common.core.exception.ResourceNotFoundException;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * {@link ConfigServerClients} over the config-server's {@code /api/config/clients}, with a client-credentials token
 * kept until shortly before it expires. The config-server's 409 / 404 / 400 become the same answers here; anything
 * else (401/403 for a wrong secret or a missing role, 5xx, unreachable) is 503.
 */
class RestConfigServerClients implements ConfigServerClients {

    private static final ParameterizedTypeReference<List<ConfigClientView>> CLIENTS =
            new ParameterizedTypeReference<>() { };
    private static final ParameterizedTypeReference<Map<String, Object>> MAP = new ParameterizedTypeReference<>() { };

    private final RestClient client;
    private final ConfigServerProperties properties;
    private volatile CachedToken token;

    RestConfigServerClients(RestClient client, ConfigServerProperties properties) {
        this.client = client;
        this.properties = properties;
    }

    @Override
    public List<ConfigClientView> findAll() {
        List<ConfigClientView> clients = call(null, () -> client.get()
                .uri(properties.clientsUri())
                .headers(h -> h.setBearerAuth(accessToken()))
                .retrieve()
                .body(CLIENTS), "list clients");
        return clients == null ? List.of() : clients;
    }

    @Override
    public IssuedClientPassword register(String name) {
        return call(name, () -> client.post()
                .uri(properties.clientsUri())
                .headers(h -> h.setBearerAuth(accessToken()))
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("name", name))
                .retrieve()
                .body(IssuedClientPassword.class), "register a client");
    }

    @Override
    public IssuedClientPassword resetPassword(String name) {
        return call(name, () -> client.post()
                .uri(properties.clientsUri() + "/{name}/password", name)
                .headers(h -> h.setBearerAuth(accessToken()))
                .retrieve()
                .body(IssuedClientPassword.class), "reset a client password");
    }

    @Override
    public ConfigClientView changeEnabled(String name, boolean enabled, Integer version) {
        return call(name, () -> client.put()
                .uri(properties.clientsUri() + "/{name}", name)
                .headers(h -> h.setBearerAuth(accessToken()))
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("enabled", enabled, "version", version))
                .retrieve()
                .body(ConfigClientView.class), "change a client");
    }

    private <T> T call(String name, Supplier<T> request, String action) {
        try {
            return request.get();
        } catch (HttpClientErrorException ex) {
            int status = ex.getStatusCode().value();
            if (status == 409) {
                throw new ConflictException("config-clients.conflict",
                        detail(ex, "the client exists already or was changed meanwhile"));
            }
            if (status == 404) {
                throw new ResourceNotFoundException("config client", name);
            }
            if (status == 400) {
                throw new InvalidRequestException("config-clients.invalid", detail(ex, "the config-server refused it"));
            }
            if (status == 401) {
                token = null;
            }
            throw new ConfigServerUnavailableException("The config-server refused to " + action + ": " + status, ex);
        } catch (RestClientException ex) {
            throw new ConfigServerUnavailableException("The config-server is unreachable (" + action + ")", ex);
        }
    }

    /** The config-server's Problem Details text, which names no secret (e.g. "the name is reserved"). */
    private static String detail(HttpClientErrorException ex, String fallback) {
        try {
            ProblemDetail problem = ex.getResponseBodyAs(ProblemDetail.class);
            return problem != null && problem.getDetail() != null ? problem.getDetail() : fallback;
        } catch (RuntimeException unreadable) {
            return fallback;
        }
    }

    private String accessToken() {
        CachedToken current = token;
        if (current != null && current.validUntil().isAfter(Instant.now())) {
            return current.value();
        }
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "client_credentials");
        form.add("client_id", properties.clientId());
        form.add("client_secret", properties.clientSecret());
        Map<String, Object> response;
        try {
            response = client.post().uri(properties.tokenUri())
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .body(MAP);
        } catch (RestClientException ex) {
            throw new ConfigServerUnavailableException("No token for the config-server from Keycloak", ex);
        }
        if (response == null || response.get("access_token") == null) {
            throw new ConfigServerUnavailableException("Keycloak returned no token for the config-server", null);
        }
        long expiresIn = ((Number) response.getOrDefault("expires_in", 60)).longValue();
        CachedToken fresh = new CachedToken(String.valueOf(response.get("access_token")),
                Instant.now().plusSeconds(Math.max(5, expiresIn - 30)));
        token = fresh;
        return fresh.value();
    }

    private record CachedToken(String value, Instant validUntil) {
    }
}
