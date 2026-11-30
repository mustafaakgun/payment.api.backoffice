package com.payment.backoffice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.modulith.Modulithic;

/**
 * The backoffice REST application (channel {@code BACKOFFICE}). Modules: {@code auth} (login at Keycloak),
 * {@code access} (users, authorities, the menu) and one module per business page set
 * ({@code products}), which call the domain libraries' {@code application.port.in}.
 * <p>
 * Scanning covers this application and the product domain library; entities also in {@code com.payment.common}
 * ({@code audit.api_calls}).
 */
@SpringBootApplication(scanBasePackages = {"com.payment.backoffice", "com.payment.products"})
@EntityScan(basePackages = {"com.payment.backoffice", "com.payment.products", "com.payment.common"})
@EnableJpaRepositories(basePackages = {"com.payment.backoffice", "com.payment.products"})
@Modulithic(systemName = "Backoffice")
public class BackofficeApiApplication {

    public static void main(String[] args) {
        SpringApplication.run(BackofficeApiApplication.class, args);
    }
}
