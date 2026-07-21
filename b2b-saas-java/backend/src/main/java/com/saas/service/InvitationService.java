package com.saas.service;

import com.saas.config.AppProperties;
import com.saas.domain.Tenant;
import com.saas.domain.TenantInvitation;
import com.saas.domain.TenantMembership;
import com.saas.domain.enums.Role;
import com.saas.dto.InvitationDtos;
import com.saas.dto.InvitationDtos.AcceptResponse;
import com.saas.dto.InvitationDtos.InvitationResponse;
import com.saas.exception.ResourceNotFoundException;
import com.saas.exception.TenantAccessDeniedException;
import com.saas.repository.TenantInvitationRepository;
import com.saas.repository.TenantMembershipRepository;
import com.saas.repository.TenantRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class InvitationService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final TenantInvitationRepository invitationRepository;
    private final TenantMembershipRepository membershipRepository;
    private final TenantRepository tenantRepository;
    private final MailService mailService;
    private final AppProperties appProperties;

    @Transactional
    public InvitationResponse invite(UUID tenantId, InvitationDtos.InviteRequest request, UUID invitedBy) {
        Role role = (request.role() == null || request.role().isBlank())
            ? Role.MEMBER : Role.valueOf(request.role().toUpperCase());
        String tenantName = tenantRepository.findById(tenantId).map(Tenant::getName).orElse("the workspace");

        String rawToken = generateToken();
        TenantInvitation invitation = new TenantInvitation();
        invitation.setTenantId(tenantId);
        invitation.setEmail(request.email().toLowerCase());
        invitation.setRole(role);
        invitation.setTokenHash(sha256Hex(rawToken));
        invitation.setInvitedBy(invitedBy);
        invitation.setStatus("pending");
        invitation.setExpiresAt(Instant.now().plus(7, ChronoUnit.DAYS));
        invitationRepository.save(invitation);

        String inviteUrl = appProperties.getFrontendUrl() + "/invite?token=" + rawToken;
        mailService.sendInvitation(invitation.getEmail(), tenantName, inviteUrl);

        return new InvitationResponse(
            invitation.getId(), invitation.getTenantId(), invitation.getEmail(),
            invitation.getRole().name(), invitation.getStatus(),
            invitation.getExpiresAt(), invitation.getCreatedAt(),
            mailService.isSimulated() ? inviteUrl : null);
    }

    @Transactional(readOnly = true)
    public List<InvitationResponse> listPending(UUID tenantId) {
        return invitationRepository.findByTenantIdAndStatus(tenantId, "pending").stream()
            .map(i -> new InvitationResponse(
                i.getId(), i.getTenantId(), i.getEmail(), i.getRole().name(),
                i.getStatus(), i.getExpiresAt(), i.getCreatedAt(), null))
            .toList();
    }

    @Transactional
    public void revoke(UUID id, UUID tenantId) {
        TenantInvitation invitation = invitationRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Invitation not found"));
        if (!invitation.getTenantId().equals(tenantId)) {
            throw new ResourceNotFoundException("Invitation not found");
        }
        invitation.setStatus("revoked");
        invitationRepository.save(invitation);
    }

    /**
     * Accept an invitation for the given user. Used both by the registration flow
     * (new user) and the existing-user accept endpoint. The token email must match.
     */
    @Transactional
    public AcceptResponse accept(String rawToken, UUID userId, String userEmail) {
        TenantInvitation invitation = invitationRepository.findByTokenHash(sha256Hex(rawToken))
            .orElseThrow(() -> new ResourceNotFoundException("Invalid or unknown invitation token"));
        if (!"pending".equals(invitation.getStatus())) {
            throw new IllegalStateException("Invitation is no longer pending (status: " + invitation.getStatus() + ")");
        }
        if (invitation.getExpiresAt().isBefore(Instant.now())) {
            throw new IllegalStateException("Invitation has expired");
        }
        if (!invitation.getEmail().equalsIgnoreCase(userEmail)) {
            throw new TenantAccessDeniedException("This invitation is for a different email address");
        }
        if (membershipRepository.findByUserIdAndTenantIdAndStatus(userId, invitation.getTenantId(), "active").isPresent()) {
            throw new IllegalStateException("You are already a member of this tenant");
        }

        TenantMembership membership = new TenantMembership();
        membership.setUserId(userId);
        membership.setTenantId(invitation.getTenantId());
        membership.setRole(invitation.getRole());
        membershipRepository.save(membership);

        invitation.setStatus("accepted");
        invitation.setAcceptedAt(Instant.now());
        invitationRepository.save(invitation);

        String tenantName = tenantRepository.findById(invitation.getTenantId())
            .map(Tenant::getName).orElse("the workspace");
        return new AcceptResponse(invitation.getTenantId(), tenantName, invitation.getRole().name());
    }

    private static String generateToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return HexFormat.of().formatHex(bytes);
    }

    private static String sha256Hex(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(input.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }
}
