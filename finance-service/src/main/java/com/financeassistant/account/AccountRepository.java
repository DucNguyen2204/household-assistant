package com.financeassistant.account;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AccountRepository extends JpaRepository<Account, UUID> {

    List<Account> findByHouseholdIdOrderByCreatedAtAsc(UUID householdId);

    Optional<Account> findFirstByHouseholdIdOrderByCreatedAtAsc(UUID householdId);

    boolean existsByIdAndHouseholdId(UUID id, UUID householdId);

    @Query("SELECT COALESCE(SUM(a.initialBalance), 0) FROM Account a WHERE a.householdId = :householdId")
    BigDecimal sumInitialBalances(@Param("householdId") UUID householdId);

    // Kept for legacy use (gRPC bank import fallback path)
    Optional<Account> findFirstByUserIdOrderByCreatedAtAsc(UUID userId);
}
