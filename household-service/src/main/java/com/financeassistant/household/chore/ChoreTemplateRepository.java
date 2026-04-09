package com.financeassistant.household.chore;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ChoreTemplateRepository extends JpaRepository<ChoreTemplate, UUID> {

    List<ChoreTemplate> findByHouseholdIdOrderByTitleAsc(UUID householdId);

    Optional<ChoreTemplate> findByIdAndHouseholdId(UUID id, UUID householdId);
}
