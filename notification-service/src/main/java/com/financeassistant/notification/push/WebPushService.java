package com.financeassistant.notification.push;

import java.util.List;
import java.util.UUID;

import nl.martijndwars.webpush.Notification;
import nl.martijndwars.webpush.PushService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class WebPushService {

    private static final Logger log = LoggerFactory.getLogger(WebPushService.class);

    private final PushSubscriptionRepository subscriptionRepository;
    private final PushService pushService;
    private final boolean vapidConfigured;

    public WebPushService(
            PushSubscriptionRepository subscriptionRepository,
            @Value("${vapid.public-key:}") String vapidPublicKey,
            @Value("${vapid.private-key:}") String vapidPrivateKey,
            @Value("${vapid.subject:mailto:admin@example.com}") String vapidSubject) {
        this.subscriptionRepository = subscriptionRepository;

        if (StringUtils.hasText(vapidPublicKey) && StringUtils.hasText(vapidPrivateKey)) {
            PushService ps;
            try {
                ps = new PushService(vapidPublicKey, vapidPrivateKey, vapidSubject);
            } catch (Exception e) {
                log.warn("VAPID push service init failed — web push disabled: {}", e.getMessage());
                ps = null;
            }
            this.pushService = ps;
            this.vapidConfigured = ps != null;
        } else {
            log.info("VAPID keys not configured — web push disabled");
            this.pushService = null;
            this.vapidConfigured = false;
        }
    }

    public void sendToUser(UUID userId, String title, String body) {
        if (!vapidConfigured) {
            return;
        }
        List<PushSubscription> subscriptions = subscriptionRepository.findByUserId(userId);
        for (PushSubscription sub : subscriptions) {
            sendToSubscription(sub, title, body);
        }
    }

    private void sendToSubscription(PushSubscription sub, String title, String body) {
        try {
            String payload = "{\"title\":\"" + escapeJson(title) + "\",\"body\":\"" + escapeJson(body) + "\"}";
            Notification notification = new Notification(sub.getEndpoint(), sub.getP256dh(), sub.getAuth(), payload);
            pushService.send(notification);
        } catch (Exception e) {
            log.warn("Web push failed for endpoint {}: {}", sub.getEndpoint(), e.getMessage());
            // Stale subscription — 410 Gone means the browser unsubscribed
            if (e.getMessage() != null && e.getMessage().contains("410")) {
                subscriptionRepository.deleteByEndpoint(sub.getEndpoint());
                log.info("Removed stale push subscription: {}", sub.getEndpoint());
            }
        }
    }

    private String escapeJson(String value) {
        if (value == null) return "";
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
