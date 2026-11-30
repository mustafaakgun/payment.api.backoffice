package com.payment.backoffice.access.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

interface UserAuthorityRepository extends JpaRepository<UserAuthorityEntity, Long> {

    List<UserAuthorityEntity> findByUserId(Long userId);

    @Query("select u.username from UserAuthorityEntity m, BackofficeUserEntity u, AuthorityEntity a"
            + " where m.userId = u.id and m.authorityId = a.id and a.code = :code and u.enabled = true"
            + " and m.validTo is null and m.validFrom <= :day")
    List<String> openEndedHolders(@Param("code") String code, @Param("day") LocalDate day);

    @Query("select a.code, count(m) from UserAuthorityEntity m, AuthorityEntity a where m.authorityId = a.id"
            + " group by a.code")
    List<Object[]> countPerAuthority();
}
