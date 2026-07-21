package com.saas.security;

import com.saas.service.ApiKeyService;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

/**
 * Stateless authentication: tries Bearer JWT first, then the {@code x-api-key} header.
 * Tenant scoping is resolved later by {@link com.saas.tenancy.TenantInterceptor}.
 */
@Component
@RequiredArgsConstructor
public class AuthenticationFilter extends OncePerRequestFilter {

    public static final String API_KEY_HEADER = "x-api-key";

    private final JwtService jwtService;
    private final ApiKeyService apiKeyService;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {

        String authHeader = request.getHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            authenticateWithJwt(authHeader.substring(7));
        } else {
            String apiKey = request.getHeader(API_KEY_HEADER);
            if (apiKey != null && !apiKey.isBlank()) {
                authenticateWithApiKey(apiKey);
            }
        }

        chain.doFilter(request, response);
    }

    private void authenticateWithJwt(String token) {
        try {
            Claims claims = jwtService.parse(token);
            UUID userId = UUID.fromString(claims.getSubject());
            String email = claims.get("email", String.class);
            setAuthentication(new AuthPrincipal(userId, email, "JWT", null));
        } catch (Exception ignored) {
            // Invalid/expired token → leave unauthenticated; Spring Security denies protected routes.
        }
    }

    private void authenticateWithApiKey(String rawKey) {
        apiKeyService.authenticate(rawKey)
            .ifPresent(resolved -> setAuthentication(
                new AuthPrincipal(null, "api-key", "API_KEY", resolved.tenantId())));
    }

    private void setAuthentication(AuthPrincipal principal) {
        var authToken = new UsernamePasswordAuthenticationToken(
            principal, null, List.of(new SimpleGrantedAuthority("ROLE_USER")));
        SecurityContextHolder.getContext().setAuthentication(authToken);
    }
}
