package com.webtrak.admin.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class JwtFilter extends OncePerRequestFilter {

    private final JwtSupport jwtSupport;

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain
    ) throws ServletException, IOException {
        String authHeader = request.getHeader("Authorization");
        String token = null;
        if (authHeader != null && !authHeader.isBlank()) {
            token = authHeader.startsWith("Bearer ") ? authHeader.substring(7).trim() : authHeader.trim();
        }

        if (token != null && !token.isBlank() && jwtSupport.validateToken(token)) {
            Long userId = jwtSupport.getUserIdFromToken(token);
            List<String> roles = jwtSupport.getRolesFromToken(token);
            var authorities = roles == null ? Collections.<SimpleGrantedAuthority>emptyList() : roles.stream()
                    .map(r -> r == null ? "" : r.toString().trim().toUpperCase())
                    .filter(s -> !s.isEmpty())
                    .map(r -> new SimpleGrantedAuthority("ROLE_" + r))
                    .collect(Collectors.toList());
            String principal = userId != null ? userId.toString() : "user";
            var auth = new UsernamePasswordAuthenticationToken(principal, null, authorities);
            SecurityContextHolder.getContext().setAuthentication(auth);
            request.setAttribute("JWT_TOKEN", token);
        }

        filterChain.doFilter(request, response);
    }
}
