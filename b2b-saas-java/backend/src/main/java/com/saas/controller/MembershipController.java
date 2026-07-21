package com.saas.controller;

import com.saas.common.ApiResponse;
import com.saas.common.WebUtil;
import com.saas.dto.MembershipDtos;
import com.saas.service.AuditService;
import com.saas.service.MembershipService;
import com.saas.tenancy.TenantContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/memberships")
@RequiredArgsConstructor
public class MembershipController {

    private final MembershipService membershipService;
    private final AuditService auditService;

    @GetMapping
    @PreAuthorize("@perm.can('tenant:read')")
    public ApiResponse<List<MembershipDtos.MembershipResponse>> list() {
        return ApiResponse.ok(membershipService.list(TenantContext.getTenantId()));
    }

    @PostMapping
    @PreAuthorize("@perm.can('member:invite')")
    public ApiResponse<MembershipDtos.MembershipResponse> invite(
        @Valid @RequestBody MembershipDtos.InviteMemberRequest request, HttpServletRequest http) {
        var response = membershipService.invite(TenantContext.getTenantId(), request);
        var ctx = TenantContext.get();
        auditService.record(ctx.tenantId(), ctx.userId(), "member.invite", "user",
            response.userId(), WebUtil.clientIp(http), "role=" + response.role());
        return ApiResponse.ok(response);
    }

    @PatchMapping("/{id}")
    @PreAuthorize("@perm.can('member:invite')")
    public ApiResponse<Void> updateRole(@PathVariable UUID id,
                                        @Valid @RequestBody MembershipDtos.UpdateRoleRequest request) {
        membershipService.updateRole(TenantContext.getTenantId(), id, request);
        return ApiResponse.ok(null);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("@perm.can('member:remove')")
    public ApiResponse<Void> remove(@PathVariable UUID id, HttpServletRequest http) {
        membershipService.remove(TenantContext.getTenantId(), id);
        var ctx = TenantContext.get();
        auditService.record(ctx.tenantId(), ctx.userId(), "member.remove", "membership",
            id, WebUtil.clientIp(http), null);
        return ApiResponse.ok(null);
    }
}
