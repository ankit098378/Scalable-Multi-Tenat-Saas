package com.saas.service;

import com.saas.domain.User;
import com.saas.dto.AccountDtos;
import com.saas.dto.AccountDtos.ProfileResponse;
import com.saas.exception.ResourceNotFoundException;
import com.saas.exception.TenantAccessDeniedException;
import com.saas.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/** User-scoped account operations (not tied to a specific tenant). */
@Service
@RequiredArgsConstructor
public class AccountService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional(readOnly = true)
    public ProfileResponse getProfile(UUID userId) {
        return toProfile(require(userId));
    }

    @Transactional
    public ProfileResponse updateProfile(UUID userId, String fullName) {
        User user = require(userId);
        user.setFullName(fullName);
        userRepository.save(user);
        return toProfile(user);
    }

    @Transactional
    public void changePassword(UUID userId, String currentPassword, String newPassword) {
        User user = require(userId);
        if (!passwordEncoder.matches(currentPassword, user.getPasswordHash())) {
            throw new TenantAccessDeniedException("Current password is incorrect");
        }
        if (newPassword == null || newPassword.length() < 8) {
            throw new IllegalStateException("New password must be at least 8 characters");
        }
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        userRepository.save(user);
    }

    @Transactional
    public ProfileResponse setMfa(UUID userId, boolean enabled) {
        User user = require(userId);
        user.setMfaEnabled(enabled);
        userRepository.save(user);
        return toProfile(user);
    }

    private User require(UUID userId) {
        return userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private ProfileResponse toProfile(User user) {
        return new ProfileResponse(user.getId(), user.getEmail(), user.getFullName(), user.isMfaEnabled());
    }
}
