package com.financeassistant.household.client;

import java.util.List;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * Calls notification-service /internal/notify to dispatch in-app and push notifications.
 * Failures are logged but never propagate — notification delivery is best-effort.
 */
@Component
public class NotificationClient {

    private static final Logger log = LoggerFactory.getLogger(NotificationClient.class);

    private final RestClient restClient;
    private final String serviceKey;

    public NotificationClient(
            @Value("${services.notification.url}") String notificationServiceUrl,
            @Value("${service.key}") String serviceKey) {
        this.restClient = RestClient.builder()
                .baseUrl(notificationServiceUrl)
                .build();
        this.serviceKey = serviceKey;
    }

    public void notify(UUID householdId, List<UUID> recipientUserIds,
                       String type, String title, String body) {
        try {
            restClient.post()
                    .uri("/internal/notify")
                    .header("X-Service-Key", serviceKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(new NotifyPayload(householdId, recipientUserIds, type, title, body, null))
                    .retrieve()
                    .toBodilessEntity();
        } catch (Exception e) {
            log.warn("Failed to deliver notification (type={}, household={}): {}",
                    type, householdId, e.getMessage());
        }
    }

    private record NotifyPayload(
            UUID householdId,
            List<UUID> recipientUserIds,
            String type,
            String title,
            String body,
            String dataJson
    ) {}
}
