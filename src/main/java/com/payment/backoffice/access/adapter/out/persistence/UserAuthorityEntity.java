package com.payment.backoffice.access.adapter.out.persistence;

import com.payment.common.persistence.AuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDate;

@Entity
@Table(schema = "backoffice", name = "user_authorities")
class UserAuthorityEntity extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "authority_id")
    private Long authorityId;

    @Column(name = "user_id")
    private Long userId;

    @Column(name = "valid_from")
    private LocalDate validFrom;

    @Column(name = "valid_to")
    private LocalDate validTo;

    Long getId() { return id; }
    Long getAuthorityId() { return authorityId; }
    Long getUserId() { return userId; }
    LocalDate getValidFrom() { return validFrom; }
    LocalDate getValidTo() { return validTo; }

    void setAuthorityId(Long authorityId) { this.authorityId = authorityId; }
    void setUserId(Long userId) { this.userId = userId; }
    void setValidFrom(LocalDate validFrom) { this.validFrom = validFrom; }
    void setValidTo(LocalDate validTo) { this.validTo = validTo; }
}
