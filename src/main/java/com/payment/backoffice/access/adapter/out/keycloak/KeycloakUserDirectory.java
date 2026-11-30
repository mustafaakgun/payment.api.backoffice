package com.payment.backoffice.access.adapter.out.keycloak;

import com.payment.backoffice.access.application.DirectoryUnavailableException;
import com.payment.backoffice.access.application.port.out.IdentityDirectory;
import com.payment.common.core.exception.BusinessRuleException;
import com.payment.common.core.exception.ConflictException;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.net.URI;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * {@link IdentityDirectory} over the Keycloak Admin REST API, with a client-credentials token of the admin client
 * (kept until shortly before it expires). Keycloak's password policy decides whether a password is accepted; a
 * rejection is {@code access.password-policy}. Passwords are set as permanent: that the user must change the one an
 * administrator gave is tracked by the backoffice (a temporary password would block the password grant).
 */
class KeycloakUserDirectory implements IdentityDirectory {

    private static final ParameterizedTypeReference<List<Map<String, Object>>> USERS =
            new ParameterizedTypeReference<>() { };
    private static final ParameterizedTypeReference<Map<String, Object>> MAP = new ParameterizedTypeReference<>() { };

    private final RestClient client;
    private final KeycloakDirectoryProperties properties;
    private volatile CachedToken token;

    KeycloakUserDirectory(RestClient client, KeycloakDirectoryProperties properties) {
        this.client = client;
        this.properties = properties;
    }

    @Override
    public String createUser(String username, String displayName, String email, String password) {
        String[] names = names(displayName);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("username", username);
        body.put("enabled", true);
        body.put("firstName", names[0]);
        body.put("lastName", names[1]);
        body.put("email", email);
        body.put("emailVerified", true);
        body.put("credentials", List.of(credential(password)));
        ResponseEntity<Void> response = call(() -> client.post()
                .uri(properties.adminBaseUri() + "/users")
                .headers(h -> h.setBearerAuth(adminToken()))
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .toBodilessEntity(), "create user");
        URI location = response.getHeaders().getLocation();
        if (location == null) {
            throw new DirectoryUnavailableException("Keycloak created the user without a Location header", null);
        }
        String path = location.getPath();
        return path.substring(path.lastIndexOf('/') + 1);
    }

    @Override
    public Optional<String> findUserId(String username) {
        List<Map<String, Object>> users = call(() -> client.get()
                .uri(properties.adminBaseUri() + "/users?exact=true&username={username}", username)
                .headers(h -> h.setBearerAuth(adminToken()))
                .retrieve()
                .body(USERS), "find user");
        return users == null ? Optional.empty()
                : users.stream().findFirst().map(user -> String.valueOf(user.get("id")));
    }

    @Override
    public void setPassword(String userId, String password) {
        call(() -> client.put()
                .uri(properties.adminBaseUri() + "/users/{id}/reset-password", userId)
                .headers(h -> h.setBearerAuth(adminToken()))
                .contentType(MediaType.APPLICATION_JSON)
                .body(credential(password))
                .retrieve()
                .toBodilessEntity(), "set password");
    }

    @Override
    public void setEnabled(String userId, boolean enabled) {
        call(() -> client.put()
                .uri(properties.adminBaseUri() + "/users/{id}", userId)
                .headers(h -> h.setBearerAuth(adminToken()))
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("enabled", enabled))
                .retrieve()
                .toBodilessEntity(), "enable/disable user");
    }

    @Override
    public boolean passwordMatches(String username, String password) {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "password");
        form.add("client_id", properties.loginClientId());
        form.add("username", username);
        form.add("password", password);
        Map<String, Object> tokens;
        try {
            tokens = client.post().uri(properties.tokenUri())
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .body(MAP);
        } catch (HttpClientErrorException ex) {
            if (ex.getStatusCode().value() == 400 || ex.getStatusCode().value() == 401) {
                return false;
            }
            throw new DirectoryUnavailableException("Keycloak rejected the password check: " + ex.getStatusCode(), ex);
        } catch (RestClientException ex) {
            throw new DirectoryUnavailableException("Keycloak is unreachable (password check)", ex);
        }
        closeSession(tokens);
        return true;
    }

    /** The check opened a session at Keycloak; it is not the user's backoffice session, so it is closed again. */
    private void closeSession(Map<String, Object> tokens) {
        Object refreshToken = tokens == null ? null : tokens.get("refresh_token");
        if (refreshToken == null) {
            return;
        }
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("client_id", properties.loginClientId());
        form.add("refresh_token", String.valueOf(refreshToken));
        try {
            client.post().uri(properties.logoutUri()).contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form).retrieve().toBodilessEntity();
        } catch (RestClientException ignored) {
            // best effort: the session ends at Keycloak's idle timeout anyway
        }
    }

    private String adminToken() {
        CachedToken current = token;
        if (current != null && current.validUntil().isAfter(Instant.now())) {
            return current.value();
        }
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "client_credentials");
        form.add("client_id", properties.adminClientId());
        form.add("client_secret", properties.adminClientSecret());
        Map<String, Object> response;
        try {
            response = client.post().uri(properties.tokenUri())
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .body(MAP);
        } catch (RestClientException ex) {
            throw new DirectoryUnavailableException("No admin token from Keycloak", ex);
        }
        if (response == null || response.get("access_token") == null) {
            throw new DirectoryUnavailableException("Keycloak returned no admin token", null);
        }
        long expiresIn = ((Number) response.getOrDefault("expires_in", 60)).longValue();
        CachedToken fresh = new CachedToken(String.valueOf(response.get("access_token")),
                Instant.now().plusSeconds(Math.max(5, expiresIn - 30)));
        token = fresh;
        return fresh.value();
    }

    /** Keycloak's answers to our failures: 409 = the user exists, 400 = rejected (mostly the password policy). */
    private static <T> T call(Supplier<T> request, String action) {
        try {
            return request.get();
        } catch (HttpClientErrorException ex) {
            HttpStatusCode status = ex.getStatusCode();
            if (status.value() == 409) {
                throw new ConflictException("access.identity-exists", "Keycloak already has a user with this name");
            }
            if (status.value() == 400) {
                throw new BusinessRuleException("access.password-policy",
                        "the password does not meet the password policy (length, letters, digits, history)");
            }
            if (status.value() == 404) {
                throw new BusinessRuleException("access.identity-not-found", "Keycloak has no such user");
            }
            throw new DirectoryUnavailableException("Keycloak refused to " + action + ": " + status, ex);
        } catch (RestClientException ex) {
            throw new DirectoryUnavailableException("Keycloak is unreachable (" + action + ")", ex);
        }
    }

    private static Map<String, Object> credential(String password) {
        return Map.of("type", "password", "value", password, "temporary", false);
    }

    /** First and last name from the display name (Keycloak's user profile asks for both). */
    private static String[] names(String displayName) {
        String name = displayName.trim();
        int space = name.lastIndexOf(' ');
        return space < 0 ? new String[]{name, name} : new String[]{name.substring(0, space), name.substring(space + 1)};
    }

    private record CachedToken(String value, Instant validUntil) {
    }
}
