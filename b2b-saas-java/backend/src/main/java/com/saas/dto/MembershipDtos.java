package com.saas.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

import java.util.UUID;

public final class MembershipDtos {

    public record InviteMemberRequest(
        @NotBlank @Email String email,
        String role) {
    }

    public record UpdateRoleRequest(
        @NotBlank String role) {
    }

    public record MembershipResponse(
        UUID id,
        UUID userId,
        String email,
        String fullName,
        String role,
        String status) {
    }

    private MembershipDtos() {
    }
}
