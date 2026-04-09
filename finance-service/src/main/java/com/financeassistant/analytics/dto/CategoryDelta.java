package com.financeassistant.analytics.dto;

import java.math.BigDecimal;

public record CategoryDelta(
        String categoryName,
        BigDecimal currentAmount,
        BigDecimal previousAmount,
        BigDecimal delta,
        int deltaPct
) {}
