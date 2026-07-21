package com.saas.controller;

import com.saas.common.ApiResponse;
import com.saas.common.WebUtil;
import com.saas.dto.AccountDtos;
import com.saas.service.AccountService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** User-scoped settings. Excluded from tenant resolution (see WebConfig). */
@RestController
@RequestMapping("/api/v1/account")
@RequiredArgsConstructor
public class AccountController {

    private final AccountService accountService;

    @GetMapping("/profile")
    public ApiResponse<AccountDtos.ProfileResponse> profile() {
        return ApiResponse.ok(accountService.getProfile(WebUtil.principal().userId()));
    }

    @PutMapping("/profile")
    public ApiResponse<AccountDtos.ProfileResponse> updateProfile(@RequestBody AccountDtos.UpdateProfileRequest request) {
        return ApiResponse.ok(accountService.updateProfile(WebUtil.principal().userId(), request.fullName()));
    }

    @PutMapping("/password")
    public ApiResponse<Void> changePassword(@Valid @RequestBody AccountDtos.ChangePasswordRequest request) {
        accountService.changePassword(WebUtil.principal().userId(), request.currentPassword(), request.newPassword());
        return ApiResponse.ok(null);
    }

    @PutMapping("/mfa")
    public ApiResponse<AccountDtos.ProfileResponse> setMfa(@RequestBody AccountDtos.UpdateMfaRequest request) {
        return ApiResponse.ok(accountService.setMfa(WebUtil.principal().userId(), request.enabled()));
    }
}
