package com.financeassistant.analytics.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record CategorySlice(
        UUID categoryId,
        String categoryName,
        BigDecimal amount,
        int pct
) {}
