package com.payment.backoffice.access.domain;

import com.payment.backoffice.access.security.Level;

import java.util.Set;

/** A menu entry. A {@code SCREEN} can be granted at the {@code levels} it offers; a {@code GROUP} frames the menu. */
public record Screen(String key, String parentKey, ScreenKind kind, String titleKey, String route, String icon,
                     int sortOrder, Set<Level> levels, boolean management) {

    public Screen {
        levels = Set.copyOf(levels);
    }

    public boolean grantableAt(Level level) {
        return kind == ScreenKind.SCREEN && levels.contains(level);
    }
}
