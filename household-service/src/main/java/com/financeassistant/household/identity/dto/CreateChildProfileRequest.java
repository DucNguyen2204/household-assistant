package com.financeassistant.household.identity.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateChildProfileRequest(
        @NotBlank @Size(max = 100) String name,
        LocalDate birthDate,
        String avatarUrl
) {}
