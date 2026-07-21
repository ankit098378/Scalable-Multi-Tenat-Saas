package com.saas.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

import java.time.Instant;
import java.util.UUID;

public final class InvitationDtos {

    public record InviteRequest(
        @NotBlank @Email String email,
        String role) {
    }

    /** inviteUrl is populated only when mail is simulated (dev) so the UI can display it. */
    public record InvitationResponse(
        UUID id,
        UUID tenantId,
        String email,
        String role,
        String status,
        Instant expiresAt,
        Instant createdAt,
        String inviteUrl) {
    }

    public record AcceptRequest(
        @NotBlank String token) {
    }

    public record AcceptResponse(
        UUID tenantId,
        String tenantName,
        String role) {
    }

    private InvitationDtos() {
    }
}
