package com.fati.auth_service.dto;

import jakarta.validation.constraints.Email;

public record PatchUserRequest(

        String fullName,

        @Email(message = "Email must be valid")
        String email
) {}