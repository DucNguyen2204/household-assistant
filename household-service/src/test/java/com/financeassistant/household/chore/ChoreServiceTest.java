package com.financeassistant.household.chore;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.financeassistant.household.chore.dto.ChoreAssignmentResponse;
import com.financeassistant.household.chore.dto.ChoreTemplateRequest;
import com.financeassistant.household.chore.dto.ChoreTemplateResponse;
import com.financeassistant.household.chore.dto.CreateAssignmentRequest;
import com.financeassistant.household.identity.ChildProfile;
import com.financeassistant.household.identity.ChildProfileRepository;
import com.financeassistant.household.shared.exception.ResourceNotFoundException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ChoreServiceTest {

    @Mock ChoreTemplateRepository templateRepository;
    @Mock ChoreAssignmentRepository assignmentRepository;
    @Mock ChildProfileRepository childProfileRepository;

    @InjectMocks ChoreService choreService;

    @Test
    void createTemplate_savesAndReturns() {
        UUID householdId = UUID.randomUUID();
        ChoreTemplateRequest request = new ChoreTemplateRequest("Vacuum", null, ChoreFrequency.WEEKLY, 5);
        when(templateRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ChoreTemplateResponse result = choreService.createTemplate(householdId, request);

        assertThat(result.title()).isEqualTo("Vacuum");
        assertThat(result.pointsValue()).isEqualTo(5);
        verify(templateRepository).save(any(ChoreTemplate.class));
    }

    @Test
    void complete_setsCompletedAtAndIncrementsChildPoints() {
        UUID householdId = UUID.randomUUID();
        UUID childId = UUID.randomUUID();
        UUID completedBy = UUID.randomUUID();

        ChoreAssignment assignment = ChoreAssignment.builder()
                .id(UUID.randomUUID())
                .householdId(householdId)
                .title("Clean room")
                .assigneeType(AssigneeType.CHILD)
                .assigneeId(childId)
                .dueDate(LocalDate.now())
                .pointsValue(10)
                .build();

        // ChildProfile uses Household relationship — create without householdId field
        ChildProfile child = new ChildProfile();
        child.setId(childId);
        child.setName("Alice");
        child.setPointsBalance(5);

        when(assignmentRepository.findByIdAndHouseholdId(assignment.getId(), householdId))
                .thenReturn(Optional.of(assignment));
        when(childProfileRepository.findById(childId)).thenReturn(Optional.of(child));
        when(assignmentRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(childProfileRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ChoreAssignmentResponse result = choreService.complete(householdId, assignment.getId(), completedBy);

        assertThat(result.completed()).isTrue();
        ArgumentCaptor<ChildProfile> captor = ArgumentCaptor.forClass(ChildProfile.class);
        verify(childProfileRepository).save(captor.capture());
        assertThat(captor.getValue().getPointsBalance()).isEqualTo(15);
    }

    @Test
    void complete_memberAssignee_doesNotTouchChildPoints() {
        UUID householdId = UUID.randomUUID();
        UUID memberId = UUID.randomUUID();

        ChoreAssignment assignment = ChoreAssignment.builder()
                .id(UUID.randomUUID())
                .householdId(householdId)
                .title("Cook dinner")
                .assigneeType(AssigneeType.MEMBER)
                .assigneeId(memberId)
                .dueDate(LocalDate.now())
                .pointsValue(0)
                .build();

        when(assignmentRepository.findByIdAndHouseholdId(assignment.getId(), householdId))
                .thenReturn(Optional.of(assignment));
        when(assignmentRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        choreService.complete(householdId, assignment.getId(), memberId);

        // MEMBER assignees never touch child points
        verify(childProfileRepository, never()).findById(any());
    }

    @Test
    void complete_throwsWhenAssignmentNotFound() {
        UUID householdId = UUID.randomUUID();
        UUID id = UUID.randomUUID();
        when(assignmentRepository.findByIdAndHouseholdId(id, householdId))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> choreService.complete(householdId, id, UUID.randomUUID()))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
