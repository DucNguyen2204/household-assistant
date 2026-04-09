package com.financeassistant.bankimport.tpbankapi;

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

import com.financeassistant.bankimport.imports.dto.StatementImportResponse;
import com.financeassistant.bankimport.tpbankapi.dto.TpBankApiConfigRequest;
import com.financeassistant.bankimport.tpbankapi.dto.TpBankApiConfigResponse;
import com.financeassistant.common.model.ApiResponse;

@RestController
@RequestMapping("/api/v1/bank-import/tpbank-api")
@RequiredArgsConstructor
public class TpBankApiController {

    private final TpBankApiConfigService configService;
    private final TpBankApiImportService importService;

    @GetMapping("/configs")
    public ResponseEntity<ApiResponse<List<TpBankApiConfigResponse>>> listConfigs(
            @RequestHeader("X-Household-Id") UUID householdId) {
        return ResponseEntity.ok(ApiResponse.success(configService.listForHousehold(householdId)));
    }

    @PostMapping("/configs")
    public ResponseEntity<ApiResponse<TpBankApiConfigResponse>> createConfig(
            @RequestHeader("X-User-Id") UUID userId,
            @RequestHeader("X-Household-Id") UUID householdId,
            @RequestBody @Valid TpBankApiConfigRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(configService.create(userId, householdId, request)));
    }

    @PutMapping("/configs/{id}")
    public ResponseEntity<ApiResponse<TpBankApiConfigResponse>> updateConfig(
            @RequestHeader("X-Household-Id") UUID householdId,
            @PathVariable UUID id,
            @RequestBody @Valid TpBankApiConfigRequest request) {
        importService.evictClient(id);
        return ResponseEntity.ok(ApiResponse.success(configService.update(householdId, id, request)));
    }

    @DeleteMapping("/configs/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteConfig(
            @RequestHeader("X-Household-Id") UUID householdId,
            @PathVariable UUID id) {
        importService.evictClient(id);
        configService.delete(householdId, id);
        return ResponseEntity.ok(ApiResponse.success(null));
    }

    @PostMapping("/configs/{id}/trigger")
    public ResponseEntity<ApiResponse<StatementImportResponse>> triggerOne(
            @RequestHeader("X-User-Id") UUID userId,
            @RequestHeader("X-Household-Id") UUID householdId,
            @PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success(importService.triggerForConfig(userId, householdId, id)));
    }

    @PostMapping("/trigger")
    public ResponseEntity<ApiResponse<List<StatementImportResponse>>> triggerAll(
            @RequestHeader("X-User-Id") UUID userId,
            @RequestHeader("X-Household-Id") UUID householdId) {
        return ResponseEntity.ok(ApiResponse.success(importService.triggerForHousehold(userId, householdId)));
    }
}
