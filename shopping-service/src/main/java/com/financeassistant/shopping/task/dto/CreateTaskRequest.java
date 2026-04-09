package com.financeassistant.shopping.task.dto;

import java.time.LocalDate;
import java.util.UUID;

import jakarta.validation.constraints.NotBlank;

public record CreateTaskRequest(
        @NotBlank String title,
        String description,
        UUID assignedToUserId,
        LocalDate dueDate
) {}
