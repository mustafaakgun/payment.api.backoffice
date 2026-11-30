package com.payment.backoffice.access.adapter.out.persistence;

import com.payment.common.persistence.AuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Written by migrations only. */
@Entity
@Table(schema = "backoffice", name = "screens")
class ScreenEntity extends AuditableEntity {

    @Id
    @Column(name = "screen_key")
    private String screenKey;

    @Column(name = "parent_key")
    private String parentKey;

    @Column(name = "kind")
    private String kind;

    @Column(name = "title_key")
    private String titleKey;

    @Column(name = "route")
    private String route;

    @Column(name = "icon")
    private String icon;

    @Column(name = "sort_order")
    private Integer sortOrder;

    @Column(name = "levels")
    private String levels;

    @Column(name = "management")
    private Boolean management;

    String getScreenKey() { return screenKey; }
    String getParentKey() { return parentKey; }
    String getKind() { return kind; }
    String getTitleKey() { return titleKey; }
    String getRoute() { return route; }
    String getIcon() { return icon; }
    Integer getSortOrder() { return sortOrder; }
    String getLevels() { return levels; }
    Boolean getManagement() { return management; }
}
