package com.financeassistant.transaction.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import com.financeassistant.transaction.Transaction;
import com.financeassistant.transaction.TransactionSource;
import com.financeassistant.transaction.TransactionType;

public record TransactionResponse(
        UUID id,
        UUID accountId,
        String accountName,
        UUID categoryId,
        String categoryName,
        BigDecimal amount,
        TransactionType type,
        String description,
        LocalDate transactionDate,
        boolean recurring,
        String recurrenceRule,
        String[] tags,
        String notes,
        String currency,
        TransactionSource source,
        String importReference,
        Instant createdAt
) {
    public static TransactionResponse from(Transaction t) {
        return new TransactionResponse(
                t.getId(),
                t.getAccount().getId(),
                t.getAccount().getName(),
                t.getCategory() != null ? t.getCategory().getId() : null,
                t.getCategory() != null ? t.getCategory().getName() : null,
                t.getAmount(),
                t.getType(),
                t.getDescription(),
                t.getTransactionDate(),
                t.isRecurring(),
                t.getRecurrenceRule(),
                t.getTags(),
                t.getNotes(),
                t.getCurrency(),
                t.getSource(),
                t.getImportReference(),
                t.getCreatedAt()
        );
    }
}
