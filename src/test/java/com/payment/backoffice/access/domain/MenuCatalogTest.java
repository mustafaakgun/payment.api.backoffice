package com.payment.backoffice.access.domain;

import com.payment.common.core.exception.ApplicationException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MenuCatalogTest {

    static final MenuCatalog CATALOG = new MenuCatalog(List.of(
            new Menu("sales", null, MenuKind.GROUP, "menu.sales", null, "store", 10, false),
            new Menu("orders", "sales", MenuKind.PAGE, "menu.orders", "/orders", null, 11, false),
            new Menu("reports", "sales", MenuKind.PAGE, "menu.reports", "/reports", null, 12, false),
            new Menu("admin", null, MenuKind.GROUP, "menu.admin", null, null, 90, true),
            new Menu("users", "admin", MenuKind.PAGE, "menu.users", "/users", null, 91, true)));

    @Test
    @DisplayName("An authority's menus: known menus, not menu groups")
    void checkGrants() {
        CATALOG.checkGrants(Set.of("orders", "users"));
        CATALOG.checkGrants(Set.of());

        assertThatThrownBy(() -> CATALOG.checkGrants(Set.of("sales")))
                .extracting(e -> ((ApplicationException) e).getCode()).isEqualTo("access.menu-not-grantable");
        assertThatThrownBy(() -> CATALOG.checkGrants(Set.of("nowhere")))
                .extracting(e -> ((ApplicationException) e).getCode()).isEqualTo("access.unknown-menu");
    }

    @Test
    @DisplayName("Menu: granted menus editable, others read-only, management menus only when granted")
    void menuFor() {
        List<MenuNode> menu = CATALOG.menuFor(Set.of("reports"));

        assertThat(menu).extracting(n -> n.menu().key()).containsExactly("sales");
        assertThat(menu.getFirst().readOnly()).isFalse();
        assertThat(menu.getFirst().children()).extracting(n -> n.menu().key()).containsExactly("orders", "reports");
        assertThat(menu.getFirst().children()).extracting(MenuNode::readOnly).containsExactly(true, false);

        List<MenuNode> none = CATALOG.menuFor(Set.of());
        assertThat(none).extracting(n -> n.menu().key()).containsExactly("sales");
        assertThat(none.getFirst().readOnly()).isTrue();

        assertThat(CATALOG.menuFor(Set.of("users"))).extracting(n -> n.menu().key()).containsExactly("sales", "admin");
    }
}
