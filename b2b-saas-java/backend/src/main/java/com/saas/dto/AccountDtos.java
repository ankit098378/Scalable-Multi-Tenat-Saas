package com.saas.dto;

import jakarta.validation.constraints.NotBlank;

import java.util.UUID;

public final class AccountDtos {

    public record ProfileResponse(UUID userId, String email, String fullName, boolean mfaEnabled) {
    }

    public record UpdateProfileRequest(String fullName) {
    }

    public record ChangePasswordRequest(
        @NotBlank String currentPassword,
        @NotBlank String newPassword) {
    }

    public record UpdateMfaRequest(boolean enabled) {
    }

    private AccountDtos() {
    }
}
