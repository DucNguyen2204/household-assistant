package com.financeassistant.shopping.list.dto;

import jakarta.validation.constraints.NotBlank;

public record AddItemRequest(
        @NotBlank String name,
        String quantity,
        String unit,
        int sortOrder
) {}
