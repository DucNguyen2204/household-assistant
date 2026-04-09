package com.financeassistant.recommendation;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.financeassistant.recommendation.dto.RecommendationResponse;
import com.financeassistant.shared.exception.ResourceNotFoundException;
import com.financeassistant.common.model.ApiResponse;

@RestController
@RequestMapping("/api/v1/recommendations")
@RequiredArgsConstructor
public class RecommendationController {

    private final RecommendationRepository recommendationRepository;
    private final RecommendationEngine recommendationEngine;

    @GetMapping
    public ResponseEntity<ApiResponse<List<RecommendationResponse>>> list(
            @RequestHeader("X-User-Id") UUID userId) {
        recommendationEngine.generateForUser(userId);
        List<RecommendationResponse> result = recommendationRepository
                .findActiveByUserId(userId, Instant.now())
                .stream()
                .map(RecommendationResponse::from)
                .toList();
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    @PostMapping("/{id}/dismiss")
    public ResponseEntity<ApiResponse<Void>> dismiss(
            @RequestHeader("X-User-Id") UUID userId,
            @PathVariable UUID id) {
        Recommendation rec = recommendationRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Recommendation not found"));
        rec.setDismissedAt(Instant.now());
        recommendationRepository.save(rec);
        return ResponseEntity.ok(ApiResponse.success(null));
    }

    @GetMapping("/cash-flow")
    public ResponseEntity<ApiResponse<List<RecommendationResponse>>> cashFlow(
            @RequestHeader("X-User-Id") UUID userId) {
        List<RecommendationResponse> result = recommendationRepository
                .findActiveCashFlowByUserId(userId, Instant.now())
                .stream()
                .map(RecommendationResponse::from)
                .toList();
        return ResponseEntity.ok(ApiResponse.success(result));
    }
}
