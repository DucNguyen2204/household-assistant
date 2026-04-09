package com.financeassistant.shopping.task;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.financeassistant.shopping.client.NotificationClient;
import com.financeassistant.shopping.shared.exception.ResourceNotFoundException;
import com.financeassistant.shopping.task.dto.CreateTaskRequest;
import com.financeassistant.shopping.task.dto.TaskResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HouseholdTaskServiceTest {

    @Mock HouseholdTaskRepository taskRepository;
    @Mock NotificationClient notificationClient;

    @InjectMocks HouseholdTaskService taskService;

    @Test
    void create_notifiesAssigneeWhenDifferentFromCreator() {
        UUID creatorId = UUID.randomUUID();
        UUID assigneeId = UUID.randomUUID();
        UUID householdId = UUID.randomUUID();

        CreateTaskRequest request = new CreateTaskRequest("Fix sink", null, assigneeId, null);
        when(taskRepository.save(any())).thenAnswer(inv -> {
            HouseholdTask t = inv.getArgument(0);
            t.setId(UUID.randomUUID());
            return t;
        });

        taskService.create(creatorId, householdId, request);

        verify(notificationClient).notify(any(), any(), any(), any(), any());
    }

    @Test
    void create_doesNotNotifyWhenAssignedToSelf() {
        UUID userId = UUID.randomUUID();
        UUID householdId = UUID.randomUUID();

        CreateTaskRequest request = new CreateTaskRequest("Self task", null, userId, null);
        when(taskRepository.save(any())).thenAnswer(inv -> {
            HouseholdTask t = inv.getArgument(0);
            t.setId(UUID.randomUUID());
            return t;
        });

        taskService.create(userId, householdId, request);

        verify(notificationClient, never()).notify(any(), any(), any(), any(), any());
    }

    @Test
    void complete_setsCompletedAt() {
        UUID householdId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        HouseholdTask task = HouseholdTask.builder()
                .id(UUID.randomUUID())
                .householdId(householdId)
                .title("Fix sink")
                .createdByUserId(userId)
                .build();

        when(taskRepository.findByIdAndHouseholdId(task.getId(), householdId))
                .thenReturn(Optional.of(task));
        when(taskRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        TaskResponse result = taskService.complete(householdId, task.getId(), userId);

        assertThat(result.completed()).isTrue();
    }

    @Test
    void complete_throwsWhenTaskNotFound() {
        UUID householdId = UUID.randomUUID();
        UUID taskId = UUID.randomUUID();
        when(taskRepository.findByIdAndHouseholdId(taskId, householdId))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> taskService.complete(householdId, taskId, UUID.randomUUID()))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
