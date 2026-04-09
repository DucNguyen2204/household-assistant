package com.financeassistant.goal;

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

import com.financeassistant.goal.dto.ContributeRequest;
import com.financeassistant.goal.dto.CreateGoalRequest;
import com.financeassistant.goal.dto.GoalProgressResponse;
import com.financeassistant.goal.dto.UpdateGoalRequest;
import com.financeassistant.common.model.ApiResponse;

@RestController
@RequestMapping("/api/v1/goals")
@RequiredArgsConstructor
public class GoalController {

    private final GoalService goalService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<GoalProgressResponse>>> list(
            @RequestHeader("X-Household-Id") UUID householdId) {
        return ResponseEntity.ok(ApiResponse.success(goalService.listGoals(householdId)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<GoalProgressResponse>> create(
            @RequestHeader("X-User-Id") UUID userId,
            @RequestHeader("X-Household-Id") UUID householdId,
            @Valid @RequestBody CreateGoalRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(goalService.createGoal(userId, householdId, request)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<GoalProgressResponse>> update(
            @RequestHeader("X-Household-Id") UUID householdId,
            @PathVariable UUID id,
            @Valid @RequestBody UpdateGoalRequest request) {
        return ResponseEntity.ok(ApiResponse.success(goalService.updateGoal(householdId, id, request)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(
            @RequestHeader("X-Household-Id") UUID householdId,
            @PathVariable UUID id) {
        goalService.deleteGoal(householdId, id);
        return ResponseEntity.ok(ApiResponse.success(null));
    }

    @PostMapping("/{id}/contribute")
    public ResponseEntity<ApiResponse<GoalProgressResponse>> contribute(
            @RequestHeader("X-Household-Id") UUID householdId,
            @PathVariable UUID id,
            @Valid @RequestBody ContributeRequest request) {
        return ResponseEntity.ok(ApiResponse.success(goalService.contribute(householdId, id, request)));
    }

    @GetMapping("/{id}/plan")
    public ResponseEntity<ApiResponse<GoalProgressResponse>> plan(
            @RequestHeader("X-Household-Id") UUID householdId,
            @PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success(goalService.getGoalPlan(householdId, id)));
    }
}
