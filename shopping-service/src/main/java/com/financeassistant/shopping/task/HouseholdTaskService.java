package com.financeassistant.shopping.task;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.financeassistant.shopping.client.NotificationClient;
import com.financeassistant.shopping.shared.exception.ResourceNotFoundException;
import com.financeassistant.shopping.task.dto.CreateTaskRequest;
import com.financeassistant.shopping.task.dto.TaskResponse;

@Service
@RequiredArgsConstructor
public class HouseholdTaskService {

    private final HouseholdTaskRepository taskRepository;
    private final NotificationClient notificationClient;

    @Transactional
    public TaskResponse create(UUID userId, UUID householdId, CreateTaskRequest request) {
        HouseholdTask task = HouseholdTask.builder()
                .householdId(householdId)
                .title(request.title())
                .description(request.description())
                .assignedToUserId(request.assignedToUserId())
                .dueDate(request.dueDate())
                .createdByUserId(userId)
                .build();
        TaskResponse saved = TaskResponse.from(taskRepository.save(task));

        // Notify the assignee (if assigned to someone other than the creator)
        if (request.assignedToUserId() != null && !request.assignedToUserId().equals(userId)) {
            notificationClient.notify(
                    householdId, List.of(request.assignedToUserId()),
                    "TASK_ASSIGNED",
                    "New task assigned",
                    "You have been assigned: " + request.title());
        }

        return saved;
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> list(UUID householdId) {
        return taskRepository.findByHouseholdIdOrderByCreatedAtDesc(householdId)
                .stream().map(TaskResponse::from).toList();
    }

    @Transactional
    public TaskResponse complete(UUID householdId, UUID taskId, UUID completedByUserId) {
        HouseholdTask task = taskRepository.findByIdAndHouseholdId(taskId, householdId)
                .orElseThrow(() -> new ResourceNotFoundException("Task not found"));
        if (!task.isCompleted()) {
            task.setCompletedAt(Instant.now());
            task.setCompletedByUserId(completedByUserId);
            taskRepository.save(task);
        }
        return TaskResponse.from(task);
    }

    @Transactional
    public void delete(UUID householdId, UUID taskId) {
        HouseholdTask task = taskRepository.findByIdAndHouseholdId(taskId, householdId)
                .orElseThrow(() -> new ResourceNotFoundException("Task not found"));
        taskRepository.delete(task);
    }
}
