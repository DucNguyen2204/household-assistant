package com.financeassistant.recommendation;

import java.util.Optional;
import java.util.UUID;

/**
 * Each rule evaluates one condition for a household and returns a Recommendation if triggered.
 * Rules must be Spring components — the engine collects all implementations.
 * Recommendations are still attached to a user (the requesting user), but financial data
 * is queried by householdId so both parents see the same insights.
 */
public interface RecommendationRule {

    /** Unique type string used for deduplication (e.g. "HIGH_SPEND_RATIO"). */
    String getType();

    Optional<Recommendation> evaluate(UUID userId, UUID householdId);
}
