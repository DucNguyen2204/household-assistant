package com.financeassistant.recommendation;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.financeassistant.user.User;
import com.financeassistant.user.UserRepository;

/**
 * Runs all registered RecommendationRule implementations for a user.
 * Deduplicates by type — skips if an active recommendation of the same type exists.
 * Caps active non-dismissed recommendations at 5 to avoid noise.
 * Rules query household-scoped data but recommendations are tagged per-user.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RecommendationEngine {

    private static final int MAX_ACTIVE_RECOMMENDATIONS = 5;

    private final List<RecommendationRule> rules;
    private final RecommendationRepository recommendationRepository;
    private final UserRepository userRepository;

    @Transactional
    public void generateForUser(UUID userId) {
        User user = userRepository.findById(userId).orElse(null);
        if (user == null) return;

        UUID householdId = user.getHouseholdId();
        if (householdId == null) {
            log.debug("Skipping recommendation generation for user {}: no household", userId);
            return;
        }

        List<Recommendation> active = recommendationRepository.findActiveByUserId(userId, Instant.now());
        if (active.size() >= MAX_ACTIVE_RECOMMENDATIONS) {
            log.debug("Skipping generation for user {}: already has {} active recommendations", userId, active.size());
            return;
        }

        for (RecommendationRule rule : rules) {
            if (recommendationRepository.existsActiveByUserIdAndType(userId, rule.getType(), Instant.now())) {
                continue;
            }

            try {
                Optional<Recommendation> result = rule.evaluate(userId, householdId);
                result.ifPresent(rec -> {
                    rec.setUser(user);
                    recommendationRepository.save(rec);
                    log.debug("Generated recommendation type={} for user={}", rec.getType(), userId);
                });
            } catch (Exception e) {
                log.error("Rule {} failed for user {}: {}", rule.getType(), userId, e.getMessage());
            }
        }
    }

    @Transactional
    public void generateForAllUsers() {
        userRepository.findAll().forEach(user -> generateForUser(user.getId()));
    }
}
