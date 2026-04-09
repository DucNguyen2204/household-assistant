package com.financeassistant.goal.dto;

import java.math.BigDecimal;
import java.util.UUID;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

public record ContributeRequest(
        @NotNull @DecimalMin("0.01") BigDecimal amount,
        UUID transactionId // optional — link to an existing transaction
) {}
