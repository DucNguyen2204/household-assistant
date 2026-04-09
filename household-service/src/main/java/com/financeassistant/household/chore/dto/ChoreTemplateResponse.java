package com.financeassistant.household.chore.dto;

import java.time.Instant;
import java.util.UUID;

import com.financeassistant.household.chore.ChoreFrequency;
import com.financeassistant.household.chore.ChoreTemplate;

public record ChoreTemplateResponse(
        UUID id,
        UUID householdId,
        String title,
        String description,
        ChoreFrequency frequency,
        int pointsValue,
        Instant createdAt
) {
    public static ChoreTemplateResponse from(ChoreTemplate t) {
        return new ChoreTemplateResponse(
                t.getId(), t.getHouseholdId(), t.getTitle(),
                t.getDescription(), t.getFrequency(), t.getPointsValue(), t.getCreatedAt());
    }
}
