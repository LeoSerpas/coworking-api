package com.coworking.api.dto.response;

import com.coworking.api.domain.Role;

import java.time.LocalDateTime;

public record UserResponse(
        Long id,
        String name,
        String username,
        String email,
        Role role,
        boolean enabled,
        LocalDateTime createdAt
) {
}