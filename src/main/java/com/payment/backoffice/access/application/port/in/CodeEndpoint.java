package com.payment.backoffice.access.application.port.in;

/** One endpoint as the code maps it; {@code handler} = {@code Controller#method}. */
public record CodeEndpoint(String httpMethod, String pathPattern, String handler) {
}
