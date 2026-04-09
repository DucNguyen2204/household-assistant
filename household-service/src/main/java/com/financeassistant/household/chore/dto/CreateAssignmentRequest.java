package com.financeassistant.household.chore.dto;

import java.time.LocalDate;
import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import com.financeassistant.household.chore.AssigneeType;

public record CreateAssignmentRequest(
        UUID templateId,         // optional — if set, title/points are copied from template
        @NotBlank String title,
        @NotNull AssigneeType assigneeType,
        @NotNull UUID assigneeId,
        @NotNull LocalDate dueDate,
        int pointsValue
) {}
