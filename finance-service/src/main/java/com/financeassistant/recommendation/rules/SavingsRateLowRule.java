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

import com.financeassistant.recommendation.Recommendation;
import com.financeassistant.recommendation.RecommendationRule;
import com.financeassistant.recommendation.RecommendationSeverity;
import com.financeassistant.transaction.TransactionRepository;
import com.financeassistant.transaction.TransactionType;

/** Fires when (income - expense) / income < 20% this month. */
@Component
@RequiredArgsConstructor
public class SavingsRateLowRule implements RecommendationRule {

    private static final int MIN_SAVINGS_RATE_PCT = 20;

    private final TransactionRepository transactionRepository;

    @Override
    public String getType() { return "SAVINGS_RATE_LOW"; }

    @Override
    public Optional<Recommendation> evaluate(UUID userId, UUID householdId) {
        LocalDate now = LocalDate.now();
        BigDecimal income = transactionRepository.sumByTypeAndPeriod(householdId, TransactionType.INCOME, now.getYear(), now.getMonthValue());
        BigDecimal expense = transactionRepository.sumByTypeAndPeriod(householdId, TransactionType.EXPENSE, now.getYear(), now.getMonthValue());

        if (income.compareTo(BigDecimal.ZERO) == 0) return Optional.empty();

        int rate = income.subtract(expense).multiply(BigDecimal.valueOf(100))
                .divide(income, 0, RoundingMode.FLOOR).intValue();

        if (rate < MIN_SAVINGS_RATE_PCT) {
            return Optional.of(Recommendation.builder()
                    .type(getType())
                    .title("Savings rate is only " + rate + "% this month")
                    .body("Your current savings rate (" + rate + "%) is below the recommended 20%. Try reducing discretionary spending.")
                    .severity(RecommendationSeverity.WARNING)
                    .expiresAt(Instant.now().plus(30, ChronoUnit.DAYS))
                    .build());
        }
        return Optional.empty();
    }
}
