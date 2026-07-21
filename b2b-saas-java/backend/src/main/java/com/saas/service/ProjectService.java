package com.saas.service;

import com.saas.domain.Project;
import com.saas.dto.ProjectDtos;
import com.saas.dto.ProjectDtos.ProjectRequest;
import com.saas.exception.ResourceNotFoundException;
import com.saas.repository.ProjectRepository;
import com.saas.tenancy.TenantContext;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * CRUD for the sample tenant-scoped resource. Tenant scoping is enforced by both
 * explicit {@code tenantId} filters here and PostgreSQL RLS at the data layer.
 */
@Service
@RequiredArgsConstructor
public class ProjectService {

    private final ProjectRepository projectRepository;

    @Transactional(readOnly = true)
    public Page<Project> list(Pageable pageable) {
        return projectRepository.findByTenantId(TenantContext.getTenantId(), pageable);
    }

    @Transactional(readOnly = true)
    public Project get(UUID id) {
        return projectRepository.findByIdAndTenantId(id, TenantContext.getTenantId())
            .orElseThrow(() -> new ResourceNotFoundException("Project not found"));
    }

    @Transactional
    public Project create(ProjectRequest request) {
        Project project = new Project();
        project.setTenantId(TenantContext.getTenantId());
        project.setName(request.name());
        project.setDescription(request.description());
        project.setOwnerId(TenantContext.get().userId());
        return projectRepository.save(project);
    }

    @Transactional
    public Project update(UUID id, ProjectRequest request) {
        Project project = get(id);
        project.setName(request.name());
        project.setDescription(request.description());
        return projectRepository.save(project);
    }

    @Transactional
    public void delete(UUID id) {
        projectRepository.delete(get(id));
    }
}
