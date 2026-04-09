package com.financeassistant.bankimport.imports;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface StatementImportRepository extends JpaRepository<StatementImport, UUID> {
    List<StatementImport> findByUserIdOrderByImportedAtDesc(UUID userId);
}
