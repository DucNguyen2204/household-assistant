package com.financeassistant.budget.dto;

import java.math.BigDecimal;
import java.util.UUID;

import com.financeassistant.budget.BudgetType;

public record BudgetStatusResponse(
        UUID budgetId,
        UUID categoryId,
        String categoryName,
        BigDecimal monthlyLimit,
        BigDecimal spentAmount,
        int spentPercent,
        int alertThresholdPct,
        boolean alertFired,
        BudgetType type
) {}
