package com.saas.dto;

import com.saas.domain.ApiKey;
import jakarta.validation.constraints.NotBlank;

import java.time.Instant;
import java.util.UUID;

public final class ApiKeyDtos {

    public record CreateApiKeyRequest(
        @NotBlank String name) {
    }

    public record ApiKeyResponse(
        UUID id,
        String name,
        String keyPrefix,
        String scopes,
        Instant lastUsedAt,
        Instant createdAt,
        Instant revokedAt) {

        public static ApiKeyResponse from(ApiKey key) {
            return new ApiKeyResponse(
                key.getId(),
                key.getName(),
                key.getKeyPrefix(),
                key.getScopes(),
                key.getLastUsedAt(),
                key.getCreatedAt(),
                key.getRevokedAt());
        }
    }

    /** Returned ONCE at creation — the plaintext key is never retrievable again. */
    public record ApiKeySecretResponse(
        UUID id,
        String name,
        String key,
        String keyPrefix,
        Instant createdAt) {
    }

    private ApiKeyDtos() {
    }
}
