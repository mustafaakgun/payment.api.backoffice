package com.payment.backoffice.access.domain;

import java.util.List;

/**
 * One entry of a user's menu: a page, or a group of entries. {@code readOnly}: none of the user's authorities has
 * the entry (for a group: none of its children); which endpoints the user may call decides the rest.
 */
public record MenuNode(Menu menu, boolean readOnly, List<MenuNode> children) {
}
