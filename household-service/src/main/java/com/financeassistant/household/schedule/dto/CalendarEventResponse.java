package com.financeassistant.household.schedule.dto;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import com.financeassistant.household.schedule.CalendarEvent;
import com.financeassistant.household.schedule.EventType;

public record CalendarEventResponse(
        UUID id,
        UUID householdId,
        UUID createdByUserId,
        EventType type,
        String title,
        String description,
        Instant startTime,
        Instant endTime,
        boolean allDay,
        String location,
        String rrule,
        List<UUID> attendeeMemberIds,
        List<UUID> attendeeChildIds,
        Instant createdAt
) {
    public static CalendarEventResponse from(CalendarEvent e) {
        return new CalendarEventResponse(
                e.getId(), e.getHouseholdId(), e.getCreatedByUserId(), e.getType(),
                e.getTitle(), e.getDescription(), e.getStartTime(), e.getEndTime(),
                e.isAllDay(), e.getLocation(), e.getRrule(),
                e.getAttendeeMemberIds() != null ? Arrays.asList(e.getAttendeeMemberIds()) : List.of(),
                e.getAttendeeChildIds() != null ? Arrays.asList(e.getAttendeeChildIds()) : List.of(),
                e.getCreatedAt());
    }
}
