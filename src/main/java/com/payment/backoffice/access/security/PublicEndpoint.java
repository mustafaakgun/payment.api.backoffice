package com.payment.backoffice.access.security;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * No token needed (login, refresh, logout). A marker only: the rule is the path permitted in {@code SecurityConfig};
 * the marked endpoints are left out of the endpoints page, so they cannot be given authorities.
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface PublicEndpoint {
}
