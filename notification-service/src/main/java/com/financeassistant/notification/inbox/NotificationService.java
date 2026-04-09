package com.financeassistant.notification.inbox;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.financeassistant.notification.inbox.dto.NotificationResponse;
import com.financeassistant.notification.internal.dto.NotifyRequest;
import com.financeassistant.notification.push.WebPushService;
import com.financeassistant.notification.shared.exception.ResourceNotFoundException;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final SseEmitterRegistry sseRegistry;
    private final WebPushService webPushService;

    @Transactional
    public List<NotificationResponse> create(NotifyRequest request) {
        List<Notification> saved = request.recipientUserIds().stream()
                .map(userId -> Notification.builder()
                        .householdId(request.householdId())
                        .recipientUserId(userId)
                        .type(request.type())
                        .title(request.title())
                        .body(request.body())
                        .dataJson(request.dataJson())
                        .build())
                .map(notificationRepository::save)
                .toList();

        List<NotificationResponse> responses = saved.stream()
                .map(NotificationResponse::from)
                .toList();

        // Push to connected SSE clients — outside transaction but in same thread
        responses.forEach(n -> sseRegistry.send(n.recipientUserId(), n));

        // Fire VAPID push async — failures must not roll back the DB save
        sendWebPushAsync(request.recipientUserIds(), request.title(), request.body());

        return responses;
    }

    @Transactional(readOnly = true)
    public Page<NotificationResponse> findForUser(UUID userId, Pageable pageable) {
        return notificationRepository
                .findByRecipientUserIdOrderByCreatedAtDesc(userId, pageable)
                .map(NotificationResponse::from);
    }

    @Transactional(readOnly = true)
    public long countUnread(UUID userId) {
        return notificationRepository.countByRecipientUserIdAndReadAtIsNull(userId);
    }

    @Transactional
    public NotificationResponse markRead(UUID notificationId, UUID userId) {
        Notification notification = notificationRepository
                .findByIdAndRecipientUserId(notificationId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found"));
        if (notification.getReadAt() == null) {
            notification.setReadAt(Instant.now());
            notificationRepository.save(notification);
        }
        return NotificationResponse.from(notification);
    }

    @Transactional
    public void markAllRead(UUID userId) {
        notificationRepository.markAllReadByUser(userId);
    }

    @Async
    public void sendWebPushAsync(List<UUID> userIds, String title, String body) {
        userIds.forEach(userId -> webPushService.sendToUser(userId, title, body));
    }
}
