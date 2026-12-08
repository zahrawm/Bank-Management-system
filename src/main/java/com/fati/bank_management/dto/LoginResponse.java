package com.fati.bank_management.dto;

public record LoginResponse(
        String token,
        String tokenType,
        long expiresInSeconds
) {}