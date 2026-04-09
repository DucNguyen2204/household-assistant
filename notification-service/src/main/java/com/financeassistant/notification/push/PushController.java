package com.financeassistant.notification.push;

import java.util.UUID;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.financeassistant.common.model.ApiResponse;
import com.financeassistant.notification.push.dto.SubscribeRequest;

@RestController
@RequestMapping("/api/v1/notifications/push")
@RequiredArgsConstructor
public class PushController {

    private final PushSubscriptionRepository subscriptionRepository;

    @Value("${vapid.public-key:}")
    private String vapidPublicKey;

    @GetMapping("/vapid-public-key")
    public ResponseEntity<ApiResponse<String>> getVapidPublicKey() {
        return ResponseEntity.ok(ApiResponse.success(vapidPublicKey));
    }

    @PostMapping("/subscribe")
    @Transactional
    public ResponseEntity<ApiResponse<Void>> subscribe(
            @RequestHeader("X-User-Id") UUID userId,
            @Valid @RequestBody SubscribeRequest request) {
        subscriptionRepository.findByEndpoint(request.endpoint()).ifPresentOrElse(
                existing -> {
                    existing.setP256dh(request.p256dh());
                    existing.setAuth(request.auth());
                    subscriptionRepository.save(existing);
                },
                () -> subscriptionRepository.save(PushSubscription.builder()
                        .userId(userId)
                        .endpoint(request.endpoint())
                        .p256dh(request.p256dh())
                        .auth(request.auth())
                        .build())
        );
        return ResponseEntity.ok(ApiResponse.success(null));
    }

    @DeleteMapping("/subscribe")
    @Transactional
    public ResponseEntity<ApiResponse<Void>> unsubscribe(
            @RequestHeader("X-User-Id") UUID userId,
            @Valid @RequestBody SubscribeRequest request) {
        subscriptionRepository.deleteByEndpoint(request.endpoint());
        return ResponseEntity.ok(ApiResponse.success(null));
    }
}
