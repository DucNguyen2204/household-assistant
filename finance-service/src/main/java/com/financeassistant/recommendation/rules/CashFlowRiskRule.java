package com.financeassistant.recommendation.rules;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import com.financeassistant.account.AccountRepository;
import com.financeassistant.recommendation.Recommendation;
import com.financeassistant.recommendation.RecommendationRule;
import com.financeassistant.recommendation.RecommendationSeverity;
import com.financeassistant.transaction.TransactionRepository;
import com.financeassistant.transaction.TransactionType;

/**
 * Fires when projected end-of-month balance falls below zero.
 * Uses 30-day daily burn rate to project forward.
 */
@Component
@RequiredArgsConstructor
public class CashFlowRiskRule implements RecommendationRule {

    private final TransactionRepository transactionRepository;
    private final AccountRepository accountRepository;

    @Override
    public String getType() { return "CASH_FLOW_RISK"; }

    @Override
    public Optional<Recommendation> evaluate(UUID userId, UUID householdId) {
        LocalDate now = LocalDate.now();
        LocalDate thirtyDaysAgo = now.minusDays(30);

        BigDecimal income30 = transactionRepository.sumByTypeAndDateRange(householdId, TransactionType.INCOME, thirtyDaysAgo, now);
        BigDecimal expense30 = transactionRepository.sumByTypeAndDateRange(householdId, TransactionType.EXPENSE, thirtyDaysAgo, now);
        BigDecimal dailyBurn = expense30.subtract(income30).divide(BigDecimal.valueOf(30), 2, RoundingMode.HALF_UP);

        if (dailyBurn.compareTo(BigDecimal.ZERO) <= 0) return Optional.empty();

        BigDecimal balance = accountRepository.sumInitialBalances(householdId)
                .add(transactionRepository.sumByTypeUpTo(householdId, TransactionType.INCOME, now))
                .subtract(transactionRepository.sumByTypeUpTo(householdId, TransactionType.EXPENSE, now));

        int daysRemaining = now.lengthOfMonth() - now.getDayOfMonth();
        BigDecimal projectedBalance = balance.subtract(dailyBurn.multiply(BigDecimal.valueOf(daysRemaining)));

        if (projectedBalance.compareTo(BigDecimal.ZERO) < 0) {
            return Optional.of(Recommendation.builder()
                    .type(getType())
                    .title("Cash flow risk: projected shortfall this month")
                    .body("At the current burn rate you may run out of funds before month end. Consider reducing spending.")
                    .severity(RecommendationSeverity.ALERT)
                    .expiresAt(Instant.now().plus(30, ChronoUnit.DAYS))
                    .build());
        }
        return Optional.empty();
    }
}
