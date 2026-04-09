package com.financeassistant.analytics;

import java.time.LocalDate;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.financeassistant.analytics.dto.CategoryBreakdownResponse;
import com.financeassistant.analytics.dto.MonthComparisonResponse;
import com.financeassistant.analytics.dto.MonthlySummaryResponse;
import com.financeassistant.analytics.dto.NetWorthResponse;
import com.financeassistant.analytics.dto.SpendingTrendResponse;
import com.financeassistant.common.model.ApiResponse;

@RestController
@RequestMapping("/api/v1/analytics")
@RequiredArgsConstructor
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    @GetMapping("/summary")
    public ResponseEntity<ApiResponse<MonthlySummaryResponse>> summary(
            @RequestHeader("X-Household-Id") UUID householdId,
            @RequestParam(defaultValue = "0") int year,
            @RequestParam(defaultValue = "0") int month) {
        LocalDate now = LocalDate.now();
        int y = year == 0 ? now.getYear() : year;
        int m = month == 0 ? now.getMonthValue() : month;
        return ResponseEntity.ok(ApiResponse.success(analyticsService.getMonthlySummary(householdId, y, m)));
    }

    @GetMapping("/breakdown")
    public ResponseEntity<ApiResponse<CategoryBreakdownResponse>> breakdown(
            @RequestHeader("X-Household-Id") UUID householdId,
            @RequestParam(defaultValue = "0") int year,
            @RequestParam(defaultValue = "0") int month) {
        LocalDate now = LocalDate.now();
        int y = year == 0 ? now.getYear() : year;
        int m = month == 0 ? now.getMonthValue() : month;
        return ResponseEntity.ok(ApiResponse.success(analyticsService.getCategoryBreakdown(householdId, y, m)));
    }

    @GetMapping("/trends")
    public ResponseEntity<ApiResponse<SpendingTrendResponse>> trends(
            @RequestHeader("X-Household-Id") UUID householdId,
            @RequestParam(defaultValue = "6") int months) {
        return ResponseEntity.ok(ApiResponse.success(analyticsService.getSpendingTrend(householdId, months)));
    }

    @GetMapping("/comparison")
    public ResponseEntity<ApiResponse<MonthComparisonResponse>> comparison(
            @RequestHeader("X-Household-Id") UUID householdId,
            @RequestParam(defaultValue = "2") int months) {
        return ResponseEntity.ok(ApiResponse.success(analyticsService.getMonthComparison(householdId, months)));
    }

    @GetMapping("/net-worth")
    public ResponseEntity<ApiResponse<NetWorthResponse>> netWorth(
            @RequestHeader("X-Household-Id") UUID householdId,
            @RequestParam(defaultValue = "12") int months) {
        return ResponseEntity.ok(ApiResponse.success(analyticsService.getNetWorthHistory(householdId, months)));
    }
}
