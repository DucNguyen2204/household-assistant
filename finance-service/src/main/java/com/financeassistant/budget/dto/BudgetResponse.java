package com.financeassistant.budget.dto;

import java.math.BigDecimal;
import java.util.UUID;

import com.financeassistant.budget.Budget;
import com.financeassistant.budget.BudgetType;

public record BudgetResponse(
        UUID id,
        UUID categoryId,
        String categoryName,
        BigDecimal monthlyLimit,
        int alertThresholdPct,
        BudgetType type
) {
    public static BudgetResponse from(Budget budget) {
        return new BudgetResponse(
                budget.getId(),
                budget.getCategory().getId(),
                budget.getCategory().getName(),
                budget.getMonthlyLimit(),
                budget.getAlertThresholdPct(),
                budget.getType()
        );
    }
}
