package com.payment.backoffice.access.domain;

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

/**
 * The menu entries (written by migrations only). Checks which entries an authority may be given and builds a user's
 * menu: a page of one of the user's authorities is editable, other pages are read-only (management pages only with
 * an authority), a group shows when one of its children shows.
 */
public final class MenuCatalog {

    private final Map<String, Menu> menus = new LinkedHashMap<>();

    public MenuCatalog(Collection<Menu> menus) {
        menus.stream().sorted(Comparator.comparingInt(Menu::sortOrder).thenComparing(Menu::key))
                .forEach(menu -> this.menus.put(menu.key(), menu));
    }

    public List<Menu> menus() {
        return List.copyOf(menus.values());
    }

    public Optional<Menu> menu(String key) {
        return Optional.ofNullable(menus.get(key));
    }

    /** What an authority may be given: existing menus, not menu groups. */
    public void checkGrants(Set<String> menuKeys) {
        for (String key : menuKeys) {
            Menu menu = menus.get(key);
            Guard.check(menu != null, "access.unknown-menu", "unknown menu: " + key);
            Guard.check(menu.grantable(), "access.menu-not-grantable",
                    key + " is a group of the menu, not a menu");
        }
    }

    /**
     * The menu of a user with these menus: a granted menu is editable, any other menu read-only, except a
     * management menu ({@link Menu#management()}), which shows only when granted. Groups without a visible child
     * are left out; a group is read-only when all its children are.
     */
    public List<MenuNode> menuFor(Set<String> menuKeys) {
        return children(null, menuKeys);
    }

    private List<MenuNode> children(String parentKey, Set<String> granted) {
        List<MenuNode> nodes = new ArrayList<>();
        for (Menu menu : menus.values()) {
            if (!Objects.equals(parentKey, menu.parentKey())) {
                continue;
            }
            if (menu.kind() == MenuKind.GROUP) {
                List<MenuNode> inner = children(menu.key(), granted);
                if (!inner.isEmpty()) {
                    nodes.add(new MenuNode(menu, inner.stream().allMatch(MenuNode::readOnly), inner));
                }
            } else if (granted.contains(menu.key())) {
                nodes.add(new MenuNode(menu, false, List.of()));
            } else if (!menu.management()) {
                nodes.add(new MenuNode(menu, true, List.of()));
            }
        }
        return nodes;
    }
}
