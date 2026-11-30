package com.payment.backoffice.access.adapter.in.startup;

import com.payment.backoffice.access.adapter.in.web.HandlerEndpoints;
import com.payment.backoffice.access.application.port.in.CheckEndpointsUseCase;
import com.payment.backoffice.access.application.port.in.CodeEndpoint;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * At startup: the endpoints of the code against {@code security.api_authorities}, logged as warnings (stored
 * authorities of endpoints no longer in the code, open endpoints). Nothing is written.
 */
@Component
class EndpointCheckAtStartup {

    private final HandlerEndpoints handlerEndpoints;
    private final CheckEndpointsUseCase check;

    EndpointCheckAtStartup(HandlerEndpoints handlerEndpoints, CheckEndpointsUseCase check) {
        this.handlerEndpoints = handlerEndpoints;
        this.check = check;
    }

    /** A controller method that maps more than one method or path fails the start here. */
    @EventListener(ApplicationReadyEvent.class)
    void checkEndpoints() {
        check.check(handlerEndpoints.all().stream()
                .map(e -> new CodeEndpoint(e.httpMethod(), e.pathPattern(), e.handler()))
                .toList());
    }
}
