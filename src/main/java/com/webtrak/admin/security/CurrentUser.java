package com.webtrak.admin.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;

/** Caller identity from JWT (principal is userId string). */
public final class CurrentUser {

    private CurrentUser() {}

    public static Optional<Long> getUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || auth.getPrincipal() == null) return Optional.empty();
        try {
            return Optional.of(Long.parseLong(auth.getPrincipal().toString()));
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }

    public static boolean hasRole(String role) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || auth.getAuthorities() == null) return false;
        String expected = "ROLE_" + (role == null ? "" : role.trim().toUpperCase());
        return auth.getAuthorities().stream()
                .anyMatch(a -> expected.equals(a.getAuthority()));
    }
}
