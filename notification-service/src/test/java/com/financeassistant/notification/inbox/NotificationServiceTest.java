package com.financeassistant.notification.inbox;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import com.financeassistant.notification.inbox.dto.NotificationResponse;
import com.financeassistant.notification.internal.dto.NotifyRequest;
import com.financeassistant.notification.push.WebPushService;
import com.financeassistant.notification.shared.exception.ResourceNotFoundException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock NotificationRepository notificationRepository;
    @Mock SseEmitterRegistry sseRegistry;
    @Mock WebPushService webPushService;

    @InjectMocks NotificationService service;

    @Test
    void create_savesOneNotificationPerRecipient() {
        UUID householdId = UUID.randomUUID();
        UUID user1 = UUID.randomUUID();
        UUID user2 = UUID.randomUUID();
        NotifyRequest request = new NotifyRequest(
                householdId, List.of(user1, user2),
                "TASK_ASSIGNED", "Task assigned", "You have a new task", null);

        when(notificationRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        List<NotificationResponse> result = service.create(request);

        assertThat(result).hasSize(2);
        verify(notificationRepository, times(2)).save(any(Notification.class));
        verify(sseRegistry, times(2)).send(any(), any());
    }

    @Test
    void markRead_throwsWhenNotificationNotFound() {
        UUID userId = UUID.randomUUID();
        UUID notifId = UUID.randomUUID();
        when(notificationRepository.findByIdAndRecipientUserId(notifId, userId))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.markRead(notifId, userId))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void markRead_setsReadAtWhenUnread() {
        UUID userId = UUID.randomUUID();
        Notification notification = Notification.builder()
                .id(UUID.randomUUID())
                .householdId(UUID.randomUUID())
                .recipientUserId(userId)
                .type("TASK_ASSIGNED")
                .title("Title")
                .body("Body")
                .build();
        when(notificationRepository.findByIdAndRecipientUserId(notification.getId(), userId))
                .thenReturn(Optional.of(notification));
        when(notificationRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        NotificationResponse result = service.markRead(notification.getId(), userId);

        assertThat(result.read()).isTrue();
        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository).save(captor.capture());
        assertThat(captor.getValue().getReadAt()).isNotNull();
    }

    @Test
    void markAllRead_delegatesToRepository() {
        UUID userId = UUID.randomUUID();
        service.markAllRead(userId);
        verify(notificationRepository).markAllReadByUser(userId);
    }

    @Test
    void findForUser_returnsPaginatedResults() {
        UUID userId = UUID.randomUUID();
        Notification n = Notification.builder()
                .id(UUID.randomUUID())
                .householdId(UUID.randomUUID())
                .recipientUserId(userId)
                .type("BILL_DUE")
                .title("Bill due")
                .body("Your bill is due")
                .build();
        PageRequest pageable = PageRequest.of(0, 20);
        when(notificationRepository.findByRecipientUserIdOrderByCreatedAtDesc(userId, pageable))
                .thenReturn(new PageImpl<>(List.of(n)));

        Page<NotificationResponse> page = service.findForUser(userId, pageable);

        assertThat(page.getContent()).hasSize(1);
        assertThat(page.getContent().get(0).type()).isEqualTo("BILL_DUE");
    }
}
