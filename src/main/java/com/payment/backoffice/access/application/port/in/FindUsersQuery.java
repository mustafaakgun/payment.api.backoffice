package com.payment.backoffice.access.application.port.in;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface FindUsersQuery {

    /** {@code search} matches user name or display name (null = all). */
    Page<UserView> find(String search, Pageable pageable);

    /** @throws com.payment.common.core.exception.ResourceNotFoundException when there is no such user */
    UserView findByUsername(String username);
}
