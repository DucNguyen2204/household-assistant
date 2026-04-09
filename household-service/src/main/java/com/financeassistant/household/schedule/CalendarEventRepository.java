package com.financeassistant.household.schedule;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CalendarEventRepository extends JpaRepository<CalendarEvent, UUID> {

    /** All events for the household in a time window, ordered by start. */
    @Query("SELECT e FROM CalendarEvent e WHERE e.householdId = :householdId " +
           "AND e.startTime >= :from AND e.startTime < :to ORDER BY e.startTime ASC")
    List<CalendarEvent> findByHouseholdIdAndWindow(
            @Param("householdId") UUID householdId,
            @Param("from") Instant from,
            @Param("to") Instant to);

    Optional<CalendarEvent> findByIdAndHouseholdId(UUID id, UUID householdId);

    /** For EventReminderJob: non-recurring events starting in the given window. */
    @Query("SELECT e FROM CalendarEvent e WHERE e.rrule IS NULL " +
           "AND e.startTime >= :from AND e.startTime < :to")
    List<CalendarEvent> findNonRecurringInWindow(
            @Param("from") Instant from,
            @Param("to") Instant to);
}
