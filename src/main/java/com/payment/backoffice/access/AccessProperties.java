package com.payment.backoffice.access;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;

/**
 * Access settings ({@code app.access.*}).
 *
 * @param cacheTtl how long a user's access is reused before it is read again. Every change through this application
 *                 evicts it at once on this instance; other instances see it after at most this long.
 */
@ConfigurationProperties("app.access")
public record AccessProperties(@DefaultValue("PT60S") Duration cacheTtl) {
}
