package com.financeassistant.recommendation.rules;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import com.financeassistant.recommendation.Recommendation;
import com.financeassistant.recommendation.RecommendationRule;
import com.financeassistant.recommendation.RecommendationSeverity;
import com.financeassistant.transaction.TransactionRepository;
import com.financeassistant.transaction.TransactionType;
import com.financeassistant.user.UserRepository;

/**
 * Fires when a category exceeds its target share of monthly income.
 * Targets: Housing ≤30%, Food ≤20%, Transport ≤10%.
 */
@Component
@RequiredArgsConstructor
public class HighSpendRatioRule implements RecommendationRule {

    private static final Map<String, Integer> TARGET_PCT = Map.of(
            "Housing", 30,
            "Food & Dining", 20,
            "Transport", 10
    );

    private final TransactionRepository transactionRepository;
    private final UserRepository userRepository;

    @Override
    public String getType() { return "HIGH_SPEND_RATIO"; }

    @Override
    public Optional<Recommendation> evaluate(UUID userId, UUID householdId) {
        LocalDate now = LocalDate.now();
        int year = now.getYear();
        int month = now.getMonthValue();

        BigDecimal income = transactionRepository.sumByTypeAndPeriod(householdId, TransactionType.INCOME, year, month);
        if (income.compareTo(BigDecimal.ZERO) == 0) return Optional.empty();

        List<Object[]> rows = transactionRepository.categoryBreakdownByPeriod(householdId, year, month);
        for (Object[] row : rows) {
            String catName = (String) row[1];
            TransactionType type = (TransactionType) row[2];
            if (type != TransactionType.EXPENSE) continue;

            Integer target = TARGET_PCT.get(catName);
            if (target == null) continue;

            BigDecimal amount = (BigDecimal) row[3];
            int pct = amount.multiply(BigDecimal.valueOf(100)).divide(income, 0, RoundingMode.FLOOR).intValue();
            if (pct > target) {
                return Optional.of(Recommendation.builder()
                        .type(getType())
                        .title(catName + " spending is " + pct + "% of income")
                        .body("Your " + catName + " spend this month (" + pct + "%) exceeds the recommended " + target + "% of income. Consider reviewing.")
                        .severity(RecommendationSeverity.WARNING)
                        .expiresAt(Instant.now().plus(30, ChronoUnit.DAYS))
                        .build());
            }
        }
        return Optional.empty();
    }
}
