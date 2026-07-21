package com.saas.config;

import com.saas.domain.Project;
import com.saas.domain.Subscription;
import com.saas.domain.Tenant;
import com.saas.domain.TenantMembership;
import com.saas.domain.User;
import com.saas.domain.enums.PlanTier;
import com.saas.domain.enums.Role;
import com.saas.repository.ProjectRepository;
import com.saas.repository.SubscriptionRepository;
import com.saas.repository.TenantMembershipRepository;
import com.saas.repository.TenantRepository;
import com.saas.repository.UserRepository;
import com.saas.tenancy.TenantContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/**
 * Seeds a demo tenant with users in different roles so RBAC can be exercised.
 * Runs after Flyway migrations. The seeded projects exercise the RLS write path.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Order(1)
public class DataInitializer implements CommandLineRunner {

    private final AppProperties properties;
    private final UserRepository userRepository;
    private final TenantRepository tenantRepository;
    private final TenantMembershipRepository membershipRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final ProjectRepository projectRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        if (!properties.getSeed().isEnabled()) {
            return;
        }
        if (userRepository.findByEmail("owner@acme.dev").isPresent()) {
            log.info("Seed data already present — skipping.");
            return;
        }

        String passwordHash = passwordEncoder.encode("password123");

        Tenant tenant = new Tenant();
        tenant.setName("Acme Inc");
        tenant.setSlug("acme");
        tenant.setPlanTier(PlanTier.PRO);
        tenantRepository.save(tenant);

        Subscription subscription = new Subscription();
        subscription.setTenantId(tenant.getId());
        subscription.setPlanTier(PlanTier.PRO);
        subscription.setStatus("active");
        subscriptionRepository.save(subscription);

        createMember("owner@acme.dev", "Acme Owner", passwordHash, tenant.getId(), Role.OWNER);
        createMember("admin@acme.dev", "Acme Admin", passwordHash, tenant.getId(), Role.ADMIN);
        createMember("member@acme.dev", "Acme Member", passwordHash, tenant.getId(), Role.MEMBER);
        createMember("guest@acme.dev", "Acme Guest", passwordHash, tenant.getId(), Role.GUEST);

        UUID ownerId = userRepository.findByEmail("owner@acme.dev").map(User::getId).orElseThrow();

        // Tenant-scoped writes are RLS-protected, so set the tenant context so the
        // TenantRlsAspect injects app.current_tenant_id during each insert.
        TenantContext.set(new TenantContext.Ctx(tenant.getId(), ownerId, "owner@acme.dev", Role.OWNER, PlanTier.PRO));
        try {
            for (String name : List.of("Website Redesign", "Mobile App MVP", "Data Migration")) {
                Project project = new Project();
                project.setTenantId(tenant.getId());
                project.setName(name);
                project.setDescription("Seeded project: " + name);
                project.setOwnerId(ownerId);
                projectRepository.save(project);
            }
        } finally {
            TenantContext.clear();
        }

        log.info("✅ Seed data created. Demo logins: owner/admin/member/guest @acme.dev (password: password123)");
    }

    private void createMember(String email, String fullName, String passwordHash, UUID tenantId, Role role) {
        User user = new User();
        user.setEmail(email);
        user.setPasswordHash(passwordHash);
        user.setFullName(fullName);
        user.setStatus("active");
        userRepository.save(user);

        TenantMembership membership = new TenantMembership();
        membership.setUserId(user.getId());
        membership.setTenantId(tenantId);
        membership.setRole(role);
        membershipRepository.save(membership);
    }
}
