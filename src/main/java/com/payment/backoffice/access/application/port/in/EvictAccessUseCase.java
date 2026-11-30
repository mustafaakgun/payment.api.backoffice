package com.payment.backoffice.access.application.port.in;

/** Reloads every user's access at the next request (normally done on every change; this is the manual switch). */
public interface EvictAccessUseCase {

    void evictAll();
}
