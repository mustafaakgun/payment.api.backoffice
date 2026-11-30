package com.payment.backoffice.access.adapter.out.keycloak;

import com.payment.common.web.correlation.CorrelationIdInterceptor;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.time.Duration;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(KeycloakDirectoryProperties.class)
class KeycloakDirectoryConfig {

    @Bean
    KeycloakUserDirectory keycloakUserDirectory(RestClient.Builder builder, KeycloakDirectoryProperties properties) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(3));
        requestFactory.setReadTimeout(Duration.ofSeconds(10));
        RestClient restClient = builder.clone()
                .requestFactory(requestFactory)
                .requestInterceptor(new CorrelationIdInterceptor())
                .build();
        return new KeycloakUserDirectory(restClient, properties);
    }
}
