package com.financeassistant.shopping.task;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface HouseholdTaskRepository extends JpaRepository<HouseholdTask, UUID> {
    List<HouseholdTask> findByHouseholdIdOrderByCreatedAtDesc(UUID householdId);
    Optional<HouseholdTask> findByIdAndHouseholdId(UUID id, UUID householdId);
}
