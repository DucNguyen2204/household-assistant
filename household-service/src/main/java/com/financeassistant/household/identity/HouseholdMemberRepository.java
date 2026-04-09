package com.financeassistant.household.identity;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface HouseholdMemberRepository extends JpaRepository<HouseholdMember, HouseholdMemberId> {
    boolean existsByUserId(UUID userId);
    List<HouseholdMember> findByHousehold_Id(UUID householdId);
}
