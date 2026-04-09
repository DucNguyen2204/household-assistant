package com.financeassistant.recommendation.rules;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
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

/** Fires when a category spend this month > 150% of its 3-month average. */
@Component
@RequiredArgsConstructor
public class SpendingSpikeRule implements RecommendationRule {

    private final TransactionRepository transactionRepository;

    @Override
    public String getType() { return "SPENDING_SPIKE"; }

    @Override
    public Optional<Recommendation> evaluate(UUID userId, UUID householdId) {
        LocalDate now = LocalDate.now();
        int year = now.getYear();
        int month = now.getMonthValue();

        Map<String, BigDecimal> currentSpend = toCategoryMap(
                transactionRepository.categoryBreakdownByPeriod(householdId, year, month));

        LocalDate threeMonthsAgo = now.minusMonths(3).withDayOfMonth(1);
        LocalDate lastMonthEnd = now.minusMonths(1).withDayOfMonth(1).minusDays(1);
        Map<String, BigDecimal> historicalSpend = toAverageMap(
                transactionRepository.expenseByCategoryInRange(householdId, threeMonthsAgo, lastMonthEnd), 3);

        for (Map.Entry<String, BigDecimal> entry : currentSpend.entrySet()) {
            String cat = entry.getKey();
            BigDecimal avg = historicalSpend.getOrDefault(cat, BigDecimal.ZERO);
            if (avg.compareTo(BigDecimal.ZERO) == 0) continue;

            BigDecimal threshold = avg.multiply(BigDecimal.valueOf(1.5));
            if (entry.getValue().compareTo(threshold) > 0) {
                int pct = entry.getValue().multiply(BigDecimal.valueOf(100))
                        .divide(avg, 0, RoundingMode.FLOOR).intValue();
                return Optional.of(Recommendation.builder()
                        .type(getType())
                        .title("Spending spike in " + cat)
                        .body(cat + " spending is " + pct + "% of the 3-month average. Check for unusual charges.")
                        .severity(RecommendationSeverity.ALERT)
                        .expiresAt(Instant.now().plus(30, ChronoUnit.DAYS))
                        .build());
            }
        }
        return Optional.empty();
    }

    private Map<String, BigDecimal> toCategoryMap(List<Object[]> rows) {
        Map<String, BigDecimal> map = new HashMap<>();
        for (Object[] row : rows) {
            if ((TransactionType) row[2] == TransactionType.EXPENSE) {
                map.put((String) row[1], (BigDecimal) row[3]);
            }
        }
        return map;
    }

    private Map<String, BigDecimal> toAverageMap(List<Object[]> rows, int divisor) {
        Map<String, BigDecimal> map = new HashMap<>();
        for (Object[] row : rows) {
            BigDecimal avg = ((BigDecimal) row[2]).divide(BigDecimal.valueOf(divisor), 2, RoundingMode.HALF_UP);
            map.put((String) row[1], avg);
        }
        return map;
    }
}
