package com.financeassistant.household.schedule;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.financeassistant.household.schedule.dto.CalendarEventRequest;
import com.financeassistant.household.schedule.dto.CalendarEventResponse;
import com.financeassistant.household.shared.exception.ResourceNotFoundException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CalendarEventServiceTest {

    @Mock CalendarEventRepository eventRepository;

    @InjectMocks CalendarEventService eventService;

    @Test
    void create_savesAndReturnsEvent() {
        UUID userId = UUID.randomUUID();
        UUID householdId = UUID.randomUUID();
        Instant start = Instant.now().plus(1, ChronoUnit.DAYS);

        CalendarEventRequest request = new CalendarEventRequest(
                EventType.FAMILY, "Family dinner", null, start, null,
                false, null, null, List.of(userId), List.of());

        when(eventRepository.save(any())).thenAnswer(inv -> {
            CalendarEvent e = inv.getArgument(0);
            e.setId(UUID.randomUUID());
            return e;
        });

        CalendarEventResponse result = eventService.create(userId, householdId, request);

        assertThat(result.title()).isEqualTo("Family dinner");
        assertThat(result.type()).isEqualTo(EventType.FAMILY);
        verify(eventRepository).save(any(CalendarEvent.class));
    }

    @Test
    void get_throwsWhenNotFound() {
        UUID householdId = UUID.randomUUID();
        UUID eventId = UUID.randomUUID();
        when(eventRepository.findByIdAndHouseholdId(eventId, householdId))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> eventService.get(householdId, eventId))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void listInWindow_delegatesToRepository() {
        UUID householdId = UUID.randomUUID();
        Instant from = Instant.now();
        Instant to = from.plus(7, ChronoUnit.DAYS);
        when(eventRepository.findByHouseholdIdAndWindow(householdId, from, to))
                .thenReturn(List.of());

        List<CalendarEventResponse> result = eventService.listInWindow(householdId, from, to);

        assertThat(result).isEmpty();
        verify(eventRepository).findByHouseholdIdAndWindow(householdId, from, to);
    }

    @Test
    void delete_removesEvent() {
        UUID householdId = UUID.randomUUID();
        CalendarEvent event = CalendarEvent.builder()
                .id(UUID.randomUUID())
                .householdId(householdId)
                .type(EventType.REMINDER)
                .title("Test")
                .startTime(Instant.now())
                .build();
        when(eventRepository.findByIdAndHouseholdId(event.getId(), householdId))
                .thenReturn(Optional.of(event));

        eventService.delete(householdId, event.getId());

        verify(eventRepository).delete(event);
    }
}
