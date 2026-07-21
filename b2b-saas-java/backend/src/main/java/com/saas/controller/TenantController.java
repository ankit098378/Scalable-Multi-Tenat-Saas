package com.saas.controller;

import com.saas.common.ApiResponse;
import com.saas.common.WebUtil;
import com.saas.dto.TenantDtos;
import com.saas.service.TenantService;
import com.saas.tenancy.TenantContext;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/tenants")
@RequiredArgsConstructor
public class TenantController {

    private final TenantService tenantService;

    @PostMapping
    public ApiResponse<TenantDtos.TenantResponse> create(@Valid @RequestBody TenantDtos.CreateTenantRequest request) {
        return ApiResponse.ok(TenantDtos.TenantResponse.from(
            tenantService.create(request, WebUtil.principal().userId())));
    }

    @GetMapping("/current")
    public ApiResponse<TenantDtos.TenantResponse> current() {
        return ApiResponse.ok(TenantDtos.TenantResponse.from(
            tenantService.get(TenantContext.getTenantId())));
    }
}
