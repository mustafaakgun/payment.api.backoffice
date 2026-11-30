package com.payment.backoffice.access.application.port.in;

import java.util.List;

/**
 * An entry of a user's menu: a page, or a group of entries. {@code readOnly}: shown without an authority for it; the
 * UI opens it read-only (buttons follow {@code GET /api/me} {@code endpoints}).
 */
public record MenuItemView(String key, String titleKey, String route, String icon, boolean management,
                           boolean readOnly, List<MenuItemView> children) {
}
