package com.financeassistant.budget;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface BudgetRepository extends JpaRepository<Budget, UUID> {

    List<Budget> findByHouseholdId(UUID householdId);

    Optional<Budget> findByHouseholdIdAndCategoryId(UUID householdId, UUID categoryId);

    boolean existsByHouseholdIdAndCategoryId(UUID householdId, UUID categoryId);

    boolean existsByIdAndHouseholdId(UUID id, UUID householdId);
}
