package com.sep.core_service.security;

import java.util.UUID;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import com.sep.core_service.exception.UnauthorizedException;

public final class SecurityUtils {

    private SecurityUtils() {}

    public static CustomUserPrincipal getCurrentPrincipal() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || !(auth.getPrincipal() instanceof CustomUserPrincipal principal)) {
            throw new UnauthorizedException("Vui lòng đăng nhập để tiếp tục!");
        }
        return principal;
    }

    public static UUID currentUserId() {
        return getCurrentPrincipal().getId();
    }

    public static String currentUsername() {
        return getCurrentPrincipal().getUsername();
    }

    public static boolean hasRole(String role) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) return false;
        if (auth.getPrincipal() instanceof CustomUserPrincipal principal) {
            return principal.hasRole(role);
        }
        String expected = "ROLE_" + role.toUpperCase();
        return auth.getAuthorities().stream().anyMatch(a -> expected.equals(a.getAuthority()));
    }

    public static boolean isAdmin() {
        return hasRole("ADMIN");
    }
}
