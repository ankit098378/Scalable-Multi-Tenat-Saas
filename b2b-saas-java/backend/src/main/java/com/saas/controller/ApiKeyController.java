package com.saas.controller;

import com.saas.common.ApiResponse;
import com.saas.common.WebUtil;
import com.saas.dto.ApiKeyDtos;
import com.saas.service.AuditService;
import com.saas.service.ApiKeyService;
import com.saas.tenancy.TenantContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/api-keys")
@RequiredArgsConstructor
public class ApiKeyController {

    private final ApiKeyService apiKeyService;
    private final AuditService auditService;

    @GetMapping
    @PreAuthorize("@perm.can('api_key:create')")
    public ApiResponse<List<ApiKeyDtos.ApiKeyResponse>> list() {
        return ApiResponse.ok(apiKeyService.listForTenant(TenantContext.getTenantId()));
    }

    @PostMapping
    @PreAuthorize("@perm.can('api_key:create')")
    public ApiResponse<ApiKeyDtos.ApiKeySecretResponse> create(
        @Valid @RequestBody ApiKeyDtos.CreateApiKeyRequest request, HttpServletRequest http) {
        var ctx = TenantContext.get();
        var response = apiKeyService.create(ctx.tenantId(), request.name(), ctx.userId());
        auditService.record(ctx.tenantId(), ctx.userId(), "api_key.create", "api_key",
            response.id(), WebUtil.clientIp(http), response.name());
        return ApiResponse.ok(response);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("@perm.can('api_key:revoke')")
    public ApiResponse<Void> revoke(@PathVariable UUID id, HttpServletRequest http) {
        var ctx = TenantContext.get();
        apiKeyService.revoke(id, ctx.tenantId());
        auditService.record(ctx.tenantId(), ctx.userId(), "api_key.revoke", "api_key",
            id, WebUtil.clientIp(http), null);
        return ApiResponse.ok(null);
    }
}
