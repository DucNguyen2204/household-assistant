package com.financeassistant.recommendation.dto;

import java.time.Instant;
import java.util.UUID;

import com.financeassistant.recommendation.Recommendation;
import com.financeassistant.recommendation.RecommendationSeverity;

public record RecommendationResponse(
        UUID id,
        String type,
        String title,
        String body,
        RecommendationSeverity severity,
        Instant generatedAt,
        Instant expiresAt
) {
    public static RecommendationResponse from(Recommendation r) {
        return new RecommendationResponse(r.getId(), r.getType(), r.getTitle(), r.getBody(),
                r.getSeverity(), r.getGeneratedAt(), r.getExpiresAt());
    }
}
