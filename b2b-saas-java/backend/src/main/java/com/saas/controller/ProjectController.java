package com.saas.controller;

import com.saas.common.ApiResponse;
import com.saas.common.WebUtil;
import com.saas.dto.ProjectDtos;
import com.saas.service.AuditService;
import com.saas.service.ProjectService;
import com.saas.tenancy.TenantContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/projects")
@RequiredArgsConstructor
public class ProjectController {

    private final ProjectService projectService;
    private final AuditService auditService;

    @GetMapping
    @PreAuthorize("@perm.can('resource:read')")
    public ApiResponse<Page<ProjectDtos.ProjectResponse>> list(Pageable pageable) {
        return ApiResponse.ok(projectService.list(pageable).map(ProjectDtos.ProjectResponse::from));
    }

    @GetMapping("/{id}")
    @PreAuthorize("@perm.can('resource:read')")
    public ApiResponse<ProjectDtos.ProjectResponse> get(@PathVariable UUID id) {
        return ApiResponse.ok(ProjectDtos.ProjectResponse.from(projectService.get(id)));
    }

    @PostMapping
    @PreAuthorize("@perm.can('resource:create')")
    public ApiResponse<ProjectDtos.ProjectResponse> create(
        @Valid @RequestBody ProjectDtos.ProjectRequest request, HttpServletRequest http) {
        var project = projectService.create(request);
        var ctx = TenantContext.get();
        auditService.record(ctx.tenantId(), ctx.userId(), "project.create", "project",
            project.getId(), WebUtil.clientIp(http), project.getName());
        return ApiResponse.ok(ProjectDtos.ProjectResponse.from(project));
    }

    @PutMapping("/{id}")
    @PreAuthorize("@perm.can('resource:update')")
    public ApiResponse<ProjectDtos.ProjectResponse> update(@PathVariable UUID id,
                                                           @Valid @RequestBody ProjectDtos.ProjectRequest request) {
        return ApiResponse.ok(ProjectDtos.ProjectResponse.from(projectService.update(id, request)));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("@perm.can('resource:delete')")
    public ApiResponse<Void> delete(@PathVariable UUID id, HttpServletRequest http) {
        projectService.delete(id);
        var ctx = TenantContext.get();
        auditService.record(ctx.tenantId(), ctx.userId(), "project.delete", "project",
            id, WebUtil.clientIp(http), null);
        return ApiResponse.ok(null);
    }
}
