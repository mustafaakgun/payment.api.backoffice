package com.payment.backoffice.access.application.port.in;

import java.util.Set;

/**
 * Everything of an authority but its code. {@code version} = the version the caller read (ignored on create);
 * {@code enabled} is ignored on create (a new authority is enabled).
 */
public record AuthorityCommand(String name, String description, boolean enabled, Set<String> menus,
                               Integer version) {
}
