package com.financeassistant.household.identity;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ChildProfileRepository extends JpaRepository<ChildProfile, UUID> {
    List<ChildProfile> findByHousehold_Id(UUID householdId);
    Optional<ChildProfile> findByIdAndHousehold_Id(UUID id, UUID householdId);
}
