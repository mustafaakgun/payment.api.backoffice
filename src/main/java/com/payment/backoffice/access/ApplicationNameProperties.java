package com.payment.backoffice.access;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * {@code spring.application.name}: the {@code app_name} of this application's rows in {@code security.api_authorities}.
 */
@ConfigurationProperties("spring.application")
public record ApplicationNameProperties(String name) {
}
