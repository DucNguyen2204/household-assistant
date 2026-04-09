package com.financeassistant.transaction;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.financeassistant.common.model.ApiResponse;
import com.financeassistant.transaction.dto.CreateTransactionRequest;
import com.financeassistant.transaction.dto.ParseRequest;
import com.financeassistant.transaction.dto.ParseResponse;
import com.financeassistant.transaction.dto.QuickEntryRequest;
import com.financeassistant.transaction.dto.TransactionResponse;
import com.financeassistant.transaction.dto.UpdateTransactionRequest;

@RestController
@RequestMapping("/api/v1/transactions")
@RequiredArgsConstructor
public class TransactionController {

    private final TransactionService transactionService;

    @GetMapping
    public ResponseEntity<ApiResponse<Page<TransactionResponse>>> list(
            @RequestHeader("X-Household-Id") UUID householdId,
            @RequestParam(required = false) UUID category,
            @RequestParam(required = false) TransactionType type,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        PageRequest pageable = PageRequest.of(page, size, Sort.by("transactionDate").descending());
        Page<TransactionResponse> result = transactionService.listTransactions(
                householdId, category, type, from, to, search, pageable);
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    @GetMapping("/recurring")
    public ResponseEntity<ApiResponse<List<TransactionResponse>>> listRecurring(
            @RequestHeader("X-Household-Id") UUID householdId) {
        return ResponseEntity.ok(ApiResponse.success(transactionService.listRecurring(householdId)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<TransactionResponse>> create(
            @RequestHeader("X-User-Id") UUID userId,
            @RequestHeader("X-Household-Id") UUID householdId,
            @Valid @RequestBody CreateTransactionRequest request) {
        TransactionResponse response = transactionService.create(userId, householdId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(response));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<TransactionResponse>> update(
            @RequestHeader("X-Household-Id") UUID householdId,
            @PathVariable UUID id,
            @Valid @RequestBody UpdateTransactionRequest request) {
        return ResponseEntity.ok(ApiResponse.success(transactionService.update(householdId, id, request)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(
            @RequestHeader("X-Household-Id") UUID householdId,
            @PathVariable UUID id) {
        transactionService.delete(householdId, id);
        return ResponseEntity.ok(ApiResponse.success(null));
    }

    @PostMapping("/quick")
    public ResponseEntity<ApiResponse<TransactionResponse>> quickEntry(
            @RequestHeader("X-User-Id") UUID userId,
            @RequestHeader("X-Household-Id") UUID householdId,
            @Valid @RequestBody QuickEntryRequest request) {
        TransactionResponse response = transactionService.quickEntry(userId, householdId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(response));
    }

    @PostMapping("/quick/parse")
    public ResponseEntity<ApiResponse<ParseResponse>> parseQuickInput(
            @RequestHeader("X-User-Id") UUID userId,
            @Valid @RequestBody ParseRequest request) {
        return ResponseEntity.ok(ApiResponse.success(transactionService.parseQuickInput(request.input())));
    }
}
