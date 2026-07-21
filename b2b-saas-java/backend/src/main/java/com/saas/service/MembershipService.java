package com.saas.service;

import com.saas.domain.TenantMembership;
import com.saas.domain.User;
import com.saas.domain.enums.Role;
import com.saas.dto.MembershipDtos;
import com.saas.dto.MembershipDtos.MembershipResponse;
import com.saas.exception.ResourceNotFoundException;
import com.saas.repository.TenantMembershipRepository;
import com.saas.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class MembershipService {

    private final TenantMembershipRepository membershipRepository;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public List<MembershipResponse> list(UUID tenantId) {
        return membershipRepository.findByTenantId(tenantId).stream()
            .map(this::toResponse)
            .toList();
    }

    @Transactional
    public MembershipResponse invite(UUID tenantId, MembershipDtos.InviteMemberRequest request) {
        User user = userRepository.findByEmail(request.email().toLowerCase())
            .orElseThrow(() -> new ResourceNotFoundException(
                "No user with email " + request.email() + ". They must register first."));
        if (membershipRepository.findByUserIdAndTenantIdAndStatus(user.getId(), tenantId, "active").isPresent()) {
            throw new IllegalStateException("User is already a member of this tenant");
        }
        Role role = (request.role() == null || request.role().isBlank())
            ? Role.MEMBER : Role.valueOf(request.role().toUpperCase());

        TenantMembership membership = new TenantMembership();
        membership.setTenantId(tenantId);
        membership.setUserId(user.getId());
        membership.setRole(role);
        membershipRepository.save(membership);
        return toResponse(membership);
    }

    @Transactional
    public void updateRole(UUID tenantId, UUID membershipId, MembershipDtos.UpdateRoleRequest request) {
        TenantMembership membership = requireMembership(tenantId, membershipId);
        membership.setRole(Role.valueOf(request.role().toUpperCase()));
        membershipRepository.save(membership);
    }

    @Transactional
    public void remove(UUID tenantId, UUID membershipId) {
        TenantMembership membership = requireMembership(tenantId, membershipId);
        if (membership.getRole() == Role.OWNER) {
            throw new IllegalStateException("Cannot remove the tenant owner");
        }
        membershipRepository.delete(membership);
    }

    private TenantMembership requireMembership(UUID tenantId, UUID membershipId) {
        TenantMembership membership = membershipRepository.findById(membershipId)
            .orElseThrow(() -> new ResourceNotFoundException("Membership not found"));
        if (!membership.getTenantId().equals(tenantId)) {
            throw new ResourceNotFoundException("Membership not found");
        }
        return membership;
    }

    private MembershipResponse toResponse(TenantMembership membership) {
        User user = userRepository.findById(membership.getUserId()).orElse(null);
        return new MembershipResponse(
            membership.getId(),
            membership.getUserId(),
            user == null ? null : user.getEmail(),
            user == null ? null : user.getFullName(),
            membership.getRole().name(),
            membership.getStatus());
    }
}
