package com.payment.backoffice.access.adapter.out.persistence;

import com.payment.common.persistence.AuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Written by migrations only. */
@Entity
@Table(schema = "backoffice", name = "permissions")
class PermissionEntity extends AuditableEntity {

    @Id
    @Column(name = "code")
    private String code;

    @Column(name = "kind")
    private String kind;

    @Column(name = "screen_key")
    private String screenKey;

    @Column(name = "description")
    private String description;

    String getCode() { return code; }
    String getKind() { return kind; }
    String getScreenKey() { return screenKey; }
    String getDescription() { return description; }
}
