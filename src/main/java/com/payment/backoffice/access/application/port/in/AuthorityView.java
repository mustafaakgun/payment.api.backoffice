package com.payment.backoffice.access.application.port.in;

import java.util.Set;

/** An authority with its menus and the number of its holders (any period). */
public record AuthorityView(String code, String name, String description, boolean enabled, Set<String> menus,
                            long holderCount, Integer version) {
}
