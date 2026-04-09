package com.financeassistant.household.schedule;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.financeassistant.household.client.NotificationClient;

/**
 * Runs hourly. Finds non-recurring events starting in the next 24h and in the next 1h,
 * then notifies all member attendees.
 * Recurring events are not handled here because generating occurrence times from RRULE
 * requires iterating with ical4j — kept as a future enhancement.
 */
@Component
@RequiredArgsConstructor
public class EventReminderJob {

    private static final Logger log = LoggerFactory.getLogger(EventReminderJob.class);

    private final CalendarEventRepository eventRepository;
    private final NotificationClient notificationClient;

    @Scheduled(cron = "0 0 * * * *")
    public void run() {
        Instant now = Instant.now();
        sendReminders(now, 24, "EVENT_REMINDER_24H", "Event in 24 hours");
        sendReminders(now, 1, "EVENT_REMINDER_1H", "Event in 1 hour");
    }

    private void sendReminders(Instant now, int hours, String type, String titlePrefix) {
        Instant windowStart = now.plus(hours - 1L, ChronoUnit.HOURS);
        Instant windowEnd = now.plus(hours, ChronoUnit.HOURS);

        List<CalendarEvent> events = eventRepository.findNonRecurringInWindow(windowStart, windowEnd);

        for (CalendarEvent event : events) {
            List<UUID> recipients = Arrays.asList(event.getAttendeeMemberIds());
            if (recipients.isEmpty()) {
                continue;
            }
            notificationClient.notify(
                    event.getHouseholdId(), recipients,
                    type,
                    titlePrefix + ": " + event.getTitle(),
                    event.getTitle() + " starts at " + event.getStartTime());
            log.debug("Sent {} reminder for event {} to {} attendees",
                    type, event.getId(), recipients.size());
        }
    }
}
