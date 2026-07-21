package com.saas.dto;

import jakarta.validation.constraints.NotBlank;

import java.time.Instant;

public final class BillingDtos {

    /** Plan to start/switch to: FREE, PRO, or ENTERPRISE. */
    public record CheckoutRequest(
        @NotBlank String plan) {
    }

    public record CheckoutResponse(
        String url,
        String message) {
    }

    public record SubscriptionResponse(
        String planTier,
        String status,
        String stripeCustomerId,
        Instant currentPeriodEnd) {
    }

    private BillingDtos() {
    }
}
