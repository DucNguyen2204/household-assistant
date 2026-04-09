package com.financeassistant.shopping.task.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import com.financeassistant.shopping.task.HouseholdTask;

public record TaskResponse(
        UUID id,
        UUID householdId,
        String title,
        String description,
        UUID assignedToUserId,
        LocalDate dueDate,
        boolean completed,
        Instant completedAt,
        UUID completedByUserId,
        UUID createdByUserId,
        Instant createdAt
) {
    public static TaskResponse from(HouseholdTask t) {
        return new TaskResponse(
                t.getId(), t.getHouseholdId(), t.getTitle(), t.getDescription(),
                t.getAssignedToUserId(), t.getDueDate(), t.isCompleted(),
                t.getCompletedAt(), t.getCompletedByUserId(),
                t.getCreatedByUserId(), t.getCreatedAt());
    }
}
