package com.financeassistant.bankimport.tpbankapi;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface TpBankApiConfigRepository extends JpaRepository<TpBankApiConfig, UUID> {

    List<TpBankApiConfig> findByHouseholdId(UUID householdId);

    Optional<TpBankApiConfig> findByIdAndHouseholdId(UUID id, UUID householdId);

    List<TpBankApiConfig> findByEnabledTrue();
}
