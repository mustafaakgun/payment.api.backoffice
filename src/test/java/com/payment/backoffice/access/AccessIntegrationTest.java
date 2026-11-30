package com.payment.backoffice.access;

import com.jayway.jsonpath.JsonPath;
import com.payment.backoffice.BackofficeIntegrationTestBase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Users, authorities and who holds them through the API, and what they allow: the endpoints that name the authority,
 * menu entries, changes applied without a new login, and the protection rules.
 */
class AccessIntegrationTest extends BackofficeIntegrationTestBase {

    private static final String NEW_PASSWORD = "Operator.Password.2026";

    private String admin;

    @BeforeEach
    void adminToken() throws Exception {
        admin = loginAdmin();
    }

    @Test
    @DisplayName("New user: temporary password once, must change it first, then works with the authority's endpoints")
    void newUser_changesPasswordThenWorks() throws Exception {
        createAuthority("OPS", "[\"sample-items\"]");
        restrict(admin, "GET", "/api/sample-items", "ADMIN", "OPS");
        String username = unique("ops");
        MvcResult created = mockMvc.perform(json(post("/api/access/users"), admin,
                        "{\"username\":\"" + username + "\",\"displayName\":\"Ops User\",\"email\":\"ops@x.local\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.user.source").value("LOCAL"))
                .andExpect(jsonPath("$.user.passwordChangeRequired").value(true))
                .andReturn();
        String temporary = JsonPath.read(created.getResponse().getContentAsString(), "$.temporaryPassword");
        setAuthorities(username, "[{\"authority\":\"OPS\"}]");

        String token = login(username, temporary);
        mockMvc.perform(bearer(get("/api/me"), token))
                .andExpect(jsonPath("$.passwordChangeRequired").value(true))
                .andExpect(jsonPath("$.menus").isEmpty());
        mockMvc.perform(bearer(get("/api/sample-items"), token)).andExpect(status().isForbidden());

        mockMvc.perform(json(put("/api/me/password"), token,
                        "{\"currentPassword\":\"" + temporary + "\",\"newPassword\":\"" + NEW_PASSWORD + "\"}"))
                .andExpect(status().isNoContent());

        mockMvc.perform(bearer(get("/api/sample-items"), token)).andExpect(status().isOk());
        mockMvc.perform(json(post("/api/sample-items"), token, "{\"name\":\"Pen\",\"price\":1.50,\"stock\":3}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("auth.forbidden"));
        mockMvc.perform(bearer(get("/api/access/users"), token)).andExpect(status().isForbidden());
        // the new password is the one Keycloak accepts now
        login(username, NEW_PASSWORD);
    }

    @Test
    @DisplayName("A change of an endpoint's authorities or of an authority applies at the holder's next request, same token")
    void authorityChange_appliesWithoutNewLogin() throws Exception {
        createAuthority("SALES", "[\"sample-items\"]");
        String user = operator("SALES");
        mockMvc.perform(json(post("/api/sample-items"), user, "{\"name\":\"Cup\",\"price\":2.00,\"stock\":1}"))
                .andExpect(status().isForbidden());

        restrict(admin, "POST", "/api/sample-items", "ADMIN", "SALES");
        restrict(admin, "PUT", "/api/sample-items/{id}", "ADMIN", "SALES");
        restrict(admin, "PUT", "/api/sample-items/{id}/price", "ADMIN", "SALES");
        mockMvc.perform(json(put("/api/access/authorities/SALES"), admin,
                        "{\"name\":\"Sales\",\"enabled\":true,\"menus\":[\"sample-items\"],\"version\":0}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.menus[0]").value("sample-items"))
                .andExpect(jsonPath("$.permissions").doesNotExist());

        MvcResult item = mockMvc.perform(json(post("/api/sample-items"), user,
                        "{\"name\":\"Cup\",\"price\":2.00,\"stock\":1}"))
                .andExpect(status().isCreated()).andReturn();
        Integer id = JsonPath.read(item.getResponse().getContentAsString(), "$.id");
        mockMvc.perform(json(put("/api/sample-items/" + id + "/price"), user, "{\"price\":2.50,\"version\":0}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.price").value(2.50));
        mockMvc.perform(json(put("/api/sample-items/" + id), user, "{\"name\":\"Mug\",\"stock\":5,\"version\":1}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Mug"))
                .andExpect(jsonPath("$.price").value(2.50));
    }

    @Test
    @DisplayName("An authority's menu entries are checked: an entry must exist and be a page, not a group; 400 with the rule's "
            + "code")
    void invalidGrants_badRequest() throws Exception {

        mockMvc.perform(json(post("/api/access/authorities"), admin,
                        "{\"code\":\"GHOST\",\"name\":\"Ghost\",\"menus\":[\"nowhere\"]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("access.unknown-menu"));
        mockMvc.perform(json(post("/api/access/authorities"), admin,
                        "{\"code\":\"MENU\",\"name\":\"Menu\",\"menus\":[\"samples\"]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("access.menu-not-grantable"));
        mockMvc.perform(json(put("/api/access/authorities/ADMIN"), admin,
                        "{\"name\":\"x\",\"enabled\":true,\"menus\":[],\"version\":0}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("access.admin-authority-locked"));
    }

    @Test
    @DisplayName("An expired user authority grants nothing; a future one not yet")
    void userAuthorityPeriod_counts() throws Exception {
        createAuthority("TEMP", "[\"sample-items\"]");
        restrict(admin, "GET", "/api/sample-items", "ADMIN", "TEMP");
        String username = unique("temp");
        String token = operatorNamed(username, "TEMP");
        mockMvc.perform(bearer(get("/api/sample-items"), token)).andExpect(status().isOk());

        LocalDate today = LocalDate.now();
        setAuthorities(username, "[{\"authority\":\"TEMP\",\"validFrom\":\"" + today.minusDays(10)
                + "\",\"validTo\":\"" + today.minusDays(1) + "\"}]");
        mockMvc.perform(bearer(get("/api/sample-items"), token)).andExpect(status().isForbidden());

        setAuthorities(username, "[{\"authority\":\"TEMP\",\"validFrom\":\"" + today.plusDays(1) + "\"}]");
        mockMvc.perform(bearer(get("/api/me"), token)).andExpect(jsonPath("$.menus").isEmpty());
    }

    @Test
    @DisplayName("Menu: granted pages editable, other pages read-only, management pages only when granted")
    void menu_grantedEditableOthersReadOnly() throws Exception {
        createAuthority("VIEW", "[\"sample-items\"]");
        String token = operator("VIEW");
        String nobody = operator(null);

        mockMvc.perform(bearer(get("/api/me/menu"), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].key").value("samples"))
                .andExpect(jsonPath("$[0].readOnly").value(false))
                .andExpect(jsonPath("$[0].children[0].key").value("sample-items"))
                .andExpect(jsonPath("$[0].children[0].readOnly").value(false))
                .andExpect(jsonPath("$[0].children[0].actions").doesNotExist());
        mockMvc.perform(bearer(get("/api/me/menu"), nobody))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].key").value("samples"))
                .andExpect(jsonPath("$[0].readOnly").value(true))
                .andExpect(jsonPath("$[0].children[0].key").value("sample-items"))
                .andExpect(jsonPath("$[0].children[0].readOnly").value(true));
        mockMvc.perform(bearer(get("/api/me/menu"), admin))
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[1].key").value("platform"))
                .andExpect(jsonPath("$[2].key").value("access"))
                .andExpect(jsonPath("$[2].management").value(true))
                .andExpect(jsonPath("$[2].children[*].key").value(
                        contains("access.users", "access.authorities", "access.endpoints")))
                .andExpect(jsonPath("$[2].children[0].readOnly").value(false));
    }

    @Test
    @DisplayName("Protection: nobody changes their own authorities, the last administrator stays one")
    void protectionRules() throws Exception {
        setAuthorities(ADMIN, "[]", admin, 400, "access.self-change");

        // a second administrator whose authority ends: not open-ended, so bo-admin is still the last one
        String username = unique("deputy");
        String deputy = operatorNamed(username, null);
        setAuthorities(username, "[{\"authority\":\"ADMIN\",\"validTo\":\"" + LocalDate.now().plusDays(30) + "\"}]");
        mockMvc.perform(json(put("/api/access/users/" + ADMIN), deputy,
                        "{\"displayName\":\"Backoffice Admin\",\"email\":\"bo-admin@payment.local\","
                                + "\"enabled\":false,\"version\":"
                                + version(ADMIN) + "}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("access.last-admin"));
        mockMvc.perform(json(put("/api/access/users/" + ADMIN + "/authorities"), deputy, "[]"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("access.last-admin"));
    }

    @Test
    @DisplayName("Cache eviction and the price change are restricted endpoints: ADMIN only until given to an authority")
    void formerPermissions_areRestrictedEndpoints() throws Exception {
        createAuthority("PLAIN", "[\"sample-items\"]");
        String token = operator("PLAIN");
        mockMvc.perform(bearer(post("/api/access/cache/evictions"), token)).andExpect(status().isForbidden());
        mockMvc.perform(bearer(post("/api/access/cache/evictions"), admin)).andExpect(status().isAccepted());
        mockMvc.perform(json(put("/api/sample-items/1/price"), token, "{\"price\":2.50,\"version\":0}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("auth.forbidden"));
    }

    @Test
    @DisplayName("Password reset: a new temporary password, the user must change it before working again")
    void passwordReset_requiresChange() throws Exception {
        createAuthority("RESET", "[\"sample-items\"]");
        restrict(admin, "GET", "/api/sample-items", "ADMIN", "RESET");
        String username = unique("reset");
        String token = operatorNamed(username, "RESET");

        MvcResult reset = mockMvc.perform(bearer(post("/api/access/users/" + username + "/password-reset"), admin))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store"))
                .andReturn();
        String temporary = JsonPath.read(reset.getResponse().getContentAsString(), "$.temporaryPassword");

        mockMvc.perform(bearer(get("/api/sample-items"), token)).andExpect(status().isForbidden());
        String again = login(username, temporary);
        mockMvc.perform(bearer(get("/api/me"), again)).andExpect(jsonPath("$.passwordChangeRequired").value(true));
    }

    @Test
    @DisplayName("Changes of authorities and of who holds them are in the change history")
    void changes_areInHistory() throws Exception {
        createAuthority("HIST", "[\"sample-items\"]");
        operator("HIST");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM audit.data_changes "
                + "WHERE table_name = 'backoffice.user_authorities'", Long.class)).isPositive();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM audit.data_changes "
                + "WHERE table_name = 'backoffice.authorities'", Long.class)).isPositive();
    }

    // --- helpers -------------------------------------------------------------------------------------------

    private void createAuthority(String code, String menus) throws Exception {
        mockMvc.perform(json(post("/api/access/authorities"), admin, "{\"code\":\"" + code + "\",\"name\":\"" + code
                        + "\",\"menus\":" + menus + "}"))
                .andExpect(status().isCreated());
    }

    /** A new user in the authority (null = none), password changed; returns their token. */
    private String operator(String authority) throws Exception {
        return operatorNamed(unique("op"), authority);
    }

    private String operatorNamed(String username, String authority) throws Exception {
        MvcResult created = mockMvc.perform(json(post("/api/access/users"), admin,
                        "{\"username\":\"" + username + "\",\"displayName\":\"Operator " + username
                                + "\",\"email\":\"" + username + "@backoffice.local\"}"))
                .andExpect(status().isCreated()).andReturn();
        String temporary = JsonPath.read(created.getResponse().getContentAsString(), "$.temporaryPassword");
        if (authority != null) {
            setAuthorities(username, "[{\"authority\":\"" + authority + "\"}]");
        }
        String token = login(username, temporary);
        mockMvc.perform(json(put("/api/me/password"), token,
                        "{\"currentPassword\":\"" + temporary + "\",\"newPassword\":\"" + NEW_PASSWORD + "\"}"))
                .andExpect(status().isNoContent());
        return token;
    }

    private void setAuthorities(String username, String body) throws Exception {
        mockMvc.perform(json(put("/api/access/users/" + username + "/authorities"), admin, body))
                .andExpect(status().isOk());
    }

    private void setAuthorities(String username, String body, String token, int expectedStatus, String code)
            throws Exception {
        mockMvc.perform(json(put("/api/access/users/" + username + "/authorities"), token, body))
                .andExpect(status().is(expectedStatus))
                .andExpect(jsonPath("$.code").value(code));
    }

    private int version(String username) {
        return jdbc.queryForObject("SELECT version FROM backoffice.users WHERE username = ?", Integer.class,
                username);
    }
}
