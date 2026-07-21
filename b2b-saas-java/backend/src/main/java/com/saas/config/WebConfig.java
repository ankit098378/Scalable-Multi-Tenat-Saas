package com.saas.config;

import com.saas.ratelimit.RateLimitInterceptor;
import com.saas.tenancy.TenantInterceptor;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
@RequiredArgsConstructor
public class WebConfig implements WebMvcConfigurer {

    /** Endpoints that are user-scoped or public and therefore must skip tenant resolution. */
    private static final String[] NO_TENANT = {
        "/api/v1/auth/**",
        "/api/v1/health",
        "/api/v1/account/**",
        "/api/v1/billing/webhook",
        "/api/v1/invitations/accept"
    };

    private final TenantInterceptor tenantInterceptor;
    private final RateLimitInterceptor rateLimitInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // Order matters: resolve tenant (sets plan tier) before rate-limiting.
        registry.addInterceptor(tenantInterceptor)
            .addPathPatterns("/api/v1/**")
            .excludePathPatterns(NO_TENANT);
        registry.addInterceptor(rateLimitInterceptor)
            .addPathPatterns("/api/v1/**")
            .excludePathPatterns(NO_TENANT);
    }
}
