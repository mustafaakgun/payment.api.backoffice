package com.payment.backoffice.access.application.port.in;

import java.time.LocalDate;

/** One authority of a user; {@code validFrom} null = today, {@code validTo} null = no end. */
public record UserAuthorityCommand(String authority, LocalDate validFrom, LocalDate validTo) {
}
