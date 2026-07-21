package com.saas.controller;

import com.saas.common.ApiResponse;
import com.saas.common.WebUtil;
import com.saas.dto.AuthDtos;
import com.saas.exception.ResourceNotFoundException;
import com.saas.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    public ApiResponse<AuthDtos.LoginResponse> register(@Valid @RequestBody AuthDtos.RegisterRequest request) {
        return ApiResponse.ok(authService.register(request));
    }

    @PostMapping("/login")
    public ApiResponse<AuthDtos.LoginResponse> login(@Valid @RequestBody AuthDtos.LoginRequest request) {
        return ApiResponse.ok(authService.login(request));
    }

    @GetMapping("/me")
    public ApiResponse<Map<String, Object>> me() {
        var principal = WebUtil.principal();
        if (principal == null) {
            throw new ResourceNotFoundException("Not authenticated");
        }
        return ApiResponse.ok(Map.of(
            "userId", principal.userId(),
            "email", principal.email(),
            "tenants", authService.listTenants(principal.userId())));
    }
}
