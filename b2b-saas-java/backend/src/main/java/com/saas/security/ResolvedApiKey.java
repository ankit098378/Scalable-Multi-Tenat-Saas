package com.saas.security;

import java.util.UUID;

/** Result of resolving a raw API key to its tenant. */
public record ResolvedApiKey(UUID tenantId, UUID keyId, String name) {
}
