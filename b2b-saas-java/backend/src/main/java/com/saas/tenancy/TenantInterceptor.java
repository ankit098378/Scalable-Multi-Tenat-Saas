package com.saas.tenancy;

import com.saas.domain.Subscription;
import com.saas.domain.Tenant;
import com.saas.domain.TenantMembership;
import com.saas.domain.enums.PlanTier;
import com.saas.domain.enums.Role;
import com.saas.exception.TenantAccessDeniedException;
import com.saas.repository.SubscriptionRepository;
import com.saas.repository.TenantMembershipRepository;
import com.saas.repository.TenantRepository;
import com.saas.security.AuthPrincipal;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.UUID;

/**
 * Resolves which tenant the request targets and verifies the caller may access it.
 * <ol>
 *   <li>API key → tenant baked into the key (admin role).</li>
 *   <li>JWT → {@code x-tenant-id} header, else the user's default membership.</li>
 * </ol>
 * Loads the subscription tier (for rate limiting) and sets {@link TenantContext}.
 */
@Component
@RequiredArgsConstructor
public class TenantInterceptor implements HandlerInterceptor {

    private final TenantMembershipRepository membershipRepository;
    private final TenantRepository tenantRepository;
    private final SubscriptionRepository subscriptionRepository;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof AuthPrincipal principal)) {
            return true; // anonymous on a public endpoint; security layer handles allow/deny
        }

        UUID tenantId;
        Role role;
        if ("API_KEY".equals(principal.authType()) && principal.apiKeyTenantId() != null) {
            tenantId = principal.apiKeyTenantId();
            role = Role.ADMIN;
        } else {
            tenantId = resolveTenantId(request, principal);
            TenantMembership membership = membershipRepository
                .findByUserIdAndTenantIdAndStatus(principal.userId(), tenantId, "active")
                .orElseThrow(() -> new TenantAccessDeniedException(
                    "User is not an active member of tenant " + tenantId));
            role = membership.getRole();
        }

        PlanTier planTier = subscriptionRepository.findByTenantId(tenantId)
            .map(Subscription::getPlanTier)
            .orElseGet(() -> tenantRepository.findById(tenantId)
                .map(Tenant::getPlanTier).orElse(PlanTier.FREE));

        TenantContext.set(new TenantContext.Ctx(tenantId, principal.userId(), principal.email(), role, planTier));
        response.setHeader("X-Tenant-Id", tenantId.toString());
        return true;
    }

    private UUID resolveTenantId(HttpServletRequest request, AuthPrincipal principal) {
        String header = request.getHeader("x-tenant-id");
        if (header != null && !header.isBlank()) {
            return UUID.fromString(header.trim());
        }
        return membershipRepository.findFirstByUserIdAndStatus(principal.userId(), "active")
            .map(TenantMembership::getTenantId)
            .orElseThrow(() -> new TenantAccessDeniedException("User has no active tenant membership"));
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        TenantContext.clear();
    }
}
