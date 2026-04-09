package com.financeassistant.bankimport.parser;

import java.math.BigDecimal;
import java.time.LocalDate;

public record RawStatementRow(
        LocalDate date,
        BigDecimal amount,
        String type,         // "INCOME" or "EXPENSE"
        String description,
        String importReference
) {}
