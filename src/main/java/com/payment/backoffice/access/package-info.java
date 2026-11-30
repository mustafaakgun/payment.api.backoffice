/**
 * Access: who may do what in the backoffice. Users (the password is at Keycloak), authorities with their menu entries,
 * the authorities that may call an endpoint ({@code security.api_authorities}), the menu, one session per user, and
 * what every module's controllers use ({@code access :: security}). Hexagon: {@code domain}, {@code application}
 * (ports, services), {@code adapter.in} (web API, the token-to-authorities converter, the startup check),
 * {@code adapter.out} (JPA, Keycloak).
 */
@ApplicationModule(displayName = "Access", allowedDependencies = {})
package com.payment.backoffice.access;

import org.springframework.modulith.ApplicationModule;
