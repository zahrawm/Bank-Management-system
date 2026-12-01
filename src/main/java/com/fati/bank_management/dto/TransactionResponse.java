package com.fati.bank_management.dto;

import com.fati.bank_management.entity.TransactionType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record TransactionResponse(
        Long id,
        String reference,
        TransactionType type,
        BigDecimal amount,
        BigDecimal balanceAfter,
        Long accountId,
        LocalDateTime createdAt
) {}