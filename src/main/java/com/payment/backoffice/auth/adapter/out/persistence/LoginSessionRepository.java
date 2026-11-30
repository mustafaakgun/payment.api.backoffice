package com.payment.backoffice.auth.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.Optional;

interface LoginSessionRepository extends JpaRepository<LoginSessionEntity, Long> {

    Optional<LoginSessionEntity> findByRefreshTokenHash(String refreshTokenHash);

    Optional<LoginSessionEntity> findFirstBySessionIdOrderByInsertedAtDesc(String sessionId);

    @Modifying
    @Query("delete from LoginSessionEntity s where s.refreshExpiresAt < :cutoff")
    int deleteExpiredBefore(Instant cutoff);
}
