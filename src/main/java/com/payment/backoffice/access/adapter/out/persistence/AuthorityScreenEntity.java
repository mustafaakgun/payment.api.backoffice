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
@Table(schema = "backoffice", name = "group_screens")
class GroupScreenEntity extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @ManyToOne
    @JoinColumn(name = "group_id")
    private AccessGroupEntity group;

    @Column(name = "screen_key")
    private String screenKey;

    @Column(name = "level")
    private String level;

    GroupScreenEntity() {
    }

    GroupScreenEntity(AccessGroupEntity group, String screenKey, String level) {
        this.group = group;
        this.screenKey = screenKey;
        this.level = level;
    }

    String getScreenKey() { return screenKey; }
    String getLevel() { return level; }

    void setLevel(String level) { this.level = level; }
}
