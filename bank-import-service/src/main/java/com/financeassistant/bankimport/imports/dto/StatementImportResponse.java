package com.financeassistant.bankimport.imports.dto;

import com.financeassistant.bankimport.imports.ImportSource;
import com.financeassistant.bankimport.imports.ImportStatus;
import com.financeassistant.bankimport.imports.StatementImport;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record StatementImportResponse(
        UUID id,
        String accountNumber,
        LocalDate periodStart,
        LocalDate periodEnd,
        Instant importedAt,
        ImportStatus status,
        ImportSource importSource,
        int transactionCount,
        int importedCount,
        int mergedCount,
        String errorMessage
) {
    public static StatementImportResponse from(StatementImport s) {
        return new StatementImportResponse(
                s.getId(), s.getAccountNumber(), s.getPeriodStart(), s.getPeriodEnd(),
                s.getImportedAt(), s.getStatus(), s.getImportSource(), s.getTransactionCount(),
                s.getImportedCount(), s.getMergedCount(), s.getErrorMessage());
    }
}
