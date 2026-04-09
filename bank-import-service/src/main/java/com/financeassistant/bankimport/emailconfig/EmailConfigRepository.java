package com.financeassistant.bankimport.emailconfig;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface EmailConfigRepository extends JpaRepository<EmailConfig, UUID> {
    List<EmailConfig> findByUserId(UUID userId);
    List<EmailConfig> findByEnabledTrue();
    Optional<EmailConfig> findByIdAndUserId(UUID id, UUID userId);
}
