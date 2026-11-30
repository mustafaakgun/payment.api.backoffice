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
@Table(schema = "backoffice", name = "authority_menu")
class AuthorityMenuEntity extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @ManyToOne
    @JoinColumn(name = "authority_id")
    private AuthorityEntity authority;

    @Column(name = "menu_key")
    private String menuKey;

    AuthorityMenuEntity() {
    }

    AuthorityMenuEntity(AuthorityEntity authority, String menuKey) {
        this.authority = authority;
        this.menuKey = menuKey;
    }

    String getMenuKey() { return menuKey; }
}
