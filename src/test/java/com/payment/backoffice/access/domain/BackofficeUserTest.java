package com.payment.backoffice.access.domain;

import com.payment.common.core.exception.ApplicationException;
import com.payment.common.core.exception.ConflictException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BackofficeUserTest {

    @Test
    @DisplayName("A local user must change the first password; a directory (LDAP) user need not")
    void register() {
        assertThat(BackofficeUser.register("ayse.y", "Ayşe Y", "a@x.local", UserSource.LOCAL)
                .passwordChangeRequired()).isTrue();
        BackofficeUser ldap = BackofficeUser.register("mehmet", "Mehmet", "m@x.local", UserSource.LDAP);
        assertThat(ldap.passwordChangeRequired()).isFalse();
        assertThatThrownBy(ldap::requirePasswordChange).isInstanceOf(ApplicationException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"Ayse", "a", "-ayse", "ay se", "ayşe"})
    @DisplayName("User names: 3-100 lower case letters, digits, '.', '_', '-'")
    void invalidUsername(String username) {
        assertThatThrownBy(() -> BackofficeUser.register(username, "X", "x@x.local", UserSource.LOCAL))
                .isInstanceOf(ApplicationException.class);
    }

    @Test
    @DisplayName("One session: a login replaces the current session; a disabled user cannot start one")
    void sessions() {
        BackofficeUser user = BackofficeUser.restore(1L, "ayse", "kc", "Ayşe", null, UserSource.LOCAL, true, false,
                "old", null, 0);
        user.startSession("new", Instant.now());
        assertThat(user.isCurrentSession("new")).isTrue();
        assertThat(user.isCurrentSession("old")).isFalse();
        assertThat(user.isCurrentSession(null)).isFalse();

        user.change("Ayşe", "a@x.local", false, 0);
        assertThatThrownBy(() -> user.startSession("next", Instant.now())).isInstanceOf(ApplicationException.class);
        assertThatThrownBy(() -> user.change("Ayşe", "a@x.local", true, 5)).isInstanceOf(ConflictException.class);
    }

    @Test
    @DisplayName("ADMIN cannot be created or changed through the API; codes are upper case")
    void adminAuthorityLocked() {
        Authority admin = Authority.restore(1L, "ADMIN", "Administrators", null, true, Set.of(), 0);
        assertThatThrownBy(() -> admin.change("x", null, true, Set.of(), 0, MenuCatalogTest.CATALOG))
                .extracting(e -> ((ApplicationException) e).getCode()).isEqualTo("access.admin-authority-locked");
        assertThatThrownBy(() -> Authority.create("ops", "Ops", null, Set.of(),
                MenuCatalogTest.CATALOG)).isInstanceOf(ApplicationException.class);
    }

    @Test
    @DisplayName("UserAuthority periods: end not before start; valid and open-ended on a day")
    void userAuthority() {
        LocalDate day = LocalDate.of(2026, 11, 25);
        assertThatThrownBy(() -> new UserAuthority("X", day, day.minusDays(1))).isInstanceOf(ApplicationException.class);
        assertThat(new UserAuthority("X", day, day).isValidOn(day)).isTrue();
        assertThat(new UserAuthority("X", day, day).isOpenEndedOn(day)).isFalse();
        assertThat(new UserAuthority("X", day.minusDays(1), null).isOpenEndedOn(day)).isTrue();
        assertThat(new UserAuthority("X", day.plusDays(1), null).isValidOn(day)).isFalse();
    }

    @Test
    @DisplayName("Temporary passwords: 16 characters with upper, lower, digit and symbol, never the same twice")
    void temporaryPassword() {
        String password = TemporaryPassword.generate();
        assertThat(password).hasSize(16).matches(".*[A-Z].*").matches(".*[a-z].*").matches(".*[0-9].*")
                .matches(".*[!@#$%*+\\-?].*");
        assertThat(TemporaryPassword.generate()).isNotEqualTo(password);
    }
}
