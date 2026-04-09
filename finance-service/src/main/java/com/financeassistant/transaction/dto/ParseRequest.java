package com.financeassistant.transaction.dto;

import jakarta.validation.constraints.NotBlank;

public record ParseRequest(
        @NotBlank String input
) {}
