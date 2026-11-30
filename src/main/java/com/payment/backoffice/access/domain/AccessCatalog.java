package com.payment.backoffice.access.domain;

import com.payment.backoffice.access.security.Level;
import com.payment.common.core.util.Guard;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;

/**
 * The screens and permissions the code uses (written by migrations only). Checks what a group may be granted and
 * builds menus: a screen shows when it is granted, a group of screens when one of its children shows.
 */
public final class AccessCatalog {

    private final Map<String, Screen> screens = new LinkedHashMap<>();
    private final Map<String, Permission> permissions = new LinkedHashMap<>();

    public AccessCatalog(Collection<Screen> screens, Collection<Permission> permissions) {
        screens.stream().sorted(Comparator.comparingInt(Screen::sortOrder).thenComparing(Screen::key))
                .forEach(screen -> this.screens.put(screen.key(), screen));
        permissions.stream().sorted(Comparator.comparing(Permission::code))
                .forEach(permission -> this.permissions.put(permission.code(), permission));
    }

    public List<Screen> screens() {
        return List.copyOf(screens.values());
    }

    public List<Permission> permissions() {
        return List.copyOf(permissions.values());
    }

    public Optional<Screen> screen(String key) {
        return Optional.ofNullable(screens.get(key));
    }

    public Optional<Permission> permission(String code) {
        return Optional.ofNullable(permissions.get(code));
    }

    /** The actions of one screen, in code order. */
    public List<Permission> actionsOf(String screenKey) {
        return permissions.values().stream().filter(p -> screenKey.equals(p.screenKey())).toList();
    }

    /** The API operations (permissions of no screen), in code order. */
    public List<Permission> apiOperations() {
        return permissions.values().stream().filter(p -> p.kind() == PermissionKind.API).toList();
    }

    /**
     * What a group may be granted: existing screens at a level they offer, existing permissions, and an action only
     * together with its screen.
     */
    public void checkGrants(Map<String, Level> screenLevels, Set<String> permissionCodes) {
        screenLevels.forEach((key, level) -> {
            Screen screen = screens.get(key);
            Guard.check(screen != null, "access.unknown-screen", "unknown screen: " + key);
            Guard.check(level != null && screen.grantableAt(level), "access.level-not-allowed",
                    "screen " + key + " cannot be granted at " + level);
        });
        for (String code : permissionCodes) {
            Permission permission = permissions.get(code);
            Guard.check(permission != null, "access.unknown-permission", "unknown permission: " + code);
            Guard.check(permission.kind() != PermissionKind.ACTION || screenLevels.containsKey(permission.screenKey()),
                    "access.action-without-screen",
                    "action " + code + " needs its screen " + permission.screenKey() + " in the same group");
        }
    }

    /** The menu of a user with these screen levels and permissions; groups without a visible child are left out. */
    public List<MenuNode> menuFor(Map<String, Level> screenLevels, Set<String> grantedPermissions) {
        return children(null, screen -> screenLevels.containsKey(screen.key()), screenLevels, grantedPermissions);
    }

    private List<MenuNode> children(String parentKey, Predicate<Screen> granted, Map<String, Level> screenLevels,
                                    Set<String> grantedPermissions) {
        List<MenuNode> nodes = new ArrayList<>();
        for (Screen screen : screens.values()) {
            if (!Objects.equals(parentKey, screen.parentKey())) {
                continue;
            }
            if (screen.kind() == ScreenKind.GROUP) {
                List<MenuNode> inner = children(screen.key(), granted, screenLevels, grantedPermissions);
                if (!inner.isEmpty()) {
                    nodes.add(new MenuNode(screen, null, List.of(), inner));
                }
            } else if (granted.test(screen)) {
                List<String> actions = actionsOf(screen.key()).stream().map(Permission::code)
                        .filter(grantedPermissions::contains).toList();
                nodes.add(new MenuNode(screen, screenLevels.get(screen.key()), actions, List.of()));
            }
        }
        return nodes;
    }
}
