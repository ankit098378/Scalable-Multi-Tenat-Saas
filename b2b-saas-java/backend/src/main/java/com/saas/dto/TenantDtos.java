package com.saas.dto;

import com.saas.domain.Tenant;
import jakarta.validation.constraints.NotBlank;

import java.time.Instant;
import java.util.UUID;

public final class TenantDtos {

    public record CreateTenantRequest(
        @NotBlank String name,
        @NotBlank String slug) {
    }

    public record TenantResponse(
        UUID id,
        String name,
        String slug,
        String status,
        String planTier,
        Instant createdAt) {

        public static TenantResponse from(Tenant tenant) {
            return new TenantResponse(
                tenant.getId(),
                tenant.getName(),
                tenant.getSlug(),
                tenant.getStatus(),
                tenant.getPlanTier().name(),
                tenant.getCreatedAt());
        }
    }

    private TenantDtos() {
    }
}
