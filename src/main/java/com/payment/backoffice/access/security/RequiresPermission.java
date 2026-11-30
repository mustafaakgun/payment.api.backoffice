package com.payment.backoffice.access.security;

import org.springframework.security.access.prepost.PreAuthorize;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * The caller needs this permission: an action on a screen (a button) or an API operation of no screen. The code
 * must exist in {@code backoffice.permissions} (checked by a test).
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
@PreAuthorize("hasAuthority('perm:{value}')")
public @interface RequiresPermission {

    String value();
}
