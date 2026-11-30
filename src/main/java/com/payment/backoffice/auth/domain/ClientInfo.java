package com.payment.backoffice.auth.domain;

/**
 * Where an auth request came from, for the audit tables. {@code ip} is the TCP peer; behind a proxy set
 * {@code server.forward-headers-strategy} so it is the real client address.
 */
public record ClientInfo(String ip, String userAgent) {

    public static final ClientInfo UNKNOWN = new ClientInfo(null, null);

    private static final int MAX_IP = 45;
    private static final int MAX_USER_AGENT = 512;

    public ClientInfo {
        ip = truncate(ip, MAX_IP);
        userAgent = truncate(userAgent, MAX_USER_AGENT);
    }

    private static String truncate(String value, int max) {
        return value == null || value.length() <= max ? value : value.substring(0, max);
    }
}
