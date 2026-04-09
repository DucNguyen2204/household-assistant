package com.financeassistant.analytics;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import com.financeassistant.account.AccountRepository;
import com.financeassistant.analytics.dto.CategoryBreakdownResponse;
import com.financeassistant.analytics.dto.CategoryDelta;
import com.financeassistant.analytics.dto.CategorySlice;
import com.financeassistant.analytics.dto.MonthComparisonResponse;
import com.financeassistant.analytics.dto.MonthlySummaryResponse;
import com.financeassistant.analytics.dto.NetWorthPoint;
import com.financeassistant.analytics.dto.NetWorthResponse;
import com.financeassistant.analytics.dto.SpendingTrendResponse;
import com.financeassistant.analytics.dto.TrendPoint;
import com.financeassistant.transaction.TransactionRepository;
import com.financeassistant.transaction.TransactionType;

@Service
@RequiredArgsConstructor
public class AnalyticsService {

    private final TransactionRepository transactionRepository;
    private final AccountRepository accountRepository;

    public MonthlySummaryResponse getMonthlySummary(UUID householdId, int year, int month) {
        BigDecimal income = transactionRepository.sumByTypeAndPeriod(householdId, TransactionType.INCOME, year, month);
        BigDecimal expense = transactionRepository.sumByTypeAndPeriod(householdId, TransactionType.EXPENSE, year, month);
        BigDecimal net = income.subtract(expense);
        int savingsRate = income.compareTo(BigDecimal.ZERO) == 0 ? 0
                : net.multiply(BigDecimal.valueOf(100)).divide(income, 0, RoundingMode.FLOOR).intValue();
        return new MonthlySummaryResponse(year, month, income, expense, net, savingsRate);
    }

    public CategoryBreakdownResponse getCategoryBreakdown(UUID householdId, int year, int month) {
        List<Object[]> rows = transactionRepository.categoryBreakdownByPeriod(householdId, year, month);

        Map<String, BigDecimal> incomeMap = new HashMap<>();
        Map<String, BigDecimal> expenseMap = new HashMap<>();
        Map<String, UUID> idMap = new HashMap<>();

        for (Object[] row : rows) {
            UUID catId = (UUID) row[0];
            String catName = (String) row[1];
            TransactionType type = (TransactionType) row[2];
            BigDecimal amount = (BigDecimal) row[3];
            idMap.put(catName, catId);
            if (type == TransactionType.INCOME) incomeMap.merge(catName, amount, BigDecimal::add);
            else expenseMap.merge(catName, amount, BigDecimal::add);
        }

        return new CategoryBreakdownResponse(year, month,
                toSlices(incomeMap, idMap),
                toSlices(expenseMap, idMap));
    }

    public SpendingTrendResponse getSpendingTrend(UUID householdId, int months) {
        LocalDate from = LocalDate.now().minusMonths(months - 1).withDayOfMonth(1);
        List<Object[]> rows = transactionRepository.monthlyTotals(householdId, from);

        Map<String, TrendPoint> byPeriod = new HashMap<>();
        for (Object[] row : rows) {
            int y = ((Number) row[0]).intValue();
            int m = ((Number) row[1]).intValue();
            String key = y + "-" + m;
            TransactionType type = (TransactionType) row[2];
            BigDecimal amount = (BigDecimal) row[3];
            TrendPoint existing = byPeriod.getOrDefault(key, new TrendPoint(y, m, BigDecimal.ZERO, BigDecimal.ZERO));
            byPeriod.put(key, type == TransactionType.INCOME
                    ? new TrendPoint(y, m, existing.income().add(amount), existing.expense())
                    : new TrendPoint(y, m, existing.income(), existing.expense().add(amount)));
        }

        List<TrendPoint> data = new ArrayList<>();
        YearMonth cursor = YearMonth.from(from);
        YearMonth now = YearMonth.now();
        while (!cursor.isAfter(now)) {
            String key = cursor.getYear() + "-" + cursor.getMonthValue();
            data.add(byPeriod.getOrDefault(key, new TrendPoint(cursor.getYear(), cursor.getMonthValue(), BigDecimal.ZERO, BigDecimal.ZERO)));
            cursor = cursor.plusMonths(1);
        }
        return new SpendingTrendResponse(data);
    }

    public MonthComparisonResponse getMonthComparison(UUID householdId, int months) {
        YearMonth current = YearMonth.now();
        YearMonth previous = current.minusMonths(months - 1);

        MonthlySummaryResponse curr = getMonthlySummary(householdId, current.getYear(), current.getMonthValue());
        MonthlySummaryResponse prev = getMonthlySummary(householdId, previous.getYear(), previous.getMonthValue());

        List<CategoryDelta> deltas = buildCategoryDeltas(householdId,
                previous.atDay(1), previous.atEndOfMonth(),
                current.atDay(1), current.atEndOfMonth());

        return new MonthComparisonResponse(curr, prev, deltas);
    }

    public NetWorthResponse getNetWorthHistory(UUID householdId, int months) {
        BigDecimal initialBalances = accountRepository.sumInitialBalances(householdId);
        List<NetWorthPoint> points = new ArrayList<>();

        YearMonth cursor = YearMonth.now().minusMonths(months - 1);
        YearMonth now = YearMonth.now();
        while (!cursor.isAfter(now)) {
            LocalDate endOfMonth = cursor.atEndOfMonth();
            BigDecimal income = transactionRepository.sumByTypeUpTo(householdId, TransactionType.INCOME, endOfMonth);
            BigDecimal expense = transactionRepository.sumByTypeUpTo(householdId, TransactionType.EXPENSE, endOfMonth);
            BigDecimal netWorth = initialBalances.add(income).subtract(expense);
            points.add(new NetWorthPoint(cursor.getYear(), cursor.getMonthValue(), netWorth));
            cursor = cursor.plusMonths(1);
        }

        BigDecimal current = points.isEmpty() ? initialBalances : points.get(points.size() - 1).netWorth();
        return new NetWorthResponse(points, current);
    }

    // --- helpers ---

    private List<CategorySlice> toSlices(Map<String, BigDecimal> amountMap, Map<String, UUID> idMap) {
        BigDecimal total = amountMap.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        return amountMap.entrySet().stream()
                .map(e -> {
                    int pct = total.compareTo(BigDecimal.ZERO) == 0 ? 0
                            : e.getValue().multiply(BigDecimal.valueOf(100)).divide(total, 0, RoundingMode.FLOOR).intValue();
                    return new CategorySlice(idMap.get(e.getKey()), e.getKey(), e.getValue(), pct);
                })
                .sorted((a, b) -> b.amount().compareTo(a.amount()))
                .toList();
    }

    private List<CategoryDelta> buildCategoryDeltas(UUID householdId,
                                                     LocalDate prevFrom, LocalDate prevTo,
                                                     LocalDate currFrom, LocalDate currTo) {
        Map<String, BigDecimal> prev = toNameAmountMap(transactionRepository.expenseByCategoryInRange(householdId, prevFrom, prevTo));
        Map<String, BigDecimal> curr = toNameAmountMap(transactionRepository.expenseByCategoryInRange(householdId, currFrom, currTo));

        Map<String, CategoryDelta> deltaMap = new HashMap<>();
        curr.forEach((name, amount) -> {
            BigDecimal previous = prev.getOrDefault(name, BigDecimal.ZERO);
            BigDecimal delta = amount.subtract(previous);
            int deltaPct = previous.compareTo(BigDecimal.ZERO) == 0 ? 100
                    : delta.multiply(BigDecimal.valueOf(100)).divide(previous, 0, RoundingMode.FLOOR).intValue();
            deltaMap.put(name, new CategoryDelta(name, amount, previous, delta, deltaPct));
        });
        prev.forEach((name, amount) -> deltaMap.putIfAbsent(name,
                new CategoryDelta(name, BigDecimal.ZERO, amount, amount.negate(), -100)));

        return deltaMap.values().stream().sorted((a, b) -> b.currentAmount().compareTo(a.currentAmount())).toList();
    }

    private Map<String, BigDecimal> toNameAmountMap(List<Object[]> rows) {
        Map<String, BigDecimal> map = new HashMap<>();
        for (Object[] row : rows) {
            map.put((String) row[1], (BigDecimal) row[2]);
        }
        return map;
    }
}
