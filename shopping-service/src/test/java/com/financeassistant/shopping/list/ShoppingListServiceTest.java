package com.financeassistant.shopping.list;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.financeassistant.shopping.list.dto.AddItemRequest;
import com.financeassistant.shopping.list.dto.CreateListRequest;
import com.financeassistant.shopping.list.dto.ShoppingListResponse;
import com.financeassistant.shopping.shared.exception.ResourceNotFoundException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ShoppingListServiceTest {

    @Mock ShoppingListRepository listRepository;
    @Mock ShoppingItemRepository itemRepository;

    @InjectMocks ShoppingListService listService;

    @Test
    void createList_savesAndReturns() {
        UUID userId = UUID.randomUUID();
        UUID householdId = UUID.randomUUID();
        when(listRepository.save(any())).thenAnswer(inv -> {
            ShoppingList l = inv.getArgument(0);
            l.setId(UUID.randomUUID());
            return l;
        });

        ShoppingListResponse result = listService.createList(userId, householdId, new CreateListRequest("Weekly Groceries"));

        assertThat(result.name()).isEqualTo("Weekly Groceries");
        verify(listRepository).save(any(ShoppingList.class));
    }

    @Test
    void checkItem_togglingChecked() {
        UUID householdId = UUID.randomUUID();
        UUID listId = UUID.randomUUID();
        UUID itemId = UUID.randomUUID();

        ShoppingList list = ShoppingList.builder().id(listId).householdId(householdId).name("Test").createdBy(UUID.randomUUID()).build();
        ShoppingItem item = ShoppingItem.builder().id(itemId).listId(listId).name("Milk").addedBy(UUID.randomUUID()).build();

        when(listRepository.findByIdAndHouseholdId(listId, householdId)).thenReturn(Optional.of(list));
        when(itemRepository.findByIdAndListId(itemId, listId)).thenReturn(Optional.of(item));
        when(itemRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ShoppingListResponse.ShoppingItemResponse result = listService.checkItem(householdId, listId, itemId, true);

        assertThat(result.checked()).isTrue();
    }

    @Test
    void getWithItems_throwsWhenListNotFound() {
        UUID householdId = UUID.randomUUID();
        UUID listId = UUID.randomUUID();
        when(listRepository.findByIdAndHouseholdId(listId, householdId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> listService.getWithItems(householdId, listId))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void listAll_returnsAllHouseholdLists() {
        UUID householdId = UUID.randomUUID();
        when(listRepository.findByHouseholdIdOrderByCreatedAtAsc(householdId)).thenReturn(List.of());

        List<ShoppingListResponse> result = listService.listAll(householdId);

        assertThat(result).isEmpty();
    }
}
