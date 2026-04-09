package com.financeassistant.household.chore.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import com.financeassistant.household.chore.AssigneeType;
import com.financeassistant.household.chore.ChoreAssignment;

public record ChoreAssignmentResponse(
        UUID id,
        UUID householdId,
        UUID templateId,
        String title,
        AssigneeType assigneeType,
        UUID assigneeId,
        LocalDate dueDate,
        int pointsValue,
        boolean completed,
        Instant completedAt,
        UUID completedByUserId,
        Instant createdAt
) {
    public static ChoreAssignmentResponse from(ChoreAssignment a) {
        return new ChoreAssignmentResponse(
                a.getId(), a.getHouseholdId(), a.getTemplateId(), a.getTitle(),
                a.getAssigneeType(), a.getAssigneeId(), a.getDueDate(), a.getPointsValue(),
                a.isCompleted(), a.getCompletedAt(), a.getCompletedByUserId(), a.getCreatedAt());
    }
}
