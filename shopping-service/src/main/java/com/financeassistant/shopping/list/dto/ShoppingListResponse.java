package com.financeassistant.shopping.list.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.financeassistant.shopping.list.ShoppingItem;
import com.financeassistant.shopping.list.ShoppingList;

public record ShoppingListResponse(
        UUID id,
        UUID householdId,
        String name,
        UUID createdBy,
        Instant createdAt,
        List<ShoppingItemResponse> items
) {
    public static ShoppingListResponse from(ShoppingList list, List<ShoppingItem> items) {
        return new ShoppingListResponse(
                list.getId(), list.getHouseholdId(), list.getName(),
                list.getCreatedBy(), list.getCreatedAt(),
                items.stream().map(ShoppingItemResponse::from).toList());
    }

    public static ShoppingListResponse from(ShoppingList list) {
        return from(list, List.of());
    }

    public record ShoppingItemResponse(
            UUID id, UUID listId, String name, String quantity,
            String unit, boolean checked, int sortOrder, Instant createdAt) {
        public static ShoppingItemResponse from(ShoppingItem item) {
            return new ShoppingItemResponse(item.getId(), item.getListId(), item.getName(),
                    item.getQuantity(), item.getUnit(), item.isChecked(),
                    item.getSortOrder(), item.getCreatedAt());
        }
    }
}
