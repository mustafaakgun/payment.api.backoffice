package com.payment.backoffice.access.application.port.in;

import java.util.Set;

/**
 * An endpoint and what it requires. {@code authorities} empty: open to every user who may work (closed when
 * {@code protectedEndpoint}, the access module's own endpoints, which only migrations change). {@code inCode} false:
 * stored authorities of an endpoint that is no longer in the code ({@code handler} null); clearing them removes the rows.
 */
public record EndpointView(String httpMethod, String pathPattern, String handler, boolean inCode,
                           boolean protectedEndpoint, Set<String> authorities) {
}
