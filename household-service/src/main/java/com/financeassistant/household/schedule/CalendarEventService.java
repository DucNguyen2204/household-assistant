package com.financeassistant.household.schedule;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.financeassistant.household.schedule.dto.CalendarEventRequest;
import com.financeassistant.household.schedule.dto.CalendarEventResponse;
import com.financeassistant.household.shared.exception.ResourceNotFoundException;

@Service
@RequiredArgsConstructor
public class CalendarEventService {

    private final CalendarEventRepository eventRepository;

    @Transactional
    public CalendarEventResponse create(UUID userId, UUID householdId, CalendarEventRequest request) {
        UUID[] memberIds = toArray(request.attendeeMemberIds());
        UUID[] childIds = toArray(request.attendeeChildIds());

        CalendarEvent event = CalendarEvent.builder()
                .householdId(householdId)
                .createdByUserId(userId)
                .type(request.type())
                .title(request.title())
                .description(request.description())
                .startTime(request.startTime())
                .endTime(request.endTime())
                .allDay(request.allDay())
                .location(request.location())
                .rrule(request.rrule())
                .attendeeMemberIds(memberIds)
                .attendeeChildIds(childIds)
                .build();
        return CalendarEventResponse.from(eventRepository.save(event));
    }

    @Transactional(readOnly = true)
    public List<CalendarEventResponse> listInWindow(UUID householdId, Instant from, Instant to) {
        return eventRepository.findByHouseholdIdAndWindow(householdId, from, to)
                .stream().map(CalendarEventResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public CalendarEventResponse get(UUID householdId, UUID eventId) {
        return CalendarEventResponse.from(
                eventRepository.findByIdAndHouseholdId(eventId, householdId)
                        .orElseThrow(() -> new ResourceNotFoundException("Event not found")));
    }

    @Transactional
    public CalendarEventResponse update(UUID userId, UUID householdId, UUID eventId,
                                        CalendarEventRequest request) {
        CalendarEvent event = eventRepository.findByIdAndHouseholdId(eventId, householdId)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found"));

        event.setType(request.type());
        event.setTitle(request.title());
        event.setDescription(request.description());
        event.setStartTime(request.startTime());
        event.setEndTime(request.endTime());
        event.setAllDay(request.allDay());
        event.setLocation(request.location());
        event.setRrule(request.rrule());
        event.setAttendeeMemberIds(toArray(request.attendeeMemberIds()));
        event.setAttendeeChildIds(toArray(request.attendeeChildIds()));

        return CalendarEventResponse.from(eventRepository.save(event));
    }

    @Transactional
    public void delete(UUID householdId, UUID eventId) {
        CalendarEvent event = eventRepository.findByIdAndHouseholdId(eventId, householdId)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found"));
        eventRepository.delete(event);
    }

    private UUID[] toArray(List<UUID> list) {
        if (list == null) return new UUID[0];
        return list.toArray(new UUID[0]);
    }
}
