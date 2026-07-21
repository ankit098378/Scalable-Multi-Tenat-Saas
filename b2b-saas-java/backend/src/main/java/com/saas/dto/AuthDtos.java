package com.saas.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

import java.util.List;
import java.util.UUID;

public final class AuthDtos {

    public record LoginRequest(
        @NotBlank @Email String email,
        @NotBlank String password) {
    }

    public record RegisterRequest(
        @NotBlank @Email String email,
        @NotBlank String password,
        @NotBlank String fullName,
        String tenantName,
        String slug,
        String invitationToken) {
    }

    public record TenantSummary(UUID id, String name, String slug, String role) {
    }

    public record LoginResponse(
        String token,
        UUID userId,
        String email,
        UUID defaultTenantId,
        List<TenantSummary> tenants) {
    }

    private AuthDtos() {
    }
}
