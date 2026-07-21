package com.saas.common;

import com.saas.security.AuthPrincipal;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.context.SecurityContextHolder;

public final class WebUtil {

    public static AuthPrincipal principal() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof AuthPrincipal principal)) {
            return null;
        }
        return principal;
    }

    public static String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("x-forwarded-for");
        return (forwarded == null || forwarded.isBlank())
            ? request.getRemoteAddr()
            : forwarded.split(",")[0].trim();
    }

    private WebUtil() {
    }
}
