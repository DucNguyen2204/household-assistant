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

import com.financeassistant.goal.Goal;
import com.financeassistant.goal.GoalRepository;
import com.financeassistant.recommendation.Recommendation;
import com.financeassistant.recommendation.RecommendationRule;
import com.financeassistant.recommendation.RecommendationSeverity;
import com.financeassistant.transaction.TransactionRepository;
import com.financeassistant.transaction.TransactionType;

/** Fires when monthly savings < what the goal requires to stay on track. */
@Component
@RequiredArgsConstructor
public class GoalBehindRule implements RecommendationRule {

    private final GoalRepository goalRepository;
    private final TransactionRepository transactionRepository;

    @Override
    public String getType() { return "GOAL_BEHIND"; }

    @Override
    public Optional<Recommendation> evaluate(UUID userId, UUID householdId) {
        LocalDate now = LocalDate.now();
        BigDecimal income = transactionRepository.sumByTypeAndPeriod(householdId, TransactionType.INCOME, now.getYear(), now.getMonthValue());
        BigDecimal expense = transactionRepository.sumByTypeAndPeriod(householdId, TransactionType.EXPENSE, now.getYear(), now.getMonthValue());
        BigDecimal monthlySavings = income.subtract(expense);

        List<Goal> goals = goalRepository.findByHouseholdIdOrderByCreatedAtAsc(householdId);
        for (Goal goal : goals) {
            if (goal.getTargetDate() == null) continue;
            BigDecimal remaining = goal.getTargetAmount().subtract(goal.getCurrentAmount());
            if (remaining.compareTo(BigDecimal.ZERO) <= 0) continue;

            long months = ChronoUnit.MONTHS.between(now.withDayOfMonth(1), goal.getTargetDate().withDayOfMonth(1));
            if (months <= 0) continue;

            BigDecimal needed = remaining.divide(BigDecimal.valueOf(months), 0, RoundingMode.CEILING);
            if (monthlySavings.compareTo(needed) < 0) {
                return Optional.of(Recommendation.builder()
                        .type(getType())
                        .title("Goal \"" + goal.getName() + "\" is behind schedule")
                        .body("You need to save " + needed + " VND/month to reach your goal by " + goal.getTargetDate() + ". Current monthly savings: " + monthlySavings + " VND.")
                        .severity(RecommendationSeverity.WARNING)
                        .expiresAt(Instant.now().plus(30, ChronoUnit.DAYS))
                        .build());
            }
        }
        return Optional.empty();
    }
}
