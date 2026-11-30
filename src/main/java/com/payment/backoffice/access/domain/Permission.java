package com.payment.backoffice.access.domain;

/** An action on a screen ({@code screenKey} set) or an API operation of no screen ({@code screenKey} null). */
public record Permission(String code, PermissionKind kind, String screenKey, String description) {
}
