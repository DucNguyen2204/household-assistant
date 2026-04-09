package com.financeassistant.recommendation;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.financeassistant.user.User;
import com.financeassistant.user.UserRepository;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RecommendationEngineTest {

    @Mock RecommendationRepository recommendationRepository;
    @Mock UserRepository userRepository;
    @Mock RecommendationRule mockRule;
    @InjectMocks RecommendationEngine engine;

    private final UUID userId = UUID.randomUUID();
    private final UUID householdId = UUID.randomUUID();

    private User userWithHousehold() {
        return User.builder().id(userId).email("a@b.com").householdId(householdId).build();
    }

    @Test
    void generateForUser_ruleTriggered_savesRecommendation() {
        User user = userWithHousehold();
        Recommendation rec = Recommendation.builder()
                .type("TEST_TYPE").title("T").body("B")
                .severity(RecommendationSeverity.INFO)
                .expiresAt(Instant.now().plusSeconds(3600))
                .build();

        when(recommendationRepository.findActiveByUserId(eq(userId), any())).thenReturn(List.of());
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(mockRule.getType()).thenReturn("TEST_TYPE");
        when(recommendationRepository.existsActiveByUserIdAndType(eq(userId), eq("TEST_TYPE"), any())).thenReturn(false);
        when(mockRule.evaluate(userId, householdId)).thenReturn(Optional.of(rec));

        var engineWithRules = new RecommendationEngine(List.of(mockRule), recommendationRepository, userRepository);
        engineWithRules.generateForUser(userId);

        verify(recommendationRepository).save(any());
    }

    @Test
    void generateForUser_duplicateActive_skipsRule() {
        User user = userWithHousehold();

        when(recommendationRepository.findActiveByUserId(eq(userId), any())).thenReturn(List.of());
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(mockRule.getType()).thenReturn("TEST_TYPE");
        when(recommendationRepository.existsActiveByUserIdAndType(eq(userId), eq("TEST_TYPE"), any())).thenReturn(true);

        var engineWithRules = new RecommendationEngine(List.of(mockRule), recommendationRepository, userRepository);
        engineWithRules.generateForUser(userId);

        verify(mockRule, never()).evaluate(any(), any());
    }

    @Test
    void generateForUser_maxActiveReached_skipsAllRules() {
        User user = userWithHousehold();
        List<Recommendation> fiveActive = List.of(
                new Recommendation(), new Recommendation(), new Recommendation(),
                new Recommendation(), new Recommendation());

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(recommendationRepository.findActiveByUserId(eq(userId), any())).thenReturn(fiveActive);

        var engineWithRules = new RecommendationEngine(List.of(mockRule), recommendationRepository, userRepository);
        engineWithRules.generateForUser(userId);

        verify(mockRule, never()).evaluate(any(), any());
    }
}
