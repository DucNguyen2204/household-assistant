package com.financeassistant.budget.dto;

import java.math.BigDecimal;
import java.util.UUID;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import com.financeassistant.budget.BudgetType;

public record CreateBudgetRequest(
        @NotNull UUID categoryId,
        @NotNull @DecimalMin("0.01") BigDecimal monthlyLimit,
        @Min(1) @Max(100) Integer alertThresholdPct,
        BudgetType type
) {}
