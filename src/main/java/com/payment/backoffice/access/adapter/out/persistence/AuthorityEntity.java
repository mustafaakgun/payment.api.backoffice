package com.payment.backoffice.access.adapter.out.persistence;

import com.payment.common.persistence.AuditableEntity;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(schema = "backoffice", name = "authorities")
class AuthorityEntity extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "code")
    private String code;

    @Column(name = "name")
    private String name;

    @Column(name = "description")
    private String description;

    @Column(name = "enabled")
    private Boolean enabled;

    @OneToMany(mappedBy = "authority", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<AuthorityMenuEntity> menus = new ArrayList<>();

    @Version
    @Column(name = "version")
    private Integer version;

    Long getId() { return id; }
    String getCode() { return code; }
    String getName() { return name; }
    String getDescription() { return description; }
    Boolean getEnabled() { return enabled; }
    List<AuthorityMenuEntity> getMenus() { return menus; }

    Integer getVersion() { return version; }

    void setCode(String code) { this.code = code; }
    void setName(String name) { this.name = name; }
    void setDescription(String description) { this.description = description; }
    void setEnabled(Boolean enabled) { this.enabled = enabled; }
    void setVersion(Integer version) { this.version = version; }
}
