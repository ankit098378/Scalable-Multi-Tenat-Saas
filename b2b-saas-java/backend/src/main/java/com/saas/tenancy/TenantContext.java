package com.saas.tenancy;

import com.saas.domain.enums.PlanTier;
import com.saas.domain.enums.Role;

import java.util.UUID;

/**
 * Per-request tenant context held in a ThreadLocal. Populated by
 * {@link TenantInterceptor}, cleared on request completion.
 */
public final class TenantContext {

    private TenantContext() {
    }

    private static final ThreadLocal<Ctx> HOLDER = new ThreadLocal<>();

    public record Ctx(UUID tenantId, UUID userId, String email, Role role, PlanTier planTier) {
    }

    public static void set(Ctx ctx) {
        HOLDER.set(ctx);
    }

    public static Ctx get() {
        return HOLDER.get();
    }

    public static UUID getTenantId() {
        Ctx ctx = get();
        return ctx == null ? null : ctx.tenantId();
    }

    public static void clear() {
        HOLDER.remove();
    }
}
