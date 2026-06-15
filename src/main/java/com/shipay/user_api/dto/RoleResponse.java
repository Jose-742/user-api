package com.shipay.user_api.dto;

import com.shipay.user_api.domain.entity.Role;

public record RoleResponse(
        Long id,
        String description
) {
    public static RoleResponse from(Role role) {
        if (role == null) return null;
        return new RoleResponse(role.getId(), role.getDescription());
    }
}
