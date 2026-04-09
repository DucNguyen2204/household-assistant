package com.financeassistant.notification.internal;

import java.util.List;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.financeassistant.common.model.ApiResponse;
import com.financeassistant.notification.inbox.NotificationService;
import com.financeassistant.notification.inbox.dto.NotificationResponse;
import com.financeassistant.notification.internal.dto.NotifyRequest;

@RestController
@RequestMapping("/internal")
@RequiredArgsConstructor
public class InternalNotifyController {

    private final NotificationService notificationService;

    @PostMapping("/notify")
    public ResponseEntity<ApiResponse<List<NotificationResponse>>> notify(
            @Valid @RequestBody NotifyRequest request) {
        List<NotificationResponse> created = notificationService.create(request);
        return ResponseEntity.ok(ApiResponse.success(created));
    }
}
