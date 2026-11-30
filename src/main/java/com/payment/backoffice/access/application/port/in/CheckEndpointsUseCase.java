package com.payment.backoffice.access.application.port.in;

import java.util.List;

/** At startup: the stored endpoint authorities against the code, logged (nothing is written). */
public interface CheckEndpointsUseCase {

    void check(List<CodeEndpoint> inCode);
}
