package com.financeassistant.shopping.list;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ShoppingItemRepository extends JpaRepository<ShoppingItem, UUID> {
    List<ShoppingItem> findByListIdOrderBySortOrderAsc(UUID listId);
    Optional<ShoppingItem> findByIdAndListId(UUID id, UUID listId);
}
