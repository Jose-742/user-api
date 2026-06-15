package com.shipay.user_api.dto;

import com.shipay.user_api.domain.entity.User;

import java.time.LocalDate;

public record UserResponse(
        Long id,
        String name,
        String email,
        RoleResponse role,
        LocalDate createdAt,
        String generatedPassword
) {
    public static UserResponse from(User user, String generatedPassword) {
        return new UserResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                RoleResponse.from(user.getRole()),
                user.getCreatedAt(),
                generatedPassword
        );
    }
}
