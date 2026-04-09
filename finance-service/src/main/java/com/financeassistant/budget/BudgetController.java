package com.financeassistant.budget;

import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.financeassistant.budget.dto.BudgetResponse;
import com.financeassistant.budget.dto.BudgetStatusResponse;
import com.financeassistant.budget.dto.CreateBudgetRequest;
import com.financeassistant.budget.dto.UpdateBudgetRequest;
import com.financeassistant.common.model.ApiResponse;

@RestController
@RequestMapping("/api/v1/budgets")
@RequiredArgsConstructor
public class BudgetController {

    private final BudgetService budgetService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<BudgetResponse>>> list(
            @RequestHeader("X-Household-Id") UUID householdId) {
        return ResponseEntity.ok(ApiResponse.success(budgetService.listBudgets(householdId)));
    }

    @GetMapping("/status")
    public ResponseEntity<ApiResponse<List<BudgetStatusResponse>>> status(
            @RequestHeader("X-Household-Id") UUID householdId) {
        return ResponseEntity.ok(ApiResponse.success(budgetService.getBudgetStatus(householdId)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<BudgetResponse>> create(
            @RequestHeader("X-User-Id") UUID userId,
            @RequestHeader("X-Household-Id") UUID householdId,
            @Valid @RequestBody CreateBudgetRequest request) {
        BudgetResponse response = budgetService.createBudget(userId, householdId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(response));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<BudgetResponse>> update(
            @RequestHeader("X-Household-Id") UUID householdId,
            @PathVariable UUID id,
            @Valid @RequestBody UpdateBudgetRequest request) {
        return ResponseEntity.ok(ApiResponse.success(budgetService.updateBudget(householdId, id, request)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(
            @RequestHeader("X-Household-Id") UUID householdId,
            @PathVariable UUID id) {
        budgetService.deleteBudget(householdId, id);
        return ResponseEntity.ok(ApiResponse.success(null));
    }
}
