package com.saas.controller;

import com.saas.common.ApiResponse;
import com.saas.dto.BillingDtos;
import com.saas.service.BillingService;
import com.saas.tenancy.TenantContext;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/billing")
@RequiredArgsConstructor
public class BillingController {

    private final BillingService billingService;

    @GetMapping("/subscription")
    @PreAuthorize("@perm.can('tenant:read')")
    public ApiResponse<BillingDtos.SubscriptionResponse> current() {
        return ApiResponse.ok(billingService.getCurrent(TenantContext.getTenantId()));
    }

    @PostMapping("/checkout")
    @PreAuthorize("@perm.can('billing:manage')")
    public ApiResponse<BillingDtos.CheckoutResponse> checkout(@Valid @RequestBody BillingDtos.CheckoutRequest request) {
        return ApiResponse.ok(billingService.checkout(TenantContext.getTenantId(), request.plan()));
    }

    /** Stripe calls this — must be public and read the raw body. */
    @PostMapping(value = "/webhook", consumes = MediaType.ALL_VALUE)
    public ResponseEntity<Void> webhook(
        @RequestBody String payload,
        @RequestHeader(value = "Stripe-Signature", required = false) String signature) {
        billingService.handleWebhook(payload, signature);
        return ResponseEntity.ok().build();
    }
}
