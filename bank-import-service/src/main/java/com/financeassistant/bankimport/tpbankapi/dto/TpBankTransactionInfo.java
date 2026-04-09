package com.financeassistant.bankimport.tpbankapi.dto;

public record TpBankTransactionInfo(
        String id,
        String arrangementId,
        String reference,
        String description,
        String bookingDate,          // format: yyyyMMdd
        String valueDate,            // format: yyyyMMdd
        String amount,
        String currency,
        String creditDebitIndicator, // "CRDT" = income, "DBIT" = expense
        String runningBalance
) {}
