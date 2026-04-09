package com.financeassistant.bankimport.emailconfig;

import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.financeassistant.bankimport.emailconfig.dto.EmailConfigRequest;
import com.financeassistant.bankimport.emailconfig.dto.EmailConfigResponse;
import com.financeassistant.common.model.ApiResponse;

@RestController
@RequestMapping("/api/v1/email-configs")
@RequiredArgsConstructor
public class EmailConfigController {

    private final EmailConfigService emailConfigService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<EmailConfigResponse>>> list(
            @RequestHeader("X-User-Id") UUID userId) {
        return ResponseEntity.ok(ApiResponse.success(emailConfigService.listForUser(userId)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<EmailConfigResponse>> create(
            @RequestHeader("X-User-Id") UUID userId,
            @Valid @RequestBody EmailConfigRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(emailConfigService.create(userId, request)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<EmailConfigResponse>> update(
            @RequestHeader("X-User-Id") UUID userId,
            @PathVariable UUID id,
            @Valid @RequestBody EmailConfigRequest request) {
        return ResponseEntity.ok(ApiResponse.success(emailConfigService.update(userId, id, request)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(
            @RequestHeader("X-User-Id") UUID userId,
            @PathVariable UUID id) {
        emailConfigService.delete(userId, id);
        return ResponseEntity.ok(ApiResponse.success(null));
    }
}
