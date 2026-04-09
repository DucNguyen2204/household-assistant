package com.financeassistant.shopping.list;

import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.financeassistant.common.model.ApiResponse;
import com.financeassistant.shopping.list.dto.AddItemRequest;
import com.financeassistant.shopping.list.dto.CreateListRequest;
import com.financeassistant.shopping.list.dto.ShoppingListResponse;

@RestController
@RequestMapping("/api/v1/shopping")
@RequiredArgsConstructor
public class ShoppingListController {

    private final ShoppingListService listService;

    @PostMapping("/lists")
    public ResponseEntity<ApiResponse<ShoppingListResponse>> createList(
            @RequestHeader("X-User-Id") UUID userId,
            @RequestHeader("X-Household-Id") UUID householdId,
            @Valid @RequestBody CreateListRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(listService.createList(userId, householdId, request)));
    }

    @GetMapping("/lists")
    public ResponseEntity<ApiResponse<List<ShoppingListResponse>>> listAll(
            @RequestHeader("X-Household-Id") UUID householdId) {
        return ResponseEntity.ok(ApiResponse.success(listService.listAll(householdId)));
    }

    @GetMapping("/lists/{listId}")
    public ResponseEntity<ApiResponse<ShoppingListResponse>> getWithItems(
            @RequestHeader("X-Household-Id") UUID householdId,
            @PathVariable UUID listId) {
        return ResponseEntity.ok(ApiResponse.success(listService.getWithItems(householdId, listId)));
    }

    @DeleteMapping("/lists/{listId}")
    public ResponseEntity<ApiResponse<Void>> deleteList(
            @RequestHeader("X-Household-Id") UUID householdId,
            @PathVariable UUID listId) {
        listService.deleteList(householdId, listId);
        return ResponseEntity.ok(ApiResponse.success(null));
    }

    @PostMapping("/lists/{listId}/items")
    public ResponseEntity<ApiResponse<ShoppingListResponse.ShoppingItemResponse>> addItem(
            @RequestHeader("X-User-Id") UUID userId,
            @RequestHeader("X-Household-Id") UUID householdId,
            @PathVariable UUID listId,
            @Valid @RequestBody AddItemRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
                ApiResponse.success(listService.addItem(userId, householdId, listId, request)));
    }

    @PatchMapping("/lists/{listId}/items/{itemId}/check")
    public ResponseEntity<ApiResponse<ShoppingListResponse.ShoppingItemResponse>> checkItem(
            @RequestHeader("X-Household-Id") UUID householdId,
            @PathVariable UUID listId,
            @PathVariable UUID itemId,
            @RequestParam boolean checked) {
        return ResponseEntity.ok(ApiResponse.success(
                listService.checkItem(householdId, listId, itemId, checked)));
    }

    @DeleteMapping("/lists/{listId}/items/{itemId}")
    public ResponseEntity<ApiResponse<Void>> deleteItem(
            @RequestHeader("X-Household-Id") UUID householdId,
            @PathVariable UUID listId,
            @PathVariable UUID itemId) {
        listService.deleteItem(householdId, listId, itemId);
        return ResponseEntity.ok(ApiResponse.success(null));
    }
}
