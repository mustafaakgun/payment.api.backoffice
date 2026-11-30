package com.payment.backoffice.access;

import com.jayway.jsonpath.JsonPath;
import com.payment.backoffice.BackofficeIntegrationTestBase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The endpoint rule: an endpoint without authorities is open to every enabled user, with authorities only to their holders;
 * only restricted endpoints have rows; the access module's endpoints are kept by migrations; a user who must change
 * the password reaches only /api/me.
 */
class EndpointAuthorizationIntegrationTest extends BackofficeIntegrationTestBase {

    private static final String NEW_PASSWORD = "Operator.Password.2026";

    private String admin;

    @BeforeEach
    void adminToken() throws Exception {
        admin = loginAdmin();
    }

    @Test
    @DisplayName("No authorities: every enabled user; authorities: only their holders - applied at the next request")
    void authoritiesOfAnEndpoint() throws Exception {
        createAuthority("ITEM_READ");
        String nobody = operator(null);
        String reader = operator("ITEM_READ");

        mockMvc.perform(bearer(get("/api/sample-items"), nobody)).andExpect(status().isForbidden());

        restrict(admin, "GET", "/api/sample-items");
        mockMvc.perform(bearer(get("/api/sample-items"), nobody)).andExpect(status().isOk());

        restrict(admin, "GET", "/api/sample-items", "ADMIN", "ITEM_READ");
        mockMvc.perform(bearer(get("/api/sample-items"), nobody))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("auth.forbidden"));
        mockMvc.perform(bearer(get("/api/sample-items"), reader)).andExpect(status().isOk());
        mockMvc.perform(bearer(get("/api/me"), reader))
                .andExpect(jsonPath("$.endpoints").value(hasItem("GET /api/sample-items")))
                .andExpect(jsonPath("$.endpoints").value(not(hasItem("POST /api/sample-items"))));
    }

    @Test
    @DisplayName("Endpoints come from the code with their authorities; the access module's are protected; authorities "
            + "are checked; no authorities = no rows")
    void managementRules() throws Exception {
        mockMvc.perform(bearer(get("/api/access/endpoints").param("restricted", "false"), admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].pathPattern").value(hasItem("/api/me")))
                .andExpect(jsonPath("$[*].pathPattern").value(not(hasItem("/api/sample-items/{id}/price"))))
                .andExpect(jsonPath("$[*].pathPattern").value(not(hasItem("/api/auth/login"))));
        mockMvc.perform(bearer(get("/api/access/endpoints").param("restricted", "true"), admin))
                .andExpect(jsonPath("$[?(@.pathPattern == '/api/sample-items/{id}/price')].handler")
                        .value(hasItem("SampleItemController#changePrice")))
                .andExpect(jsonPath("$[?(@.pathPattern == '/api/sample-items/{id}/price')].authorities[0]")
                        .value(hasItem("auth:ADMIN")));

        mockMvc.perform(json(put("/api/access/endpoints/authorities"), admin, body("GET", "/api/access/users", "")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("access.endpoints.protected"));
        mockMvc.perform(json(put("/api/access/endpoints/authorities"), admin, body("POST", "/api/sample-items", "\"ADMIN\"")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("access.authority.invalid"));
        mockMvc.perform(json(put("/api/access/endpoints/authorities"), admin,
                        body("POST", "/api/sample-items", "\"auth:NOBODY\"")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("access.unknown-authority"));
        mockMvc.perform(json(put("/api/access/endpoints/authorities"), admin,
                        body("GET", "/api/nowhere", "\"auth:ADMIN\"")))
                .andExpect(status().isNotFound());

        restrict(admin, "POST", "/api/sample-items", "ADMIN");
        assertThat(rows("POST", "/api/sample-items")).isEqualTo(1);
        restrict(admin, "POST", "/api/sample-items");
        assertThat(rows("POST", "/api/sample-items")).isZero();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM audit.data_changes "
                + "WHERE table_name = 'security.api_authorities'", Long.class)).isPositive();
    }

    @Test
    @DisplayName("Authorities of an endpoint no longer in the code are listed and can be cleared, not changed")
    void staleRows() throws Exception {
        jdbc.update("INSERT INTO security.api_authorities (app_name, http_method, path_pattern, authority, "
                + "inserted_at, insert_user, insert_correlation_id, updated_at, update_user, update_correlation_id, "
                + "application_channel) VALUES ('backoffice-api', 'GET', '/api/gone', 'auth:ADMIN', "
                + "now(), 'test', 'test', now(), 'test', 'test', 'BACKOFFICE')");
        wac.getBean(com.payment.backoffice.access.application.port.in.EvictAccessUseCase.class).evictAll();

        mockMvc.perform(bearer(get("/api/access/endpoints"), admin))
                .andExpect(jsonPath("$[?(@.pathPattern == '/api/gone')].inCode").value(hasItem(false)));
        mockMvc.perform(json(put("/api/access/endpoints/authorities"), admin,
                        body("GET", "/api/gone", "\"auth:ADMIN\"")))
                .andExpect(status().isNotFound());
        mockMvc.perform(json(put("/api/access/endpoints/authorities"), admin, body("GET", "/api/gone", "")))
                .andExpect(status().isOk());
        assertThat(rows("GET", "/api/gone")).isZero();
    }

    @Test
    @DisplayName("A user who must change the password reaches only /api/me, also on open endpoints")
    void passwordChange_onlyMe() throws Exception {
        restrict(admin, "GET", "/api/sample-items");
        String username = unique("fresh");
        MvcResult created = mockMvc.perform(json(post("/api/access/users"), admin,
                        "{\"username\":\"" + username + "\",\"displayName\":\"Fresh\",\"email\":\"" + username
                                + "@backoffice.local\"}"))
                .andExpect(status().isCreated()).andReturn();
        String token = login(username,
                JsonPath.read(created.getResponse().getContentAsString(), "$.temporaryPassword"));

        mockMvc.perform(bearer(get("/api/sample-items"), token)).andExpect(status().isForbidden());
        mockMvc.perform(bearer(get("/api/me"), token)).andExpect(status().isOk());
        mockMvc.perform(bearer(get("/api/me/menu"), token)).andExpect(status().isOk());
    }

    @Test
    @DisplayName("Without a token: 401, open endpoints included")
    void noToken() throws Exception {
        restrict(admin, "GET", "/api/sample-items");
        mockMvc.perform(get("/api/sample-items"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("auth.unauthenticated"));
        mockMvc.perform(get("/api/me")).andExpect(status().isUnauthorized());
    }

    // --- helpers -------------------------------------------------------------------------------------------

    private static String body(String httpMethod, String path, String authorities) {
        return "{\"httpMethod\":\"" + httpMethod + "\",\"pathPattern\":\"" + path + "\",\"authorities\":["
                + authorities + "]}";
    }

    private int rows(String httpMethod, String path) {
        return jdbc.queryForObject("SELECT count(*) FROM security.api_authorities WHERE app_name = 'backoffice-api' "
                + "AND http_method = ? AND path_pattern = ?", Integer.class, httpMethod, path);
    }

    private void createAuthority(String code) throws Exception {
        mockMvc.perform(json(post("/api/access/authorities"), admin, "{\"code\":\"" + code + "\",\"name\":\"" + code
                        + "\",\"menus\":[\"sample-items\"]}"))
                .andExpect(status().isCreated());
    }

    /** A new user in the authority (null = none), password changed; returns their token. */
    private String operator(String authority) throws Exception {
        String username = unique("ep");
        MvcResult created = mockMvc.perform(json(post("/api/access/users"), admin,
                        "{\"username\":\"" + username + "\",\"displayName\":\"Operator " + username
                                + "\",\"email\":\"" + username + "@backoffice.local\"}"))
                .andExpect(status().isCreated()).andReturn();
        String temporary = JsonPath.read(created.getResponse().getContentAsString(), "$.temporaryPassword");
        if (authority != null) {
            mockMvc.perform(json(put("/api/access/users/" + username + "/authorities"), admin,
                            "[{\"authority\":\"" + authority + "\"}]"))
                    .andExpect(status().isOk());
        }
        String token = login(username, temporary);
        mockMvc.perform(json(put("/api/me/password"), token,
                        "{\"currentPassword\":\"" + temporary + "\",\"newPassword\":\"" + NEW_PASSWORD + "\"}"))
                .andExpect(status().isNoContent());
        return token;
    }
}
