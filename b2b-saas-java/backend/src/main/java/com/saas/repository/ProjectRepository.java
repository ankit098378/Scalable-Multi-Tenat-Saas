package com.saas.repository;

import com.saas.domain.Project;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ProjectRepository extends JpaRepository<Project, UUID> {
    Page<Project> findByTenantId(UUID tenantId, Pageable pageable);

    Optional<Project> findByIdAndTenantId(UUID id, UUID tenantId);
}
