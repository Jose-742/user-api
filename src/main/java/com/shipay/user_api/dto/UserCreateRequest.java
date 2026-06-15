package com.shipay.user_api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UserCreateRequest(

        @Schema(description = "User's full name", example = "John Doe")
        @NotBlank(message = "{user.name.required}")
        String name,

        @Schema(description = "User's email", example = "john.doe@example.com")
        @NotBlank(message = "{user.email.required}")
        @Email(message = "{user.email.invalid}")
        String email,

        @Schema(description = "User role identifier", example = "3")
        @NotNull(message = "{user.roleId.required}")
        Long roleId,

        @Schema(description = "User password (optional). If absent, a password is generated automatically.",
                example = "MyStr0ng#Pass", nullable = true)
        @Size(min = 8, max = 100, message = "{user.password.size}")
        String password

) {}
