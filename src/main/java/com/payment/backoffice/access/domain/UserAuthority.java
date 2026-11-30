package com.payment.backoffice.access.domain;

import com.payment.common.core.util.Guard;

import java.time.LocalDate;

/** An authority a user holds, from {@code validFrom} to {@code validTo} (inclusive; null = no end). */
public record UserAuthority(String authorityCode, LocalDate validFrom, LocalDate validTo) {

    public UserAuthority {
        Guard.notBlank(authorityCode, "authority");
        Guard.notNull(validFrom, "validFrom");
        Guard.check(validTo == null || !validTo.isBefore(validFrom), "access.user-authority.period",
                "validTo must not be before validFrom");
    }

    public boolean isValidOn(LocalDate day) {
        return !day.isBefore(validFrom) && (validTo == null || !day.isAfter(validTo));
    }

    /** Valid on this day and without an end: what keeps the last administrator an administrator. */
    public boolean isOpenEndedOn(LocalDate day) {
        return validTo == null && !day.isBefore(validFrom);
    }
}
