package com.financeassistant.category.dto;

import java.util.UUID;

import com.financeassistant.category.Category;
import com.financeassistant.category.CategoryType;

public record CategoryResponse(
        UUID id,
        String name,
        CategoryType type,
        String color,
        String icon,
        boolean system
) {
    public static CategoryResponse from(Category category) {
        return new CategoryResponse(
                category.getId(),
                category.getName(),
                category.getType(),
                category.getColor(),
                category.getIcon(),
                category.isSystem()
        );
    }
}
