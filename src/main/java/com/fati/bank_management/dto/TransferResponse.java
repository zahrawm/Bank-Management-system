package com.fati.bank_management.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record TransferResponse(
        String reference,
        Long fromAccountId,
        Long toAccountId,
        BigDecimal amount,
        BigDecimal fromBalanceAfter,
        LocalDateTime createdAt
) {}