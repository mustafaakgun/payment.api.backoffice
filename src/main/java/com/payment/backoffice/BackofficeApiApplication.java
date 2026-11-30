package com.payment.backoffice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.modulith.Modulithic;

/**
 * The backoffice REST application (channel {@code BACKOFFICE}). Modules: {@code auth} (login at Keycloak),
 * {@code access} (users, authorities, the menu) and one module per business page set ({@code configclients}).
 * <p>
 * Entities are this application's and {@code com.payment.common}'s ({@code audit.api_calls}).
 */
@SpringBootApplication
@EntityScan(basePackages = {"com.payment.backoffice", "com.payment.common"})
@Modulithic(systemName = "Backoffice")
public class BackofficeApiApplication {

    public static void main(String[] args) {
        SpringApplication.run(BackofficeApiApplication.class, args);
    }
}
