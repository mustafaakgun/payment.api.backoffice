package com.payment.backoffice.configclients.adapter.out.configserver;

import com.payment.backoffice.configclients.application.ConfigServerUnavailableException;
import com.payment.backoffice.configclients.application.port.in.IssuedClientPassword;
import com.payment.common.core.exception.ConflictException;
import com.payment.common.core.exception.InvalidRequestException;
import com.payment.common.core.exception.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

/** The config-server's client API as the adapter calls it: token, requests, and how its answers are mapped. */
class RestConfigServerClientsTest {

    private static final String TOKEN_URI = "http://keycloak/realms/payment/protocol/openid-connect/token";
    private static final String CLIENTS = "http://config:8071/api/config/clients";

    private MockRestServiceServer server;
    private RestConfigServerClients clients;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        clients = new RestConfigServerClients(builder.build(),
                new ConfigServerProperties("http://config:8071/", TOKEN_URI, "backoffice-api", "s3cret"));
    }

    @Test
    @DisplayName("One client-credentials token for several calls; register and list send it as Bearer")
    void token_isFetchedOnceAndSent() {
        server.expect(once(), requestTo(TOKEN_URI)).andExpect(method(HttpMethod.POST))
                .andExpect(content().string(
                        "grant_type=client_credentials&client_id=backoffice-api&client_secret=s3cret"))
                .andRespond(withSuccess("{\"access_token\":\"t-1\",\"expires_in\":300}", MediaType.APPLICATION_JSON));
        server.expect(requestTo(CLIENTS)).andExpect(method(HttpMethod.POST))
                .andExpect(header("Authorization", "Bearer t-1"))
                .andExpect(content().json("{\"name\":\"web-api\"}"))
                .andRespond(withStatus(HttpStatus.CREATED).contentType(MediaType.APPLICATION_JSON)
                        .body("{\"name\":\"web-api\",\"password\":\"p-1\"}"));
        server.expect(requestTo(CLIENTS)).andExpect(method(HttpMethod.GET))
                .andExpect(header("Authorization", "Bearer t-1"))
                .andRespond(withSuccess("[{\"name\":\"web-api\",\"enabled\":true,\"version\":0}]",
                        MediaType.APPLICATION_JSON));

        IssuedClientPassword issued = clients.register("web-api");

        assertThat(issued.password()).isEqualTo("p-1");
        assertThat(issued.toString()).doesNotContain("p-1");
        assertThat(clients.findAll()).singleElement().satisfies(c -> assertThat(c.name()).isEqualTo("web-api"));
        server.verify();
    }

    @Test
    @DisplayName("409, 404, 400 of the config-server stay 409, 404, 400 (with its detail)")
    void clientErrors_areMapped() {
        token();
        server.expect(requestTo(CLIENTS)).andRespond(withStatus(HttpStatus.CONFLICT)
                .contentType(MediaType.APPLICATION_PROBLEM_JSON).body("{\"detail\":\"Client name already exists\"}"));
        server.expect(requestTo(CLIENTS + "/ghost/password")).andRespond(withStatus(HttpStatus.NOT_FOUND));
        server.expect(requestTo(CLIENTS)).andRespond(withStatus(HttpStatus.BAD_REQUEST)
                .contentType(MediaType.APPLICATION_PROBLEM_JSON).body("{\"detail\":\"the name is reserved\"}"));

        assertThatThrownBy(() -> clients.register("web-api")).isInstanceOf(ConflictException.class)
                .hasMessageContaining("Client name already exists");
        assertThatThrownBy(() -> clients.resetPassword("ghost")).isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> clients.register("application")).isInstanceOf(InvalidRequestException.class)
                .hasMessageContaining("reserved");
    }

    @Test
    @DisplayName("A refused service account (403) or no token is 503, not the operator's fault")
    void refusal_isUnavailable() {
        token();
        server.expect(requestTo(CLIENTS)).andRespond(withStatus(HttpStatus.FORBIDDEN));
        assertThatThrownBy(() -> clients.findAll()).isInstanceOf(ConfigServerUnavailableException.class);

        server.reset();
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer keycloakDown = MockRestServiceServer.bindTo(builder).build();
        RestConfigServerClients noToken = new RestConfigServerClients(builder.build(),
                new ConfigServerProperties("http://config:8071", TOKEN_URI, "backoffice-api", "wrong"));
        keycloakDown.expect(requestTo(TOKEN_URI)).andRespond(withStatus(HttpStatus.UNAUTHORIZED));
        assertThatThrownBy(noToken::findAll).isInstanceOf(ConfigServerUnavailableException.class);
    }

    private void token() {
        server.expect(once(), requestTo(TOKEN_URI))
                .andRespond(withSuccess("{\"access_token\":\"t-1\",\"expires_in\":300}", MediaType.APPLICATION_JSON));
    }
}
