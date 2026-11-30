package com.payment.backoffice.access.security;

/** Level of a screen grant. {@code MANAGE} includes {@code READ}. */
public enum Level {

    /** View: list, details, export. */
    READ,
    /** Change: create, update, delete; includes {@code READ}. */
    MANAGE;

    /** True when a grant at this level allows {@code required}. */
    public boolean includes(Level required) {
        return this == MANAGE || required == READ;
    }
}
