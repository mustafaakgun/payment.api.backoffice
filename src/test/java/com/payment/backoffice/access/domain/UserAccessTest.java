package com.payment.backoffice.access.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class UserAccessTest {

    static final LocalDate TODAY = LocalDate.of(2026, 11, 25);
    static final Authority VIEWERS = Authority.restore(1L, "VIEWERS", "Viewers", null, true,
            Set.of("orders", "reports"), 0);
    static final Authority EDITORS = Authority.restore(2L, "EDITORS", "Editors", null, true,
            Set.of("orders"), 0);
    static final Authority OFF = Authority.restore(3L, "OFF", "Off", null, false,
            Set.of("users"), 0);
    static final Map<String, Authority> AUTHORITIES = Map.of("VIEWERS", VIEWERS, "EDITORS", EDITORS, "OFF", OFF);

    @Test
    @DisplayName("Union of the authorities valid today: menu entries, one token authority per held authority; disabled ignored")
    void union() {
        UserAccess access = UserAccess.of(user(true, false), List.of(
                new UserAuthority("VIEWERS", TODAY.minusDays(5), null),
                new UserAuthority("EDITORS", TODAY, TODAY),
                new UserAuthority("OFF", TODAY.minusDays(1), null)), AUTHORITIES, TODAY);

        assertThat(access.menus()).containsExactlyInAnyOrder("orders", "reports");
        assertThat(access.authorities()).extracting(UserAccess.AuthorityGrant::code).containsExactly("EDITORS", "VIEWERS");
        assertThat(access.endpointAuthorities()).containsExactly("auth:EDITORS", "auth:VIEWERS");
    }

    @Test
    @DisplayName("Expired and future authorities grant nothing")
    void period() {
        UserAccess access = UserAccess.of(user(true, false), List.of(
                new UserAuthority("EDITORS", TODAY.minusDays(10), TODAY.minusDays(1)),
                new UserAuthority("VIEWERS", TODAY.plusDays(1), null)), AUTHORITIES, TODAY);

        assertThat(access.menus()).isEmpty();
        assertThat(access.authorities()).isEmpty();
        assertThat(access.endpointAuthorities()).isEmpty();
    }

    @Test
    @DisplayName("A disabled user, or one who must change the password, may do nothing")
    void disabledOrPasswordChange() {
        List<UserAuthority> authorities = List.of(new UserAuthority("EDITORS", TODAY, null));
        UserAccess disabled = UserAccess.of(user(false, false), authorities, AUTHORITIES, TODAY);
        assertThat(disabled.menus()).isEmpty();
        assertThat(disabled.endpointAuthorities()).isEmpty();
        UserAccess mustChange = UserAccess.of(user(true, true), authorities, AUTHORITIES, TODAY);
        assertThat(mustChange.menus()).isEmpty();
        assertThat(mustChange.endpointAuthorities()).isEmpty();
        assertThat(mustChange.authorities()).hasSize(1);
    }

    private static BackofficeUser user(boolean enabled, boolean passwordChangeRequired) {
        return BackofficeUser.restore(1L, "ayse", "kc-1", "Ayşe", null, UserSource.LOCAL, enabled,
                passwordChangeRequired, "sid-1", null, 0);
    }
}
