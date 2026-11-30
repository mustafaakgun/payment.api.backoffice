package com.payment.backoffice.access.application.port.in;

import com.payment.backoffice.access.security.Level;

import java.util.List;
import java.util.Set;

/** Everything a group can be granted: the screen tree with each screen's actions, and the API operations. */
public record ScreenCatalogView(List<ScreenNode> screens, List<PermissionItem> apiOperations) {

    public record ScreenNode(String key, String kind, String titleKey, String route, String icon, boolean management,
                             Set<Level> levels, List<PermissionItem> actions, List<ScreenNode> children) {
    }

    public record PermissionItem(String code, String description) {
    }
}
