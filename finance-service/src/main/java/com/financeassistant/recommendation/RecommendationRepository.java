package com.financeassistant.recommendation;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RecommendationRepository extends JpaRepository<Recommendation, UUID> {

    @Query("""
            SELECT r FROM Recommendation r
            WHERE r.user.id = :userId
              AND r.dismissedAt IS NULL
              AND r.expiresAt > :now
            ORDER BY
              CASE r.severity WHEN 'ALERT' THEN 0 WHEN 'WARNING' THEN 1 ELSE 2 END,
              r.generatedAt DESC
            """)
    List<Recommendation> findActiveByUserId(@Param("userId") UUID userId, @Param("now") Instant now);

    Optional<Recommendation> findByIdAndUserId(UUID id, UUID userId);

    // Deduplication — check if same type already active for user
    @Query("""
            SELECT COUNT(r) > 0 FROM Recommendation r
            WHERE r.user.id = :userId AND r.type = :type
              AND r.dismissedAt IS NULL AND r.expiresAt > :now
            """)
    boolean existsActiveByUserIdAndType(@Param("userId") UUID userId,
                                        @Param("type") String type,
                                        @Param("now") Instant now);

    // For cash-flow projection (used by CashFlowRiskRule and controller)
    @Query("""
            SELECT r FROM Recommendation r
            WHERE r.user.id = :userId AND r.type = 'CASH_FLOW_RISK'
              AND r.dismissedAt IS NULL AND r.expiresAt > :now
            ORDER BY r.generatedAt DESC
            """)
    List<Recommendation> findActiveCashFlowByUserId(@Param("userId") UUID userId, @Param("now") Instant now);
}
