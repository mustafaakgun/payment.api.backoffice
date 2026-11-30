package com.payment.backoffice.access.application.port.out;

import com.payment.backoffice.access.domain.Authority;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Persistence of authorities with their grants. */
public interface AuthorityStore {

    List<Authority> findAll();

    Optional<Authority> findByCode(String code);

    Authority save(Authority authority);

    /** Number of holders (any period) per authority code. */
    Map<String, Long> holderCounts();
}
