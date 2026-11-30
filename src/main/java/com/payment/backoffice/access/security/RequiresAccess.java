package com.payment.backoffice.access.security;

import org.springframework.security.access.prepost.PreAuthorize;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * The caller needs this screen at this level ({@code MANAGE} includes {@code READ}). The screen key must exist in
 * {@code backoffice.screens} (checked by a test).
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
@PreAuthorize("hasAuthority('screen:{screen}:{level}')")
public @interface RequiresAccess {

    String screen();

    Level level();
}
