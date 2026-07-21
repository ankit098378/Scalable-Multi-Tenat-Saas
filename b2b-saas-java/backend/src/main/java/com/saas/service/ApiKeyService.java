package com.saas.service;

import com.saas.domain.ApiKey;
import com.saas.dto.ApiKeyDtos;
import com.saas.dto.ApiKeyDtos.ApiKeySecretResponse;
import com.saas.exception.ResourceNotFoundException;
import com.saas.repository.ApiKeyRepository;
import com.saas.security.ResolvedApiKey;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * API key lifecycle. Keys are kept GLOBAL (no RLS) so authentication can resolve a
 * tenant from a hash before any tenant context exists. Tenant scoping is therefore
 * enforced explicitly in these methods, not by RLS.
 */
@Service
@RequiredArgsConstructor
public class ApiKeyService {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final String KEY_PREFIX = "ak_live_";

    private final ApiKeyRepository apiKeyRepository;

    @Transactional
    public ApiKeySecretResponse create(UUID tenantId, String name, UUID createdBy) {
        String rawKey = generateRawKey();
        ApiKey apiKey = new ApiKey();
        apiKey.setTenantId(tenantId);
        apiKey.setName(name);
        apiKey.setKeyPrefix(rawKey.substring(0, 12));
        apiKey.setKeyHash(sha256Hex(rawKey));
        apiKey.setCreatedBy(createdBy);
        apiKeyRepository.save(apiKey);
        return new ApiKeySecretResponse(apiKey.getId(), name, rawKey, apiKey.getKeyPrefix(), apiKey.getCreatedAt());
    }

    /** Called by {@link com.saas.security.AuthenticationFilter} before tenant context exists. */
    @Transactional
    public Optional<ResolvedApiKey> authenticate(String rawKey) {
        if (rawKey == null || rawKey.isBlank()) {
            return Optional.empty();
        }
        return apiKeyRepository.findByKeyHash(sha256Hex(rawKey))
            .filter(k -> k.getRevokedAt() == null)
            .map(k -> {
                k.setLastUsedAt(Instant.now());
                apiKeyRepository.save(k);
                return new ResolvedApiKey(k.getTenantId(), k.getId(), k.getName());
            });
    }

    @Transactional(readOnly = true)
    public List<ApiKeyDtos.ApiKeyResponse> listForTenant(UUID tenantId) {
        return apiKeyRepository.findByTenantId(tenantId).stream()
            .map(ApiKeyDtos.ApiKeyResponse::from)
            .toList();
    }

    @Transactional
    public void revoke(UUID id, UUID tenantId) {
        ApiKey apiKey = apiKeyRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("API key not found"));
        if (!apiKey.getTenantId().equals(tenantId)) {
            throw new ResourceNotFoundException("API key not found"); // do not leak existence across tenants
        }
        apiKey.setRevokedAt(Instant.now());
        apiKeyRepository.save(apiKey);
    }

    private static String generateRawKey() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return KEY_PREFIX + HexFormat.of().formatHex(bytes);
    }

    private static String sha256Hex(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(input.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }
}
