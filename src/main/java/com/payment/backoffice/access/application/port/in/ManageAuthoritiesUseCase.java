package com.payment.backoffice.access.application.port.in;

import java.util.List;

/** Authorities and their grants; a change applies to every holder at their next request. */
public interface ManageAuthoritiesUseCase {

    AuthorityView create(String code, AuthorityCommand command);

    AuthorityView update(String code, AuthorityCommand command);

    List<AuthorityView> findAll();

    /** @throws com.payment.common.core.exception.ResourceNotFoundException when there is no such authority */
    AuthorityView findByCode(String code);
}
