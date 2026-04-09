package com.financeassistant.shopping.list;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ShoppingListRepository extends JpaRepository<ShoppingList, UUID> {
    List<ShoppingList> findByHouseholdIdOrderByCreatedAtAsc(UUID householdId);
    Optional<ShoppingList> findByIdAndHouseholdId(UUID id, UUID householdId);
}
