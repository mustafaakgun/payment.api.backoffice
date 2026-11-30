package com.payment.backoffice.access.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

interface PermissionRepository extends JpaRepository<PermissionEntity, String> {
}
