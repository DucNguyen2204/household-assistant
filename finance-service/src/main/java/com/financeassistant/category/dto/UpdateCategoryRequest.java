package com.financeassistant.category.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import com.financeassistant.category.CategoryType;

public record UpdateCategoryRequest(
        @NotBlank @Size(max = 100) String name,
        @NotNull CategoryType type,
        @Pattern(regexp = "^#[0-9A-Fa-f]{6}$") String color,
        @Size(max = 50) String icon
) {}
