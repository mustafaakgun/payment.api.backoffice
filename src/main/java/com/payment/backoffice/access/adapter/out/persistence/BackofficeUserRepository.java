package com.payment.backoffice.access.adapter.out.persistence;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

interface BackofficeUserRepository extends JpaRepository<BackofficeUserEntity, Long> {

    Optional<BackofficeUserEntity> findByUsername(String username);

    @Query("select u from BackofficeUserEntity u where lower(u.username) like lower(concat('%', :search, '%'))"
            + " or lower(u.displayName) like lower(concat('%', :search, '%'))")
    Page<BackofficeUserEntity> search(@Param("search") String search, Pageable pageable);
}
