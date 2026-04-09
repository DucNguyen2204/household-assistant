package com.financeassistant.recommendation.rules;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import com.financeassistant.budget.Budget;
import com.financeassistant.budget.BudgetPeriod;
import com.financeassistant.budget.BudgetPeriodRepository;
import com.financeassistant.budget.BudgetRepository;
import com.financeassistant.recommendation.Recommendation;
import com.financeassistant.recommendation.RecommendationRule;
import com.financeassistant.recommendation.RecommendationSeverity;

/** Fires when budget > threshold% used with more than 7 days left in month. */
@Component
@RequiredArgsConstructor
public class BudgetApproachingRule implements RecommendationRule {

    private static final int DAYS_REMAINING_THRESHOLD = 7;

    private final BudgetRepository budgetRepository;
    private final BudgetPeriodRepository budgetPeriodRepository;

    @Override
    public String getType() { return "BUDGET_APPROACHING"; }

    @Override
    public Optional<Recommendation> evaluate(UUID userId, UUID householdId) {
        LocalDate now = LocalDate.now();
        int daysLeft = now.lengthOfMonth() - now.getDayOfMonth();
        if (daysLeft <= DAYS_REMAINING_THRESHOLD) return Optional.empty();

        List<Budget> budgets = budgetRepository.findByHouseholdId(householdId);
        for (Budget budget : budgets) {
            Optional<BudgetPeriod> period = budgetPeriodRepository
                    .findByBudgetIdAndYearAndMonth(budget.getId(), now.getYear(), now.getMonthValue());
            if (period.isEmpty()) continue;

            BigDecimal spent = period.get().getSpentAmount();
            int pct = spent.multiply(BigDecimal.valueOf(100))
                    .divide(budget.getMonthlyLimit(), 0, RoundingMode.FLOOR).intValue();

            if (pct >= budget.getAlertThresholdPct()) {
                return Optional.of(Recommendation.builder()
                        .type(getType())
                        .title(budget.getCategory().getName() + " budget at " + pct + "%")
                        .body("Your " + budget.getCategory().getName() + " budget is " + pct + "% used with " + daysLeft + " days remaining.")
                        .severity(RecommendationSeverity.WARNING)
                        .expiresAt(Instant.now().plus(30, ChronoUnit.DAYS))
                        .build());
            }
        }
        return Optional.empty();
    }
}
