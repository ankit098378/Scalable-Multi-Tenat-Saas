package com.saas.service;

import com.saas.domain.Tenant;
import com.saas.domain.TenantMembership;
import com.saas.domain.User;
import com.saas.domain.enums.PlanTier;
import com.saas.domain.enums.Role;
import com.saas.dto.AuthDtos;
import com.saas.dto.AuthDtos.TenantSummary;
import com.saas.exception.ResourceNotFoundException;
import com.saas.exception.TenantAccessDeniedException;
import com.saas.repository.SubscriptionRepository;
import com.saas.repository.TenantMembershipRepository;
import com.saas.repository.TenantRepository;
import com.saas.repository.UserRepository;
import com.saas.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final TenantRepository tenantRepository;
    private final TenantMembershipRepository membershipRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final InvitationService invitationService;

    @Transactional
    public AuthDtos.LoginResponse login(AuthDtos.LoginRequest request) {
        User user = userRepository.findByEmail(request.email().toLowerCase())
            .orElseThrow(() -> new ResourceNotFoundException("Invalid email or password"));
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new ResourceNotFoundException("Invalid email or password");
        }
        if (!"active".equalsIgnoreCase(user.getStatus())) {
            throw new TenantAccessDeniedException("User account is not active");
        }
        user.setLastLoginAt(Instant.now());
        userRepository.save(user);
        return buildLoginResponse(user);
    }

    @Transactional
    public AuthDtos.LoginResponse register(AuthDtos.RegisterRequest request) {
        if (userRepository.findByEmail(request.email().toLowerCase()).isPresent()) {
            throw new IllegalStateException("Email is already registered");
        }

        boolean hasInvitation = request.invitationToken() != null && !request.invitationToken().isBlank();
        if (!hasInvitation) {
            if (request.tenantName() == null || request.tenantName().isBlank()) {
                throw new IllegalStateException("tenantName is required");
            }
            if (request.slug() == null || request.slug().isBlank()) {
                throw new IllegalStateException("slug is required");
            }
            if (tenantRepository.existsBySlug(request.slug())) {
                throw new IllegalStateException("Tenant slug is already taken");
            }
        }

        User user = new User();
        user.setEmail(request.email().toLowerCase());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setFullName(request.fullName());
        user.setStatus("active");
        userRepository.save(user);

        if (hasInvitation) {
            // Join the inviting tenant with the invited role — no new tenant is created.
            invitationService.accept(request.invitationToken(), user.getId(), user.getEmail());
        } else {
            Tenant tenant = new Tenant();
            tenant.setName(request.tenantName());
            tenant.setSlug(request.slug());
            tenant.setPlanTier(PlanTier.FREE);
            tenantRepository.save(tenant);

            TenantMembership membership = new TenantMembership();
            membership.setUserId(user.getId());
            membership.setTenantId(tenant.getId());
            membership.setRole(Role.OWNER);
            membershipRepository.save(membership);

            var subscription = new com.saas.domain.Subscription();
            subscription.setTenantId(tenant.getId());
            subscription.setPlanTier(PlanTier.FREE);
            subscription.setStatus("active");
            subscriptionRepository.save(subscription);
        }

        return buildLoginResponse(user);
    }

    @Transactional(readOnly = true)
    public List<TenantSummary> listTenants(UUID userId) {
        return membershipRepository.findByUserIdAndStatus(userId, "active").stream()
            .map(m -> tenantRepository.findById(m.getTenantId())
                .map(t -> new TenantSummary(t.getId(), t.getName(), t.getSlug(), m.getRole().name()))
                .orElse(null))
            .filter(Objects::nonNull)
            .toList();
    }

    private AuthDtos.LoginResponse buildLoginResponse(User user) {
        List<TenantSummary> tenants = listTenants(user.getId());
        UUID defaultTenantId = tenants.isEmpty() ? null : tenants.get(0).id();
        String token = jwtService.generate(user.getId(), user.getEmail());
        return new AuthDtos.LoginResponse(
            token, user.getId(), user.getEmail(), defaultTenantId, tenants);
    }
}
