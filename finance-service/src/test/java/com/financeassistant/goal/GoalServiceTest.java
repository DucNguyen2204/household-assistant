package com.financeassistant.goal;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.financeassistant.goal.dto.ContributeRequest;
import com.financeassistant.goal.dto.CreateGoalRequest;
import com.financeassistant.goal.dto.GoalProgressResponse;
import com.financeassistant.shared.exception.ResourceNotFoundException;
import com.financeassistant.transaction.TransactionRepository;
import com.financeassistant.user.User;
import com.financeassistant.user.UserRepository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GoalServiceTest {

    @Mock GoalRepository goalRepository;
    @Mock GoalContributionRepository contributionRepository;
    @Mock TransactionRepository transactionRepository;
    @Mock UserRepository userRepository;
    @InjectMocks GoalService goalService;

    private User user(UUID id) { return User.builder().id(id).email("a@b.com").build(); }

    @Test
    void createGoal_savesAndReturnsProgress() {
        UUID userId = UUID.randomUUID();
        UUID householdId = UUID.randomUUID();
        User u = user(userId);
        CreateGoalRequest req = new CreateGoalRequest("Emergency Fund", null, BigDecimal.valueOf(50_000_000), LocalDate.now().plusYears(1));
        Goal saved = Goal.builder().id(UUID.randomUUID()).user(u).householdId(householdId).name("Emergency Fund")
                .targetAmount(BigDecimal.valueOf(50_000_000)).currentAmount(BigDecimal.ZERO)
                .targetDate(req.targetDate()).build();

        when(userRepository.findById(userId)).thenReturn(Optional.of(u));
        when(goalRepository.save(any())).thenReturn(saved);

        GoalProgressResponse result = goalService.createGoal(userId, householdId, req);

        assertThat(result.name()).isEqualTo("Emergency Fund");
        assertThat(result.progressPct()).isEqualTo(0);
    }

    @Test
    void contribute_updatesCurrentAmount() {
        UUID householdId = UUID.randomUUID();
        UUID goalId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        User u = user(userId);
        Goal goal = Goal.builder().id(goalId).user(u).householdId(householdId).name("Vacation")
                .targetAmount(BigDecimal.valueOf(10_000_000))
                .currentAmount(BigDecimal.valueOf(2_000_000))
                .build();

        when(goalRepository.findByIdAndHouseholdId(goalId, householdId)).thenReturn(Optional.of(goal));
        when(goalRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        GoalProgressResponse result = goalService.contribute(householdId, goalId,
                new ContributeRequest(BigDecimal.valueOf(1_000_000), null));

        assertThat(result.currentAmount()).isEqualByComparingTo(BigDecimal.valueOf(3_000_000));
        assertThat(result.progressPct()).isEqualTo(30);
        verify(contributionRepository).save(any());
    }

    @Test
    void deleteGoal_notFound_throwsResourceNotFoundException() {
        UUID householdId = UUID.randomUUID();
        UUID goalId = UUID.randomUUID();
        when(goalRepository.findByIdAndHouseholdId(goalId, householdId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> goalService.deleteGoal(householdId, goalId))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void listGoals_returnsProgressForAll() {
        UUID householdId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        User u = user(userId);
        Goal g = Goal.builder().id(UUID.randomUUID()).user(u).householdId(householdId).name("Car")
                .targetAmount(BigDecimal.valueOf(100_000_000))
                .currentAmount(BigDecimal.valueOf(40_000_000)).build();

        when(goalRepository.findByHouseholdIdOrderByCreatedAtAsc(householdId)).thenReturn(List.of(g));

        List<GoalProgressResponse> result = goalService.listGoals(householdId);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).progressPct()).isEqualTo(40);
    }
}
