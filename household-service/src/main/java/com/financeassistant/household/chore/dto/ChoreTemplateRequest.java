package com.financeassistant.household.chore.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import com.financeassistant.household.chore.ChoreFrequency;

public record ChoreTemplateRequest(
        @NotBlank String title,
        String description,
        @NotNull ChoreFrequency frequency,
        @Min(0) int pointsValue
) {}
