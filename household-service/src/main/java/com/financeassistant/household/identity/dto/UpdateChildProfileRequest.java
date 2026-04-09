package com.financeassistant.household.identity.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.Size;

public record UpdateChildProfileRequest(
        @Size(max = 100) String name,
        LocalDate birthDate,
        String avatarUrl
) {}
