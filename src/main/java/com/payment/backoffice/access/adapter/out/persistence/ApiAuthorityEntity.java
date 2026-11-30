package com.payment.backoffice.access.adapter.out.persistence;

import com.payment.common.persistence.AuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * One authority an endpoint accepts ({@code auth:<CODE>}); any one of an endpoint's rows allows the call. An endpoint
 * without rows is open to every enabled user.
 */
@Entity
@Table(schema = "security", name = "api_authorities")
class ApiAuthorityEntity extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "app_name")
    private String appName;

    @Column(name = "http_method")
    private String httpMethod;

    @Column(name = "path_pattern")
    private String pathPattern;

    @Column(name = "authority")
    private String authority;

    ApiAuthorityEntity() {
    }

    ApiAuthorityEntity(String appName, String httpMethod, String pathPattern, String authority) {
        this.appName = appName;
        this.httpMethod = httpMethod;
        this.pathPattern = pathPattern;
        this.authority = authority;
    }

    String getHttpMethod() { return httpMethod; }
    String getPathPattern() { return pathPattern; }
    String getAuthority() { return authority; }
}
