package com.payment.backoffice.access.application.port.in;

import java.util.Collection;
import java.util.List;

/** What an endpoint requires, as every request needs it (cached; a change evicts the cache at once). */
public interface EndpointAuthorizationQuery {

    /**
     * Whether a user who may work, with these authorities, may call the endpoint. An endpoint without authorities is
     * open, unless it is one of the access module's own.
     */
    boolean allows(String httpMethod, String pathPattern, Collection<String> authorities);

    /** The restricted endpoints these authorities allow ({@code POST /api/config-clients/{name}/password}), for the UI. */
    List<String> allowedRestricted(Collection<String> authorities);
}
