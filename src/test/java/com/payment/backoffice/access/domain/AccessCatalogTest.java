package com.payment.backoffice.access.domain;

import com.payment.backoffice.access.security.Level;
import com.payment.common.core.exception.ApplicationException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AccessCatalogTest {

    static final AccessCatalog CATALOG = new AccessCatalog(List.of(
            new Screen("sales", null, ScreenKind.GROUP, "menu.sales", null, "store", 10, Set.of(), false),
            new Screen("orders", "sales", ScreenKind.SCREEN, "menu.orders", "/orders", null, 11,
                    Set.of(Level.READ, Level.MANAGE), false),
            new Screen("reports", "sales", ScreenKind.SCREEN, "menu.reports", "/reports", null, 12,
                    Set.of(Level.READ), false),
            new Screen("admin", null, ScreenKind.GROUP, "menu.admin", null, null, 90, Set.of(), true),
            new Screen("users", "admin", ScreenKind.SCREEN, "menu.users", "/users", null, 91,
                    Set.of(Level.READ, Level.MANAGE), true)),
            List.of(new Permission("orders.cancel", PermissionKind.ACTION, "orders", "Cancel"),
                    new Permission("orders.refund", PermissionKind.ACTION, "orders", "Refund"),
                    new Permission("reports.eod.run", PermissionKind.API, null, "End of day")));

    @Test
    @DisplayName("Grants: known screens at an offered level; an action only with its screen; API operations alone")
    void checkGrants() {
        CATALOG.checkGrants(Map.of("orders", Level.MANAGE), Set.of("orders.cancel", "reports.eod.run"));
        CATALOG.checkGrants(Map.of(), Set.of("reports.eod.run"));

        assertThatThrownBy(() -> CATALOG.checkGrants(Map.of(), Set.of("orders.cancel")))
                .extracting(e -> ((ApplicationException) e).getCode()).isEqualTo("access.action-without-screen");
        assertThatThrownBy(() -> CATALOG.checkGrants(Map.of("reports", Level.MANAGE), Set.of()))
                .extracting(e -> ((ApplicationException) e).getCode()).isEqualTo("access.level-not-allowed");
        assertThatThrownBy(() -> CATALOG.checkGrants(Map.of("sales", Level.READ), Set.of()))
                .extracting(e -> ((ApplicationException) e).getCode()).isEqualTo("access.level-not-allowed");
        assertThatThrownBy(() -> CATALOG.checkGrants(Map.of("nowhere", Level.READ), Set.of()))
                .extracting(e -> ((ApplicationException) e).getCode()).isEqualTo("access.unknown-screen");
        assertThatThrownBy(() -> CATALOG.checkGrants(Map.of(), Set.of("nothing")))
                .extracting(e -> ((ApplicationException) e).getCode()).isEqualTo("access.unknown-permission");
    }

    @Test
    @DisplayName("Menu: granted screens under their groups, in order, with the granted actions; empty groups left out")
    void menuFor() {
        List<MenuNode> menu = CATALOG.menuFor(Map.of("reports", Level.READ, "orders", Level.MANAGE),
                Set.of("orders.refund", "reports.eod.run"));

        assertThat(menu).hasSize(1);
        assertThat(menu.getFirst().screen().key()).isEqualTo("sales");
        assertThat(menu.getFirst().children()).extracting(n -> n.screen().key()).containsExactly("orders", "reports");
        assertThat(menu.getFirst().children().getFirst().level()).isEqualTo(Level.MANAGE);
        assertThat(menu.getFirst().children().getFirst().actions()).containsExactly("orders.refund");
        assertThat(CATALOG.menuFor(Map.of(), Set.of())).isEmpty();
    }

    @Test
    @DisplayName("MANAGE includes READ, READ does not include MANAGE")
    void levels() {
        assertThat(Level.MANAGE.includes(Level.READ)).isTrue();
        assertThat(Level.MANAGE.includes(Level.MANAGE)).isTrue();
        assertThat(Level.READ.includes(Level.MANAGE)).isFalse();
    }
}
