package com.webtrak.admin.client.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * User summary from authorization-service (GET /auth/users/{userId}).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AuthUserSummaryDto {

    private Long userId;
    private String email;
    private String userType;
    private Boolean active;
    private List<String> roles;
}
