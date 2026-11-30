package com.payment.backoffice.auth.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;

interface LoginFailureRepository extends JpaRepository<LoginFailureEntity, Long> {

    @Modifying
    @Query("delete from LoginFailureEntity f where f.occurredAt < :cutoff")
    int deleteOccurredBefore(Instant cutoff);
}
