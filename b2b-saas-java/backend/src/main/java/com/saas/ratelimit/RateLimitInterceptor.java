package com.saas.ratelimit;

import com.saas.tenancy.TenantContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/** Applies tiered per-tenant rate limits on every tenant-scoped request. */
@Component
@RequiredArgsConstructor
public class RateLimitInterceptor implements HandlerInterceptor {

    private final RateLimiter rateLimiter;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        TenantContext.Ctx ctx = TenantContext.get();
        if (ctx == null) {
            return true; // non-tenant-scoped endpoint
        }
        if (!rateLimiter.allow(ctx.tenantId().toString(), ctx.planTier())) {
            response.setStatus(429);
            response.setContentType("application/json");
            response.getWriter().write(
                "{\"error\":\"rate_limit_exceeded\",\"message\":\"Too many requests for this tenant.\"}");
            return false;
        }
        return true;
    }
}
