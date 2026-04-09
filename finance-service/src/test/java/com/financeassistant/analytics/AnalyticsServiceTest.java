package com.financeassistant.analytics;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.financeassistant.account.AccountRepository;
import com.financeassistant.analytics.dto.MonthlySummaryResponse;
import com.financeassistant.analytics.dto.SpendingTrendResponse;
import com.financeassistant.transaction.TransactionRepository;
import com.financeassistant.transaction.TransactionType;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AnalyticsServiceTest {

    @Mock TransactionRepository transactionRepository;
    @Mock AccountRepository accountRepository;
    @InjectMocks AnalyticsService analyticsService;

    @Test
    void getMonthlySummary_computesSavingsRate() {
        UUID userId = UUID.randomUUID();
        when(transactionRepository.sumByTypeAndPeriod(userId, TransactionType.INCOME, 2026, 3))
                .thenReturn(BigDecimal.valueOf(10_000_000));
        when(transactionRepository.sumByTypeAndPeriod(userId, TransactionType.EXPENSE, 2026, 3))
                .thenReturn(BigDecimal.valueOf(7_000_000));

        MonthlySummaryResponse result = analyticsService.getMonthlySummary(userId, 2026, 3);

        assertThat(result.totalIncome()).isEqualByComparingTo(BigDecimal.valueOf(10_000_000));
        assertThat(result.totalExpense()).isEqualByComparingTo(BigDecimal.valueOf(7_000_000));
        assertThat(result.netBalance()).isEqualByComparingTo(BigDecimal.valueOf(3_000_000));
        assertThat(result.savingsRatePct()).isEqualTo(30);
    }

    @Test
    void getMonthlySummary_zeroIncome_savingsRateZero() {
        UUID userId = UUID.randomUUID();
        when(transactionRepository.sumByTypeAndPeriod(userId, TransactionType.INCOME, 2026, 3))
                .thenReturn(BigDecimal.ZERO);
        when(transactionRepository.sumByTypeAndPeriod(userId, TransactionType.EXPENSE, 2026, 3))
                .thenReturn(BigDecimal.valueOf(500_000));

        MonthlySummaryResponse result = analyticsService.getMonthlySummary(userId, 2026, 3);

        assertThat(result.savingsRatePct()).isEqualTo(0);
    }

    @Test
    void getSpendingTrend_fillsEmptyMonths() {
        UUID userId = UUID.randomUUID();
        when(transactionRepository.monthlyTotals(eq(userId), any())).thenReturn(List.of());

        SpendingTrendResponse result = analyticsService.getSpendingTrend(userId, 3);

        assertThat(result.data()).hasSize(3);
        result.data().forEach(p -> {
            assertThat(p.income()).isEqualByComparingTo(BigDecimal.ZERO);
            assertThat(p.expense()).isEqualByComparingTo(BigDecimal.ZERO);
        });
    }

    @Test
    void getCategoryBreakdown_emptyReturnsEmptyLists() {
        UUID userId = UUID.randomUUID();
        when(transactionRepository.categoryBreakdownByPeriod(userId, 2026, 3)).thenReturn(List.of());

        var result = analyticsService.getCategoryBreakdown(userId, 2026, 3);

        assertThat(result.income()).isEmpty();
        assertThat(result.expense()).isEmpty();
    }

    @Test
    void getNetWorthHistory_usesInitialBalancePlusLedger() {
        UUID userId = UUID.randomUUID();
        when(accountRepository.sumInitialBalances(userId)).thenReturn(BigDecimal.valueOf(5_000_000));
        when(transactionRepository.sumByTypeUpTo(eq(userId), eq(TransactionType.INCOME), any()))
                .thenReturn(BigDecimal.valueOf(2_000_000));
        when(transactionRepository.sumByTypeUpTo(eq(userId), eq(TransactionType.EXPENSE), any()))
                .thenReturn(BigDecimal.valueOf(1_000_000));

        var result = analyticsService.getNetWorthHistory(userId, 1);

        assertThat(result.currentNetWorth()).isEqualByComparingTo(BigDecimal.valueOf(6_000_000));
    }
}
