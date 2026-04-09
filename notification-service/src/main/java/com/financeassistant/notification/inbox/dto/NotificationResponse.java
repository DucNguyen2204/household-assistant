package com.financeassistant.notification.inbox.dto;

import java.time.Instant;
import java.util.UUID;

import com.financeassistant.notification.inbox.Notification;

public record NotificationResponse(
        UUID id,
        UUID householdId,
        UUID recipientUserId,
        String type,
        String title,
        String body,
        String dataJson,
        boolean read,
        Instant createdAt
) {
    public static NotificationResponse from(Notification n) {
        return new NotificationResponse(
                n.getId(),
                n.getHouseholdId(),
                n.getRecipientUserId(),
                n.getType(),
                n.getTitle(),
                n.getBody(),
                n.getDataJson(),
                n.getReadAt() != null,
                n.getCreatedAt()
        );
    }
}
