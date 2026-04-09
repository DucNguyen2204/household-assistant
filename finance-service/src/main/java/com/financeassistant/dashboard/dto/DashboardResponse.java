package com.financeassistant.dashboard.dto;

import java.util.List;

import com.financeassistant.analytics.dto.MonthlySummaryResponse;
import com.financeassistant.budget.dto.BudgetStatusResponse;
import com.financeassistant.goal.dto.GoalProgressResponse;
import com.financeassistant.recommendation.dto.RecommendationResponse;
import com.financeassistant.transaction.dto.TransactionResponse;

public record DashboardResponse(
        MonthlySummaryResponse currentMonth,
        List<BudgetStatusResponse> budgetStatus,
        List<TransactionResponse> recentTransactions,
        List<RecommendationResponse> topRecommendations,
        List<GoalProgressResponse> goals
) {}
