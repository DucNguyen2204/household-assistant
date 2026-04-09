package com.financeassistant.household.identity;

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

import com.financeassistant.common.model.ApiResponse;
import com.financeassistant.household.identity.dto.ChildProfileResponse;
import com.financeassistant.household.identity.dto.CreateChildProfileRequest;
import com.financeassistant.household.identity.dto.UpdateChildProfileRequest;

@RestController
@RequestMapping("/api/v1/household/children")
@RequiredArgsConstructor
public class ChildProfileController {

    private final ChildProfileService childProfileService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<ChildProfileResponse>>> list(
            @RequestHeader("X-Household-Id") UUID householdId) {
        return ResponseEntity.ok(ApiResponse.success(childProfileService.list(householdId)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<ChildProfileResponse>> create(
            @RequestHeader("X-Household-Id") UUID householdId,
            @Valid @RequestBody CreateChildProfileRequest request) {
        ChildProfileResponse response = childProfileService.create(householdId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(response));
    }

    @PutMapping("/{childId}")
    public ResponseEntity<ApiResponse<ChildProfileResponse>> update(
            @RequestHeader("X-Household-Id") UUID householdId,
            @PathVariable UUID childId,
            @Valid @RequestBody UpdateChildProfileRequest request) {
        return ResponseEntity.ok(ApiResponse.success(
                childProfileService.update(householdId, childId, request)));
    }

    @DeleteMapping("/{childId}")
    public ResponseEntity<Void> delete(
            @RequestHeader("X-Household-Id") UUID householdId,
            @PathVariable UUID childId) {
        childProfileService.delete(householdId, childId);
        return ResponseEntity.noContent().build();
    }
}
