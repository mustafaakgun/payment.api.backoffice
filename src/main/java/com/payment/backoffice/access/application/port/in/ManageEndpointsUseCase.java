package com.payment.backoffice.access.application.port.in;

import java.util.List;
import java.util.Set;

/**
 * The endpoints of this application (from the code) and the authorities that may call them
 * ({@code security.api_authorities}, rows only for restricted endpoints). A change applies at every user's next request
 * on this instance (other instances: after at most {@code app.access.cache-ttl}).
 */
public interface ManageEndpointsUseCase {

    /**
     * The endpoints of the code with their authorities, and the stored authorities of endpoints no longer in the code.
     * {@code restricted}: null = both. Sorted by path, then method.
     */
    List<EndpointView> find(List<CodeEndpoint> inCode, Boolean restricted);

    /**
     * Replaces what the endpoint requires: {@code auth:<CODE>} of existing authorities, any one of them allows the call;
     * empty = open to every user who may work (its rows are removed). An endpoint no longer in the code can only be
     * cleared.
     *
     * @throws com.payment.common.core.exception.ForbiddenOperationException {@code access.endpoints.protected}
     * @throws com.payment.common.core.exception.ResourceNotFoundException   not in the code (and not stored)
     */
    EndpointView replaceAuthorities(List<CodeEndpoint> inCode, String httpMethod, String pathPattern,
                                    Set<String> authorities);
}
