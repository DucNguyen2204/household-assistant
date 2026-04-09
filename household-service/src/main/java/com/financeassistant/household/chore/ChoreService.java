package com.financeassistant.household.chore;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.financeassistant.household.chore.dto.ChoreAssignmentResponse;
import com.financeassistant.household.chore.dto.ChoreTemplateRequest;
import com.financeassistant.household.chore.dto.ChoreTemplateResponse;
import com.financeassistant.household.chore.dto.CreateAssignmentRequest;
import com.financeassistant.household.identity.ChildProfileRepository;
import com.financeassistant.household.shared.exception.ResourceNotFoundException;

@Service
@RequiredArgsConstructor
public class ChoreService {

    private final ChoreTemplateRepository templateRepository;
    private final ChoreAssignmentRepository assignmentRepository;
    private final ChildProfileRepository childProfileRepository;

    // --- Templates ---

    @Transactional
    public ChoreTemplateResponse createTemplate(UUID householdId, ChoreTemplateRequest request) {
        ChoreTemplate template = ChoreTemplate.builder()
                .householdId(householdId)
                .title(request.title())
                .description(request.description())
                .frequency(request.frequency())
                .pointsValue(request.pointsValue())
                .build();
        return ChoreTemplateResponse.from(templateRepository.save(template));
    }

    @Transactional(readOnly = true)
    public List<ChoreTemplateResponse> listTemplates(UUID householdId) {
        return templateRepository.findByHouseholdIdOrderByTitleAsc(householdId).stream()
                .map(ChoreTemplateResponse::from).toList();
    }

    @Transactional
    public void deleteTemplate(UUID householdId, UUID templateId) {
        ChoreTemplate template = templateRepository.findByIdAndHouseholdId(templateId, householdId)
                .orElseThrow(() -> new ResourceNotFoundException("Chore template not found"));
        templateRepository.delete(template);
    }

    // --- Assignments ---

    @Transactional
    public ChoreAssignmentResponse createAssignment(UUID householdId, CreateAssignmentRequest request) {
        ChoreAssignment assignment = ChoreAssignment.builder()
                .householdId(householdId)
                .templateId(request.templateId())
                .title(request.title())
                .assigneeType(request.assigneeType())
                .assigneeId(request.assigneeId())
                .dueDate(request.dueDate())
                .pointsValue(request.pointsValue())
                .build();
        return ChoreAssignmentResponse.from(assignmentRepository.save(assignment));
    }

    @Transactional(readOnly = true)
    public List<ChoreAssignmentResponse> listAssignments(UUID householdId, LocalDate date) {
        if (date != null) {
            return assignmentRepository.findByHouseholdIdAndDueDateOrderByDueDateAsc(householdId, date)
                    .stream().map(ChoreAssignmentResponse::from).toList();
        }
        return assignmentRepository.findByHouseholdIdOrderByDueDateAsc(householdId)
                .stream().map(ChoreAssignmentResponse::from).toList();
    }

    /**
     * Mark a chore assignment complete. If the assignee is a CHILD, increments their
     * points_balance by the assignment's pointsValue.
     */
    @Transactional
    public ChoreAssignmentResponse complete(UUID householdId, UUID assignmentId, UUID completedByUserId) {
        ChoreAssignment assignment = assignmentRepository.findByIdAndHouseholdId(assignmentId, householdId)
                .orElseThrow(() -> new ResourceNotFoundException("Chore assignment not found"));

        if (!assignment.isCompleted()) {
            assignment.setCompletedAt(Instant.now());
            assignment.setCompletedByUserId(completedByUserId);
            assignmentRepository.save(assignment);

            if (assignment.getAssigneeType() == AssigneeType.CHILD && assignment.getPointsValue() > 0) {
                childProfileRepository.findById(assignment.getAssigneeId()).ifPresent(child -> {
                    child.setPointsBalance(child.getPointsBalance() + assignment.getPointsValue());
                    childProfileRepository.save(child);
                });
            }
        }

        return ChoreAssignmentResponse.from(assignment);
    }
}
