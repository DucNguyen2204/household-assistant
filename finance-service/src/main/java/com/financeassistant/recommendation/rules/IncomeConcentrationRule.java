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

import com.financeassistant.recommendation.Recommendation;
import com.financeassistant.recommendation.RecommendationRule;
import com.financeassistant.recommendation.RecommendationSeverity;
import com.financeassistant.transaction.TransactionRepository;
import com.financeassistant.transaction.TransactionType;

/** Fires when >90% of income this month comes from a single source category. */
@Component
@RequiredArgsConstructor
public class IncomeConcentrationRule implements RecommendationRule {

    private final TransactionRepository transactionRepository;

    @Override
    public String getType() { return "INCOME_CONCENTRATION"; }

    @Override
    public Optional<Recommendation> evaluate(UUID userId, UUID householdId) {
        LocalDate now = LocalDate.now();
        BigDecimal totalIncome = transactionRepository.sumByTypeAndPeriod(
                householdId, TransactionType.INCOME, now.getYear(), now.getMonthValue());

        if (totalIncome.compareTo(BigDecimal.ZERO) == 0) return Optional.empty();

        List<Object[]> rows = transactionRepository.incomeByCategoryAndPeriod(
                householdId, now.getYear(), now.getMonthValue());

        for (Object[] row : rows) {
            String catName = (String) row[1];
            BigDecimal amount = (BigDecimal) row[2];
            int pct = amount.multiply(BigDecimal.valueOf(100))
                    .divide(totalIncome, 0, RoundingMode.FLOOR).intValue();
            if (pct > 90) {
                return Optional.of(Recommendation.builder()
                        .type(getType())
                        .title(pct + "% of income from " + catName)
                        .body("Over 90% of your income comes from " + catName + ". Consider diversifying income sources for financial resilience.")
                        .severity(RecommendationSeverity.INFO)
                        .expiresAt(Instant.now().plus(30, ChronoUnit.DAYS))
                        .build());
            }
        }
        return Optional.empty();
    }
}
