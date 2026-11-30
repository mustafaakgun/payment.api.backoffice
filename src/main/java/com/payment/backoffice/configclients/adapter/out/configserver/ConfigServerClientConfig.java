package com.payment.backoffice.configclients.adapter.out.configserver;

import com.payment.common.web.correlation.CorrelationIdInterceptor;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.time.Duration;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(ConfigServerProperties.class)
class ConfigServerClientConfig {

    @Bean
    RestConfigServerClients restConfigServerClients(RestClient.Builder builder, ConfigServerProperties properties) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(3));
        requestFactory.setReadTimeout(Duration.ofSeconds(10));
        return new RestConfigServerClients(builder.clone()
                .requestFactory(requestFactory)
                .requestInterceptor(new CorrelationIdInterceptor())
                .build(), properties);
    }
}
