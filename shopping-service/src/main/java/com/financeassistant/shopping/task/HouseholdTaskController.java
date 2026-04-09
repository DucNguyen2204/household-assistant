package com.financeassistant.shopping.task;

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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.financeassistant.common.model.ApiResponse;
import com.financeassistant.shopping.task.dto.CreateTaskRequest;
import com.financeassistant.shopping.task.dto.TaskResponse;

@RestController
@RequestMapping("/api/v1/tasks")
@RequiredArgsConstructor
public class HouseholdTaskController {

    private final HouseholdTaskService taskService;

    @PostMapping
    public ResponseEntity<ApiResponse<TaskResponse>> create(
            @RequestHeader("X-User-Id") UUID userId,
            @RequestHeader("X-Household-Id") UUID householdId,
            @Valid @RequestBody CreateTaskRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(taskService.create(userId, householdId, request)));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<TaskResponse>>> list(
            @RequestHeader("X-Household-Id") UUID householdId) {
        return ResponseEntity.ok(ApiResponse.success(taskService.list(householdId)));
    }

    @PostMapping("/{id}/complete")
    public ResponseEntity<ApiResponse<TaskResponse>> complete(
            @RequestHeader("X-User-Id") UUID userId,
            @RequestHeader("X-Household-Id") UUID householdId,
            @PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success(taskService.complete(householdId, id, userId)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(
            @RequestHeader("X-Household-Id") UUID householdId,
            @PathVariable UUID id) {
        taskService.delete(householdId, id);
        return ResponseEntity.ok(ApiResponse.success(null));
    }
}
