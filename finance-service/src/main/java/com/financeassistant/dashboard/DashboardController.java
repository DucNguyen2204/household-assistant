package com.financeassistant.dashboard;

import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.financeassistant.dashboard.dto.DashboardResponse;
import com.financeassistant.common.model.ApiResponse;

@RestController
@RequestMapping("/api/v1/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;

    @GetMapping
    public ResponseEntity<ApiResponse<DashboardResponse>> dashboard(
            @RequestHeader("X-User-Id") UUID userId,
            @RequestHeader("X-Household-Id") UUID householdId) {
        return ResponseEntity.ok(ApiResponse.success(dashboardService.getDashboard(userId, householdId)));
    }
}
