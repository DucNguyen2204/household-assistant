package com.financeassistant.transaction.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record ParseResponse(
        BigDecimal amount,
        String description,
        UUID suggestedCategoryId,
        String suggestedCategoryName
) {}
