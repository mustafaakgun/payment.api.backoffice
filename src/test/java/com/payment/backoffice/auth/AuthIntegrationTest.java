package com.payment.backoffice.auth;

import com.jayway.jsonpath.JsonPath;
import com.payment.backoffice.BackofficeIntegrationTestBase;
import com.payment.backoffice.access.application.port.out.IdentityDirectory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Login at Keycloak (realm backoffice), only for backoffice users, one session per user. */
class AuthIntegrationTest extends BackofficeIntegrationTestBase {

    @Autowired
    IdentityDirectory directory;

    @Test
    @DisplayName("Login returns tokens that are never cached; the token opens /api/me with the user's grants")
    void login_opensApi() throws Exception {
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"bo-admin\",\"password\":\"" + ADMIN_PASSWORD + "\"}"))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.refreshToken").isNotEmpty());

        mockMvc.perform(bearer(get("/api/me"), loginAdmin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value(ADMIN))
                .andExpect(jsonPath("$.passwordChangeRequired").value(false))
                .andExpect(jsonPath("$.authorities[0].code").value("ADMIN"))
                .andExpect(jsonPath("$.menus").value(hasItem("sample-items")))
                .andExpect(jsonPath("$.endpoints").value(hasItem("GET /api/sample-items")))
                .andExpect(jsonPath("$.endpoints").value(hasItem("PUT /api/sample-items/{id}/price")));
    }

    @Test
    @DisplayName("Wrong password: 401 auth.invalid-credentials, recorded as a failed login")
    void wrongPassword_unauthorized() throws Exception {
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"bo-admin\",\"password\":\"wrong-Password-1!\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("auth.invalid-credentials"));
        assertThat(jdbc.queryForObject("SELECT count(*) FROM security.auth_login_failures "
                + "WHERE username = 'bo-admin' AND application_channel = 'BACKOFFICE'", Long.class)).isPositive();
    }

    @Test
    @DisplayName("One session per user: a second login makes the first token and its refresh token useless")
    void secondLogin_replacesFirstSession() throws Exception {
        MvcResult first = mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"bo-admin\",\"password\":\"" + ADMIN_PASSWORD + "\"}"))
                .andExpect(status().isOk()).andReturn();
        String firstToken = JsonPath.read(first.getResponse().getContentAsString(), "$.accessToken");
        String firstRefresh = JsonPath.read(first.getResponse().getContentAsString(), "$.refreshToken");
        mockMvc.perform(bearer(get("/api/me"), firstToken)).andExpect(status().isOk());

        String secondToken = loginAdmin();

        mockMvc.perform(bearer(get("/api/me"), firstToken))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("auth.session-replaced"));
        mockMvc.perform(post("/api/auth/refresh").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + firstRefresh + "\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("auth.session-replaced"));
        mockMvc.perform(bearer(get("/api/me"), secondToken)).andExpect(status().isOk());
    }

    @Test
    @DisplayName("A Keycloak user who is not a backoffice user gets no tokens: 403 access.not-a-backoffice-user")
    void keycloakUserWithoutBackofficeRow_forbidden() throws Exception {
        String username = unique("kc-only");
        String password = "Kc.Only.Password1";
        directory.createUser(username, "Keycloak Only", username + "@backoffice.local", password);

        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("access.not-a-backoffice-user"));
    }

    @Test
    @DisplayName("Without a token: 401 auth.unauthenticated; the health probes are open")
    void withoutToken_unauthorized() throws Exception {
        mockMvc.perform(get("/api/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("auth.unauthenticated"));
        mockMvc.perform(get("/api/sample-items")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/actuator/health/liveness")).andExpect(status().isOk());
    }
}
