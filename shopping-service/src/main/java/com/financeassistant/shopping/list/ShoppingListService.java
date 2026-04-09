package com.financeassistant.shopping.list;

import java.util.List;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.financeassistant.shopping.list.dto.AddItemRequest;
import com.financeassistant.shopping.list.dto.CreateListRequest;
import com.financeassistant.shopping.list.dto.ShoppingListResponse;
import com.financeassistant.shopping.shared.exception.ResourceNotFoundException;

@Service
@RequiredArgsConstructor
public class ShoppingListService {

    private final ShoppingListRepository listRepository;
    private final ShoppingItemRepository itemRepository;

    @Transactional
    public ShoppingListResponse createList(UUID userId, UUID householdId, CreateListRequest request) {
        ShoppingList list = ShoppingList.builder()
                .householdId(householdId)
                .name(request.name())
                .createdBy(userId)
                .build();
        return ShoppingListResponse.from(listRepository.save(list));
    }

    @Transactional(readOnly = true)
    public List<ShoppingListResponse> listAll(UUID householdId) {
        return listRepository.findByHouseholdIdOrderByCreatedAtAsc(householdId)
                .stream().map(ShoppingListResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public ShoppingListResponse getWithItems(UUID householdId, UUID listId) {
        ShoppingList list = listRepository.findByIdAndHouseholdId(listId, householdId)
                .orElseThrow(() -> new ResourceNotFoundException("Shopping list not found"));
        List<ShoppingItem> items = itemRepository.findByListIdOrderBySortOrderAsc(listId);
        return ShoppingListResponse.from(list, items);
    }

    @Transactional
    public void deleteList(UUID householdId, UUID listId) {
        ShoppingList list = listRepository.findByIdAndHouseholdId(listId, householdId)
                .orElseThrow(() -> new ResourceNotFoundException("Shopping list not found"));
        listRepository.delete(list);
    }

    @Transactional
    public ShoppingListResponse.ShoppingItemResponse addItem(
            UUID userId, UUID householdId, UUID listId, AddItemRequest request) {
        listRepository.findByIdAndHouseholdId(listId, householdId)
                .orElseThrow(() -> new ResourceNotFoundException("Shopping list not found"));
        ShoppingItem item = ShoppingItem.builder()
                .listId(listId)
                .name(request.name())
                .quantity(request.quantity())
                .unit(request.unit())
                .sortOrder(request.sortOrder())
                .addedBy(userId)
                .build();
        return ShoppingListResponse.ShoppingItemResponse.from(itemRepository.save(item));
    }

    @Transactional
    public ShoppingListResponse.ShoppingItemResponse checkItem(
            UUID householdId, UUID listId, UUID itemId, boolean checked) {
        listRepository.findByIdAndHouseholdId(listId, householdId)
                .orElseThrow(() -> new ResourceNotFoundException("Shopping list not found"));
        ShoppingItem item = itemRepository.findByIdAndListId(itemId, listId)
                .orElseThrow(() -> new ResourceNotFoundException("Item not found"));
        item.setChecked(checked);
        return ShoppingListResponse.ShoppingItemResponse.from(itemRepository.save(item));
    }

    @Transactional
    public void deleteItem(UUID householdId, UUID listId, UUID itemId) {
        listRepository.findByIdAndHouseholdId(listId, householdId)
                .orElseThrow(() -> new ResourceNotFoundException("Shopping list not found"));
        ShoppingItem item = itemRepository.findByIdAndListId(itemId, listId)
                .orElseThrow(() -> new ResourceNotFoundException("Item not found"));
        itemRepository.delete(item);
    }
}
