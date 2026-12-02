package com.app.dto.response;

import com.app.entity.Role;

import java.time.Instant;

public record UserResponse(
        Long id,
        String fullName,
        String email,
        String phone,
        Role role,
        boolean enabled,
        Instant createdAt
) {}
