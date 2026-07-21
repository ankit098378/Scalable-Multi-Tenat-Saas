package com.saas.service;

import com.saas.domain.Subscription;
import com.saas.domain.Tenant;
import com.saas.domain.TenantMembership;
import com.saas.domain.enums.PlanTier;
import com.saas.domain.enums.Role;
import com.saas.dto.TenantDtos;
import com.saas.exception.ResourceNotFoundException;
import com.saas.repository.SubscriptionRepository;
import com.saas.repository.TenantMembershipRepository;
import com.saas.repository.TenantRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TenantService {

    private final TenantRepository tenantRepository;
    private final TenantMembershipRepository membershipRepository;
    private final SubscriptionRepository subscriptionRepository;

    @Transactional
    public Tenant create(TenantDtos.CreateTenantRequest request, UUID ownerId) {
        if (tenantRepository.existsBySlug(request.slug())) {
            throw new IllegalStateException("Tenant slug is already taken");
        }
        Tenant tenant = new Tenant();
        tenant.setName(request.name());
        tenant.setSlug(request.slug());
        tenant.setPlanTier(PlanTier.FREE);
        tenantRepository.save(tenant);

        TenantMembership membership = new TenantMembership();
        membership.setTenantId(tenant.getId());
        membership.setUserId(ownerId);
        membership.setRole(Role.OWNER);
        membershipRepository.save(membership);

        Subscription subscription = new Subscription();
        subscription.setTenantId(tenant.getId());
        subscription.setPlanTier(PlanTier.FREE);
        subscription.setStatus("active");
        subscriptionRepository.save(subscription);

        return tenant;
    }

    @Transactional(readOnly = true)
    public Tenant get(UUID id) {
        return tenantRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Tenant not found"));
    }
}
