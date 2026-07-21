package com.saas.security;

import java.util.UUID;

/**
 * The authenticated principal placed in the Spring Security context.
 * <ul>
 *   <li>{@code authType = "JWT"} → a human user; {@code userId}/{@code email} set.</li>
 *   <li>{@code authType = "API_KEY"} → machine access; {@code apiKeyTenantId} set.</li>
 * </ul>
 */
public record AuthPrincipal(UUID userId, String email, String authType, UUID apiKeyTenantId) {
}
