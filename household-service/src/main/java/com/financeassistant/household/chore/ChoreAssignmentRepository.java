package com.financeassistant.household.chore;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ChoreAssignmentRepository extends JpaRepository<ChoreAssignment, UUID> {

    List<ChoreAssignment> findByHouseholdIdOrderByDueDateAsc(UUID householdId);

    List<ChoreAssignment> findByHouseholdIdAndDueDateOrderByDueDateAsc(UUID householdId, LocalDate dueDate);

    Optional<ChoreAssignment> findByIdAndHouseholdId(UUID id, UUID householdId);

    // For ChoreOverdueJob: incomplete assignments with due_date before today
    List<ChoreAssignment> findByCompletedAtIsNullAndDueDateBefore(LocalDate cutoff);
}
