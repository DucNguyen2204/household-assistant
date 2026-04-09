package com.financeassistant.household.chore;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.financeassistant.common.model.ApiResponse;
import com.financeassistant.household.chore.dto.ChoreAssignmentResponse;
import com.financeassistant.household.chore.dto.ChoreTemplateRequest;
import com.financeassistant.household.chore.dto.ChoreTemplateResponse;
import com.financeassistant.household.chore.dto.CreateAssignmentRequest;

@RestController
@RequestMapping("/api/v1/chores")
@RequiredArgsConstructor
public class ChoreController {

    private final ChoreService choreService;

    // --- Templates ---

    @PostMapping("/templates")
    public ResponseEntity<ApiResponse<ChoreTemplateResponse>> createTemplate(
            @RequestHeader("X-Household-Id") UUID householdId,
            @Valid @RequestBody ChoreTemplateRequest request) {
        ChoreTemplateResponse created = choreService.createTemplate(householdId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(created));
    }

    @GetMapping("/templates")
    public ResponseEntity<ApiResponse<List<ChoreTemplateResponse>>> listTemplates(
            @RequestHeader("X-Household-Id") UUID householdId) {
        return ResponseEntity.ok(ApiResponse.success(choreService.listTemplates(householdId)));
    }

    @DeleteMapping("/templates/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteTemplate(
            @RequestHeader("X-Household-Id") UUID householdId,
            @PathVariable UUID id) {
        choreService.deleteTemplate(householdId, id);
        return ResponseEntity.ok(ApiResponse.success(null));
    }

    // --- Assignments ---

    @PostMapping("/assignments")
    public ResponseEntity<ApiResponse<ChoreAssignmentResponse>> createAssignment(
            @RequestHeader("X-Household-Id") UUID householdId,
            @Valid @RequestBody CreateAssignmentRequest request) {
        ChoreAssignmentResponse created = choreService.createAssignment(householdId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(created));
    }

    @GetMapping("/assignments")
    public ResponseEntity<ApiResponse<List<ChoreAssignmentResponse>>> listAssignments(
            @RequestHeader("X-Household-Id") UUID householdId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.ok(ApiResponse.success(choreService.listAssignments(householdId, date)));
    }

    @PostMapping("/assignments/{id}/complete")
    public ResponseEntity<ApiResponse<ChoreAssignmentResponse>> complete(
            @RequestHeader("X-User-Id") UUID userId,
            @RequestHeader("X-Household-Id") UUID householdId,
            @PathVariable UUID id) {
        ChoreAssignmentResponse updated = choreService.complete(householdId, id, userId);
        return ResponseEntity.ok(ApiResponse.success(updated));
    }
}
