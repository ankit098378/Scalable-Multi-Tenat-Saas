package com.saas.dto;

import com.saas.domain.Project;
import jakarta.validation.constraints.NotBlank;

import java.time.Instant;
import java.util.UUID;

public final class ProjectDtos {

    public record ProjectRequest(
        @NotBlank String name,
        String description) {
    }

    public record ProjectResponse(
        UUID id,
        String name,
        String description,
        String status,
        UUID ownerId,
        Instant createdAt,
        Instant updatedAt) {

        public static ProjectResponse from(Project project) {
            return new ProjectResponse(
                project.getId(),
                project.getName(),
                project.getDescription(),
                project.getStatus(),
                project.getOwnerId(),
                project.getCreatedAt(),
                project.getUpdatedAt());
        }
    }

    private ProjectDtos() {
    }
}
