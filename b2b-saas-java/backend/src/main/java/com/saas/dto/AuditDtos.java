package com.saas.dto;

import com.saas.domain.AuditLog;

import java.time.Instant;
import java.util.UUID;

public final class AuditDtos {

    public record AuditLogResponse(
        UUID id,
        String action,
        UUID actorId,
        String targetType,
        UUID targetId,
        String ipAddress,
        Instant createdAt) {

        public static AuditLogResponse from(AuditLog log) {
            return new AuditLogResponse(
                log.getId(),
                log.getAction(),
                log.getActorId(),
                log.getTargetType(),
                log.getTargetId(),
                log.getIpAddress(),
                log.getCreatedAt());
        }
    }

    private AuditDtos() {
    }
}
