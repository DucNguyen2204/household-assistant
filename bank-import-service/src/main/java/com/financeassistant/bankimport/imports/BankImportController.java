package com.financeassistant.bankimport.imports;

import java.util.List;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.financeassistant.bankimport.imports.dto.StatementImportResponse;
import com.financeassistant.common.model.ApiResponse;

@RestController
@RequestMapping("/api/v1/bank-imports")
@RequiredArgsConstructor
public class BankImportController {

    private final StatementImportService statementImportService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<StatementImportResponse>>> list(
            @RequestHeader("X-User-Id") UUID userId) {
        return ResponseEntity.ok(ApiResponse.success(statementImportService.listForUser(userId)));
    }

    @PostMapping("/trigger")
    public ResponseEntity<ApiResponse<List<StatementImportResponse>>> triggerAll(
            @RequestHeader("X-User-Id") UUID userId) {
        return ResponseEntity.ok(ApiResponse.success(statementImportService.triggerForUser(userId)));
    }

    @PostMapping("/trigger/{configId}")
    public ResponseEntity<ApiResponse<StatementImportResponse>> triggerOne(
            @RequestHeader("X-User-Id") UUID userId,
            @PathVariable UUID configId) {
        return ResponseEntity.ok(ApiResponse.success(statementImportService.triggerForConfig(userId, configId)));
    }
}
