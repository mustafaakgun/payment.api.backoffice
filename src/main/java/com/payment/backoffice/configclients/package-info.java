/**
 * Config clients: the applications that may read their settings from the config-server ({@code config.clients}).
 * Registering one, a new password for it, enabling/disabling - always from here (menu
 * {@code platform.config-clients}); the config-server opens {@code /api/config/clients} to this application's service
 * account only (role {@code CONFIG_CLIENT_ADMIN}, realm payment), so the operator is in the backoffice's audit.
 * Hexagon: {@code application} (ports, service), {@code adapter.in.web}, {@code adapter.out.configserver} (REST).
 */
@ApplicationModule(displayName = "Config clients", allowedDependencies = {"access :: security"})
package com.payment.backoffice.configclients;

import org.springframework.modulith.ApplicationModule;
