package com.financeassistant.household.schedule.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import com.financeassistant.household.schedule.EventType;

public record CalendarEventRequest(
        @NotNull EventType type,
        @NotBlank String title,
        String description,
        @NotNull Instant startTime,
        Instant endTime,
        boolean allDay,
        String location,
        String rrule,
        List<UUID> attendeeMemberIds,
        List<UUID> attendeeChildIds
) {}
