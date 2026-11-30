package com.payment.backoffice.access.adapter.out.persistence;

import com.payment.common.persistence.AuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(schema = "backoffice", name = "group_permissions")
class GroupPermissionEntity extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @ManyToOne
    @JoinColumn(name = "group_id")
    private AccessGroupEntity group;

    @Column(name = "permission_code")
    private String permissionCode;

    GroupPermissionEntity() {
    }

    GroupPermissionEntity(AccessGroupEntity group, String permissionCode) {
        this.group = group;
        this.permissionCode = permissionCode;
    }

    String getPermissionCode() { return permissionCode; }
}
