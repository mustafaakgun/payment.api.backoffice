package com.payment.backoffice.configclients;

import com.jayway.jsonpath.JsonPath;
import com.payment.backoffice.BackofficeIntegrationTestBase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The config clients page: who may list, register, enable/disable (the authorities its endpoints name) and reset a
 * password (an action). The config-server is the in-memory fake of the test base.
 */
class ConfigClientIntegrationTest extends BackofficeIntegrationTestBase {

    private static final String NEW_PASSWORD = "Operator.Password.2026";

    private String admin;

    @BeforeEach
    void adminToken() throws Exception {
        admin = loginAdmin();
    }

    @Test
    @DisplayName("ADMIN registers a client: the password once, not cached; a taken name is 409; then listed")
    void admin_registersClient() throws Exception {
        mockMvc.perform(json(post("/api/config-clients"), admin, "{\"name\":\"backoffice-api\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.name").value("backoffice-api"))
                .andExpect(jsonPath("$.password").isNotEmpty());
        mockMvc.perform(json(post("/api/config-clients"), admin, "{\"name\":\"backoffice-api\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("config-clients.conflict"));
        mockMvc.perform(json(post("/api/config-clients"), admin, "{\"name\":\"Not A Name\"}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(bearer(get("/api/config-clients"), admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].password").doesNotExist());
    }

    @Test
    @DisplayName("The authorities the endpoints name: viewers list only, operators register and disable; the password "
            + "reset is an endpoint of its own (ADMIN only)")
    void grants_areChecked() throws Exception {
        mockMvc.perform(json(post("/api/config-clients"), admin, "{\"name\":\"web-api\"}"))
                .andExpect(status().isCreated());
        createAuthority("CONFIG_VIEW", "[\"platform.config-clients\"]");
        createAuthority("CONFIG_OPS", "[\"platform.config-clients\"]");
        restrict(admin, "GET", "/api/config-clients", "ADMIN", "CONFIG_VIEW", "CONFIG_OPS");
        restrict(admin, "POST", "/api/config-clients", "ADMIN", "CONFIG_OPS");
        restrict(admin, "PUT", "/api/config-clients/{name}", "ADMIN", "CONFIG_OPS");
        String viewer = operator("CONFIG_VIEW");
        String ops = operator("CONFIG_OPS");
        String nobody = operator(null);

        mockMvc.perform(bearer(get("/api/config-clients"), nobody)).andExpect(status().isForbidden());
        mockMvc.perform(bearer(get("/api/config-clients"), viewer)).andExpect(status().isOk());
        mockMvc.perform(json(post("/api/config-clients"), viewer, "{\"name\":\"log-collector\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(json(post("/api/config-clients"), ops, "{\"name\":\"log-collector\"}"))
                .andExpect(status().isCreated());
        mockMvc.perform(json(put("/api/config-clients/web-api"), ops, "{\"enabled\":false,\"version\":0}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enabled").value(false));
        mockMvc.perform(bearer(post("/api/config-clients/web-api/password"), ops))
                .andExpect(status().isForbidden());

        mockMvc.perform(bearer(post("/api/config-clients/web-api/password"), admin))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.password").isNotEmpty());
        mockMvc.perform(bearer(post("/api/config-clients/unknown-app/password"), admin))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("The menu shows the config clients page under the platform menu group")
    void menu_showsPage() throws Exception {
        mockMvc.perform(bearer(get("/api/me/menu"), admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.key == 'platform')].children[0].key").value("platform.config-clients"));
    }

    private void createAuthority(String code, String menus) throws Exception {
        mockMvc.perform(json(post("/api/access/authorities"), admin, "{\"code\":\"" + code + "\",\"name\":\"" + code
                        + "\",\"menus\":" + menus + "}"))
                .andExpect(status().isCreated());
    }

    /** A new user in the authority (null = none), password changed; returns their token. */
    private String operator(String authority) throws Exception {
        String username = unique("cfg");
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
