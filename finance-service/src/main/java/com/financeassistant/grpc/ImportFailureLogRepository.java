package com.financeassistant.grpc;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ImportFailureLogRepository extends JpaRepository<ImportFailureLog, UUID> {
    List<ImportFailureLog> findByUserIdOrderByFailedAtDesc(UUID userId);
}
