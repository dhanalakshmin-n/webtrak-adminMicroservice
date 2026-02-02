package com.webtrak.admin.client;

import com.webtrak.admin.client.dto.AuthUserSummaryDto;
import com.webtrak.admin.exception.BusinessException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.util.List;
import java.util.Map;

/**
 * Calls authorization-service: user exists, get user (userType/roles), update user roles.
 * For getUserById and updateUserRoles, pass caller's Bearer token (HR/ADMIN).
 */
@Component
public class AuthServiceClient {

    private final WebClient webClient;
    private final String baseUrl;

    public AuthServiceClient(@Value("${auth-service.base-url}") String baseUrl) {
        this.baseUrl = baseUrl;
        this.webClient = WebClient.builder()
                .baseUrl(baseUrl)
                .defaultHeader(HttpHeaders.CONTENT_TYPE, "application/json")
                .build();
    }

    private WebClient.RequestHeadersSpec<?> withAuth(WebClient.RequestHeadersSpec<?> spec, String bearerToken) {
        if (bearerToken != null && !bearerToken.isBlank()) {
            return spec.header(HttpHeaders.AUTHORIZATION, "Bearer " + bearerToken.trim());
        }
        return spec;
    }

    /**
     * Get user by id (userType, roles). Requires ADMIN or HR token.
     */
    public AuthUserSummaryDto getUserById(Long userId, String bearerToken) {
        if (userId == null) return null;
        try {
            return withAuth(webClient.get().uri("/auth/users/{userId}", userId), bearerToken)
                    .retrieve()
                    .bodyToMono(AuthUserSummaryDto.class)
                    .block();
        } catch (WebClientResponseException.NotFound e) {
            return null;
        } catch (WebClientResponseException e) {
            throw new BusinessException("Authorization service returned " + e.getStatusCode() + ". Ensure you use ADMIN or HR token.");
        } catch (Exception e) {
            throw new BusinessException("Unable to get user from authorization-service: " + (e.getMessage() != null ? e.getMessage() : "connection failed"));
        }
    }

    /**
     * Update user roles (e.g. add MANAGER when allocating as manager). Requires ADMIN or HR token.
     */
    public void updateUserRoles(Long userId, List<String> roles, String bearerToken) {
        if (userId == null) return;
        try {
            withAuth(webClient.put().uri("/auth/users/{userId}/roles", userId).bodyValue(roles != null ? roles : List.of()), bearerToken)
                    .retrieve()
                    .toBodilessEntity()
                    .block();
        } catch (WebClientResponseException e) {
            throw new BusinessException("Unable to update user roles. Authorization service returned " + e.getStatusCode() + ". " + (e.getResponseBodyAsString() != null ? e.getResponseBodyAsString() : ""));
        } catch (Exception e) {
            throw new BusinessException("Unable to update user roles: " + (e.getMessage() != null ? e.getMessage() : "connection failed"));
        }
    }

    /**
     * Returns true only when the user exists in auth DB (200 with body { "exists": true }).
     * Returns false when user is not found (404). Never accepts a non-existent user as existing.
     * Throws BusinessException if authorization-service is unreachable or returns an unexpected response.
     */
    public boolean userExists(Long userId) {
        if (userId == null) {
            return false;
        }
        try {
            Map<String, Boolean> body = webClient.get()
                    .uri("/auth/users/{userId}/exists", userId)
                    .retrieve()
                    .bodyToMono(new ParameterizedTypeReference<Map<String, Boolean>>() {})
                    .block();
            return body != null && Boolean.TRUE.equals(body.get("exists"));
        } catch (WebClientResponseException.NotFound e) {
            return false;
        } catch (WebClientResponseException e) {
            throw new BusinessException("Unable to verify user. Authorization service returned " + e.getStatusCode() + ". Please ensure authorization-service is running at " + baseUrl + ".");
        } catch (Exception e) {
            throw new BusinessException("Unable to verify user. Authorization service may be unavailable. Please ensure authorization-service is running at " + baseUrl + ". Error: " + (e.getMessage() != null ? e.getMessage() : "connection failed"));
        }
    }
}
