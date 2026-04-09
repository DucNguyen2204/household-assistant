package com.financeassistant.transaction.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

public record QuickEntryRequest(
        @NotNull @DecimalMin("0.01") BigDecimal amount,
        UUID accountId,      // defaults to user's first account
        UUID categoryId,     // defaults to "Other Expense"
        String description,  // defaults to ""
        LocalDate transactionDate // defaults to today
) {}
