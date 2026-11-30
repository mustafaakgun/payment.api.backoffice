package com.payment.backoffice.configclients.adapter.out.configserver;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * The config-server's management API ({@code app.config-server.*}), called with a client-credentials token of the
 * backoffice-api's service account in the realm the config-server trusts (payment; role {@code CONFIG_CLIENT_ADMIN}).
 *
 * @param url          the config-server ({@code http://host:8071})
 * @param tokenUri     token endpoint of that realm
 * @param clientId     the confidential client whose service account has {@code CONFIG_CLIENT_ADMIN}
 * @param clientSecret its secret, from the environment (never committed)
 */
@Validated
@ConfigurationProperties("app.config-server")
record ConfigServerProperties(@NotBlank String url, @NotBlank String tokenUri, @NotBlank String clientId,
                              @NotBlank String clientSecret) {

    String clientsUri() {
        return (url.endsWith("/") ? url.substring(0, url.length() - 1) : url) + "/api/config/clients";
    }

    @Override
    public String toString() {
        return "ConfigServerProperties[url=" + url + ", tokenUri=" + tokenUri + ", clientId=" + clientId
                + ", clientSecret=***]";
    }
}
