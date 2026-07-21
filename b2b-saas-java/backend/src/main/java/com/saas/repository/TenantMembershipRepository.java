package com.saas.repository;

import com.saas.domain.TenantMembership;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TenantMembershipRepository extends JpaRepository<TenantMembership, UUID> {

    Optional<TenantMembership> findByUserIdAndTenantIdAndStatus(UUID userId, UUID tenantId, String status);

    Optional<TenantMembership> findFirstByUserIdAndStatus(UUID userId, String status);

    List<TenantMembership> findByUserIdAndStatus(UUID userId, String status);

    List<TenantMembership> findByTenantId(UUID tenantId);
}
