package com.financeassistant.notification.internal.dto;

import java.util.List;
import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

public record NotifyRequest(
        @NotNull UUID householdId,
        @NotEmpty List<UUID> recipientUserIds,
        @NotBlank String type,
        @NotBlank String title,
        @NotBlank String body,
        String dataJson
) {}
