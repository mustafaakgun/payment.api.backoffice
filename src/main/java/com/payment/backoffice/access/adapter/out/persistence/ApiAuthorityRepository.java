package com.payment.backoffice.access.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

interface ApiAuthorityRepository extends JpaRepository<ApiAuthorityEntity, Long> {

    List<ApiAuthorityEntity> findByAppName(String appName);

    List<ApiAuthorityEntity> findByAppNameAndHttpMethodAndPathPattern(String appName, String httpMethod,
                                                                      String pathPattern);
}
