package com.financeassistant.dashboard;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import com.financeassistant.analytics.AnalyticsService;
import com.financeassistant.analytics.dto.MonthlySummaryResponse;
import com.financeassistant.budget.BudgetService;
import com.financeassistant.dashboard.dto.DashboardResponse;
import com.financeassistant.goal.GoalService;
import com.financeassistant.recommendation.RecommendationEngine;
import com.financeassistant.recommendation.RecommendationRepository;
import com.financeassistant.recommendation.dto.RecommendationResponse;
import com.financeassistant.transaction.TransactionRepository;
import com.financeassistant.transaction.dto.TransactionResponse;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private static final int RECENT_TRANSACTIONS_LIMIT = 5;
    private static final int TOP_RECOMMENDATIONS_LIMIT = 3;

    private final AnalyticsService analyticsService;
    private final BudgetService budgetService;
    private final GoalService goalService;
    private final RecommendationEngine recommendationEngine;
    private final RecommendationRepository recommendationRepository;
    private final TransactionRepository transactionRepository;

    public DashboardResponse getDashboard(UUID userId, UUID householdId) {
        LocalDate now = LocalDate.now();

        recommendationEngine.generateForUser(userId);

        MonthlySummaryResponse summary = analyticsService.getMonthlySummary(householdId, now.getYear(), now.getMonthValue());

        List<TransactionResponse> recent = transactionRepository
                .findRecentByHouseholdId(householdId, PageRequest.of(0, RECENT_TRANSACTIONS_LIMIT))
                .stream()
                .map(TransactionResponse::from)
                .toList();

        List<RecommendationResponse> recommendations = recommendationRepository
                .findActiveByUserId(userId, Instant.now())
                .stream()
                .limit(TOP_RECOMMENDATIONS_LIMIT)
                .map(RecommendationResponse::from)
                .toList();

        return new DashboardResponse(
                summary,
                budgetService.getBudgetStatus(householdId),
                recent,
                recommendations,
                goalService.listGoals(householdId)
        );
    }
}
