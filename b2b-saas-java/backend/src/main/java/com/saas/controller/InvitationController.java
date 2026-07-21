package com.saas.controller;

import com.saas.common.ApiResponse;
import com.saas.common.WebUtil;
import com.saas.dto.InvitationDtos;
import com.saas.exception.ResourceNotFoundException;
import com.saas.service.AuditService;
import com.saas.service.InvitationService;
import com.saas.tenancy.TenantContext;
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
@RequestMapping("/api/v1/invitations")
@RequiredArgsConstructor
public class InvitationController {

    private final InvitationService invitationService;
    private final AuditService auditService;

    @GetMapping
    @PreAuthorize("@perm.can('tenant:read')")
    public ApiResponse<List<InvitationDtos.InvitationResponse>> list() {
        return ApiResponse.ok(invitationService.listPending(TenantContext.getTenantId()));
    }

    @PostMapping
    @PreAuthorize("@perm.can('member:invite')")
    public ApiResponse<InvitationDtos.InvitationResponse> invite(@Valid @RequestBody InvitationDtos.InviteRequest request) {
        var ctx = TenantContext.get();
        var response = invitationService.invite(ctx.tenantId(), request, ctx.userId());
        auditService.record(ctx.tenantId(), ctx.userId(), "member.invite", "user",
            null, null, "email=" + response.email() + " role=" + response.role());
        return ApiResponse.ok(response);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("@perm.can('member:invite')")
    public ApiResponse<Void> revoke(@PathVariable UUID id) {
        invitationService.revoke(id, TenantContext.getTenantId());
        return ApiResponse.ok(null);
    }

    /** Existing logged-in user accepts an invitation emailed to them. */
    @PostMapping("/accept")
    public ApiResponse<InvitationDtos.AcceptResponse> accept(@Valid @RequestBody InvitationDtos.AcceptRequest request) {
        var principal = WebUtil.principal();
        if (principal == null) {
            throw new ResourceNotFoundException("Not authenticated");
        }
        return ApiResponse.ok(invitationService.accept(request.token(), principal.userId(), principal.email()));
    }
}
