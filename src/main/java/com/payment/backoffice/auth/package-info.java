/**
 * Login: user name and password at Keycloak (realm backoffice), refresh and logout, and the login audit
 * ({@code security.auth_sessions}, {@code security.auth_login_failures}). Only an enabled backoffice user gets
 * tokens, and a user has one session at a time (access module). Hexagon: {@code domain}, {@code application},
 * {@code adapter.in} (web, scheduling), {@code adapter.out} (Keycloak, JPA, access).
 */
@ApplicationModule(displayName = "Auth", allowedDependencies = {"access :: api", "access :: security"})
package com.payment.backoffice.auth;

import org.springframework.modulith.ApplicationModule;
