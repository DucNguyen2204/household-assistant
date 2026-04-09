package com.financeassistant.household.identity;

import java.util.Map;
import java.util.UUID;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.financeassistant.common.model.ApiResponse;
import com.financeassistant.household.identity.dto.CreateHouseholdRequest;
import com.financeassistant.household.identity.dto.HouseholdResponse;

@RestController
@RequestMapping("/api/v1/household")
@RequiredArgsConstructor
public class HouseholdController {

    private final HouseholdService householdService;

    /**
     * Create a new household. Caller must not already belong to one.
     * X-Household-Id will be absent (user has no household yet — that's expected).
     */
    @PostMapping
    public ResponseEntity<ApiResponse<HouseholdResponse>> create(
            @RequestHeader("X-User-Id") UUID userId,
            @RequestHeader(value = "X-User-Display-Name", defaultValue = "Member") String displayName,
            @Valid @RequestBody CreateHouseholdRequest request) {
        HouseholdResponse response = householdService.create(userId, displayName, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(response));
    }

    /** Get the current user's household. Requires X-Household-Id (set after login post-join). */
    @GetMapping
    public ResponseEntity<ApiResponse<HouseholdResponse>> get(
            @RequestHeader("X-Household-Id") UUID householdId) {
        return ResponseEntity.ok(ApiResponse.success(householdService.get(householdId)));
    }

    /** Generate a new invite code, invalidating the previous one. */
    @PostMapping("/invite")
    public ResponseEntity<ApiResponse<Map<String, String>>> refreshInviteCode(
            @RequestHeader("X-Household-Id") UUID householdId) {
        String code = householdService.refreshInviteCode(householdId);
        return ResponseEntity.ok(ApiResponse.success(Map.of("inviteCode", code)));
    }

    /**
     * Join a household by invite code. Caller must not already belong to one.
     * After a successful join, the client must re-login to get a JWT with householdId.
     */
    @PostMapping("/join/{code}")
    public ResponseEntity<ApiResponse<HouseholdResponse>> join(
            @RequestHeader("X-User-Id") UUID userId,
            @RequestHeader(value = "X-User-Display-Name", defaultValue = "Member") String displayName,
            @PathVariable String code) {
        HouseholdResponse response = householdService.join(userId, displayName, code);
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}
