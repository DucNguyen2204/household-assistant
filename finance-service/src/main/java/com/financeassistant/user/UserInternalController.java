package com.financeassistant.user;

import java.util.UUID;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.financeassistant.shared.exception.ResourceNotFoundException;
import com.financeassistant.user.dto.UpdateUserHouseholdRequest;

/**
 * Internal endpoints called by other services (not exposed through the public gateway).
 * Auth: X-Service-Key header validated against SERVICE_KEY env var.
 */
@RestController
@RequestMapping("/internal/users")
@RequiredArgsConstructor
public class UserInternalController {

    private final UserRepository userRepository;

    @Value("${service.key}")
    private String expectedServiceKey;

    @PatchMapping("/{userId}/household")
    public ResponseEntity<Void> updateHousehold(
            @RequestHeader("X-Service-Key") String serviceKey,
            @PathVariable UUID userId,
            @Valid @RequestBody UpdateUserHouseholdRequest request) {

        if (!expectedServiceKey.equals(serviceKey)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));

        user.setHouseholdId(request.householdId());
        userRepository.save(user);

        return ResponseEntity.noContent().build();
    }
}
