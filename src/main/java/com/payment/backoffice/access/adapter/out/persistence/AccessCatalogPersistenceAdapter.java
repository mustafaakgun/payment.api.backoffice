package com.payment.backoffice.access.adapter.out.persistence;

import com.payment.backoffice.access.application.port.out.AccessCatalogStore;
import com.payment.backoffice.access.domain.AccessCatalog;
import com.payment.backoffice.access.domain.Permission;
import com.payment.backoffice.access.domain.PermissionKind;
import com.payment.backoffice.access.domain.Screen;
import com.payment.backoffice.access.domain.ScreenKind;
import com.payment.backoffice.access.security.Level;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

@Component
class AccessCatalogPersistenceAdapter implements AccessCatalogStore {

    private final ScreenRepository screens;
    private final PermissionRepository permissions;

    AccessCatalogPersistenceAdapter(ScreenRepository screens, PermissionRepository permissions) {
        this.screens = screens;
        this.permissions = permissions;
    }

    @Override
    public AccessCatalog load() {
        return new AccessCatalog(
                screens.findAll().stream().map(AccessCatalogPersistenceAdapter::screen).toList(),
                permissions.findAll().stream().map(AccessCatalogPersistenceAdapter::permission).toList());
    }

    private static Screen screen(ScreenEntity e) {
        return new Screen(e.getScreenKey(), e.getParentKey(), ScreenKind.valueOf(e.getKind()), e.getTitleKey(),
                e.getRoute(), e.getIcon(), e.getSortOrder(), levels(e.getLevels()),
                Boolean.TRUE.equals(e.getManagement()));
    }

    private static Set<Level> levels(String levels) {
        return levels == null ? Set.of()
                : Arrays.stream(levels.split(",")).map(String::trim).map(Level::valueOf).collect(Collectors.toSet());
    }

    private static Permission permission(PermissionEntity e) {
        return new Permission(e.getCode(), PermissionKind.valueOf(e.getKind()), e.getScreenKey(), e.getDescription());
    }
}
