/**
 * For every module's controllers. An endpoint needs no annotation: it is open to every enabled backoffice user until
 * {@code security.api_authorities} names the authorities that may call it (managed in the backoffice, menu
 * {@code access.endpoints}). {@link PublicEndpoint} marks the endpoints {@code SecurityConfig} opens without a token (login, refresh, logout).
 */
@NamedInterface("security")
package com.payment.backoffice.access.security;

import org.springframework.modulith.NamedInterface;
