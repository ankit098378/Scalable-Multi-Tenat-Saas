package com.saas.controller;

import com.saas.common.ApiResponse;
import com.saas.dto.AuditDtos;
import com.saas.service.AuditService;
import com.saas.tenancy.TenantContext;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/audit-logs")
@RequiredArgsConstructor
public class AuditController {

    private final AuditService auditService;

    @GetMapping
    @PreAuthorize("@perm.can('audit:read')")
    public ApiResponse<Page<AuditDtos.AuditLogResponse>> list(Pageable pageable) {
        return ApiResponse.ok(auditService.list(TenantContext.getTenantId(), pageable)
            .map(AuditDtos.AuditLogResponse::from));
    }
}
