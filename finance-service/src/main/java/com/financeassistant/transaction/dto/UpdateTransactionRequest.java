package com.financeassistant.transaction.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import com.financeassistant.transaction.TransactionType;

public record UpdateTransactionRequest(
        @NotNull UUID accountId,
        UUID categoryId,
        @NotNull @DecimalMin("0.01") BigDecimal amount,
        @NotNull TransactionType type,
        @NotBlank @Size(max = 255) String description,
        @NotNull LocalDate transactionDate,
        boolean recurring,
        @Size(max = 100) String recurrenceRule,
        List<String> tags,
        String notes
) {}
