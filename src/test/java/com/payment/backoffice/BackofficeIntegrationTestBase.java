package com.payment.backoffice;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.MountableFile;

import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * One context for every backoffice integration test: real PostgreSQL (all platform-database migrations) and a real
 * Keycloak with the realm of {@code keycloak/backoffice-realm.json} (the file {@code compose.yaml} imports). Logins
 * are real password grants; tokens are validated by the resource server as in production.
 * <p>
 * Each test starts with the seed data only (bo-admin in ADMIN, the endpoints' authorities of the migrations); Keycloak
 * users created by a test stay, so every test uses its own user names ({@link #unique(String)}). The config-server
 * is {@link FakeConfigServerClients}.
 */
@SpringBootTest
@Import(FakeConfigServerClients.Config.class)
@Testcontainers(disabledWithoutDocker = true)
public abstract class BackofficeIntegrationTestBase {

    protected static final String ADMIN = "bo-admin";
    protected static final String ADMIN_PASSWORD = "Backoffice.Admin.2026";

    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    static final GenericContainer<?> KEYCLOAK = new GenericContainer<>("quay.io/keycloak/keycloak:26.0.7")
            .withCommand("start-dev", "--import-realm")
            .withCopyFileToContainer(MountableFile.forHostPath(Path.of("..", "keycloak", "backoffice-realm.json")),
                    "/opt/keycloak/data/import/backoffice-realm.json")
            .withExposedPorts(8080)
            .waitingFor(Wait.forHttp("/realms/backoffice/.well-known/openid-configuration")
                    .forStatusCode(200)
                    .withStartupTimeout(Duration.ofMinutes(3)));

    static {
        POSTGRES.start();
        KEYCLOAK.start();
    }

    private static final AtomicInteger SEQUENCE = new AtomicInteger();
    /** security.api_authorities as the migrations left it, restored before every test. */
    private static List<Map<String, Object>> seedAuthorities;

    @DynamicPropertySource
    static void keycloakProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.security.oauth2.resourceserver.jwt.issuer-uri",
                () -> "http://" + KEYCLOAK.getHost() + ":" + KEYCLOAK.getMappedPort(8080) + "/realms/backoffice");
    }

    @Autowired
    protected WebApplicationContext wac;

    @Autowired
    protected JdbcTemplate jdbc;

    protected MockMvc mockMvc;

    @BeforeEach
    void resetDataAndBuildMockMvc() {
        if (seedAuthorities == null) {
            seedSampleItemsPage();
            seedAuthorities = jdbc.queryForList("SELECT * FROM security.api_authorities");
        }
        jdbc.update("DELETE FROM security.api_authorities");
        seedAuthorities.forEach(row -> jdbc.update("INSERT INTO security.api_authorities (app_name, http_method, "
                        + "path_pattern, authority, inserted_at, insert_user, insert_correlation_id, updated_at, "
                        + "update_user, update_correlation_id, application_channel) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                row.get("app_name"), row.get("http_method"), row.get("path_pattern"), row.get("authority"),
                row.get("inserted_at"), row.get("insert_user"), row.get("insert_correlation_id"),
                row.get("updated_at"), row.get("update_user"), row.get("update_correlation_id"),
                row.get("application_channel")));
        jdbc.update("DELETE FROM backoffice.user_authorities WHERE user_id <> "
                + "(SELECT id FROM backoffice.users WHERE username = 'bo-admin')");
        jdbc.update("DELETE FROM backoffice.users WHERE username <> 'bo-admin'");
        jdbc.update("DELETE FROM backoffice.authority_menu WHERE authority_id <> "
                + "(SELECT id FROM backoffice.authorities WHERE code = 'ADMIN')");

        jdbc.update("DELETE FROM backoffice.authorities WHERE code <> 'ADMIN'");
        jdbc.update("UPDATE backoffice.users SET enabled = TRUE, password_change_required = FALSE "
                + "WHERE username = 'bo-admin'");
        wac.getBean(SampleItemController.class).clear();
        wac.getBean(FakeConfigServerClients.class).clear();
        wac.getBean(com.payment.backoffice.access.application.port.in.EvictAccessUseCase.class).evictAll();
        mockMvc = MockMvcBuilders.webAppContextSetup(wac).apply(springSecurity()).build();
    }

    /**
     * The tests' business page ({@link SampleItemController}) as a migration would add one: menu group
     * {@code samples} with page {@code sample-items}, granted to ADMIN, every endpoint restricted to ADMIN. Seeded once,
     * before the snapshot of {@code security.api_authorities} that every test starts from.
     */
    private void seedSampleItemsPage() {
        String audit = "now(), 'test', 'test', now(), 'test', 'test', 'TEST'";
        jdbc.update("INSERT INTO backoffice.menu (menu_key, parent_key, kind, title_key, route, icon, sort_order, "
                + "management, inserted_at, insert_user, insert_correlation_id, updated_at, update_user, "
                + "update_correlation_id, application_channel) VALUES "
                + "('samples', NULL, 'GROUP', 'menu.samples', NULL, 'inventory', 100, FALSE, " + audit + "), "
                + "('sample-items', 'samples', 'PAGE', 'menu.sample-items', '/sample-items', 'package', 110, FALSE, "
                + audit + ") ON CONFLICT DO NOTHING");
        jdbc.update("INSERT INTO backoffice.authority_menu (authority_id, menu_key, inserted_at, insert_user, "
                + "insert_correlation_id, updated_at, update_user, update_correlation_id, application_channel) "
                + "SELECT id, 'sample-items', " + audit + " FROM backoffice.authorities WHERE code = 'ADMIN' "
                + "ON CONFLICT DO NOTHING");
        jdbc.update("INSERT INTO security.api_authorities (app_name, http_method, path_pattern, authority, "
                + "inserted_at, insert_user, insert_correlation_id, updated_at, update_user, update_correlation_id, "
                + "application_channel) "
                + "SELECT 'backoffice-api', e.method, e.path, 'auth:ADMIN', " + audit + " FROM (VALUES "
                + "('GET', '/api/sample-items'), ('GET', '/api/sample-items/{id}'), ('POST', '/api/sample-items'), "
                + "('PUT', '/api/sample-items/{id}'), ('PUT', '/api/sample-items/{id}/price'), "
                + "('DELETE', '/api/sample-items/{id}')) AS e (method, path) ON CONFLICT DO NOTHING");
    }

    /** A user name no other test uses (Keycloak keeps the users of earlier tests). */
    protected static String unique(String prefix) {
        return prefix + "-" + System.nanoTime() % 1_000_000 + "-" + SEQUENCE.incrementAndGet();
    }

    /** Logs in through {@code /api/auth/login}; returns the access token. */
    protected String login(String username, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return JsonPath.read(result.getResponse().getContentAsString(), "$.accessToken");
    }

    protected String loginAdmin() throws Exception {
        return login(ADMIN, ADMIN_PASSWORD);
    }

    /**
     * Sets the authorities that may call an endpoint ({@code auth:<CODE>}; none = every user), through the endpoints API
     * as the administrator.
     */
    protected void restrict(String adminToken, String httpMethod, String path, String... codes) throws Exception {
        List<String> authorities = new ArrayList<>();
        for (String code : codes) {
            authorities.add("\"auth:" + code + "\"");
        }
        mockMvc.perform(json(put("/api/access/endpoints/authorities"), adminToken,
                        "{\"httpMethod\":\"" + httpMethod + "\",\"pathPattern\":\"" + path
                                + "\",\"authorities\":" + authorities + "}"))
                .andExpect(status().isOk());
    }

    protected static MockHttpServletRequestBuilder bearer(MockHttpServletRequestBuilder request, String token) {
        return request.header("Authorization", "Bearer " + token);
    }

    protected static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String token,
                                                        String body) {
        return bearer(request, token).contentType(MediaType.APPLICATION_JSON).content(body);
    }
}
