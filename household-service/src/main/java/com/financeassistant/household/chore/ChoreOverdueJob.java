package com.financeassistant.household.chore;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.financeassistant.household.client.NotificationClient;

/**
 * Runs every morning at 07:00. Finds all incomplete assignments with a due_date
 * before today and notifies the household members who are responsible.
 * Only MEMBER assignees receive a notification (CHILD assignees have no login).
 */
@Component
@RequiredArgsConstructor
public class ChoreOverdueJob {

    private static final Logger log = LoggerFactory.getLogger(ChoreOverdueJob.class);

    private final ChoreAssignmentRepository assignmentRepository;
    private final NotificationClient notificationClient;

    @Scheduled(cron = "0 0 7 * * *")
    public void run() {
        LocalDate today = LocalDate.now();
        List<ChoreAssignment> overdue = assignmentRepository
                .findByCompletedAtIsNullAndDueDateBefore(today);

        if (overdue.isEmpty()) {
            return;
        }

        // Group by household so we send one notification per household member
        Map<UUID, List<ChoreAssignment>> byHousehold = overdue.stream()
                .collect(Collectors.groupingBy(ChoreAssignment::getHouseholdId));

        byHousehold.forEach((householdId, assignments) -> {
            List<UUID> memberAssignees = assignments.stream()
                    .filter(a -> a.getAssigneeType() == AssigneeType.MEMBER)
                    .map(ChoreAssignment::getAssigneeId)
                    .distinct()
                    .toList();

            if (!memberAssignees.isEmpty()) {
                long count = assignments.stream()
                        .filter(a -> a.getAssigneeType() == AssigneeType.MEMBER)
                        .count();
                notificationClient.notify(
                        householdId, memberAssignees,
                        "CHORE_OVERDUE",
                        "Overdue chores",
                        count + " chore(s) are overdue. Please complete them today.");
            }

            log.info("Notified {} members in household {} of {} overdue chore(s)",
                    memberAssignees.size(), householdId, assignments.size());
        });
    }
}
