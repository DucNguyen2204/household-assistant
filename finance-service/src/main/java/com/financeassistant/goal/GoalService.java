package com.financeassistant.goal;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.financeassistant.goal.dto.ContributeRequest;
import com.financeassistant.goal.dto.CreateGoalRequest;
import com.financeassistant.goal.dto.GoalProgressResponse;
import com.financeassistant.goal.dto.UpdateGoalRequest;
import com.financeassistant.shared.exception.ResourceNotFoundException;
import com.financeassistant.transaction.Transaction;
import com.financeassistant.transaction.TransactionRepository;
import com.financeassistant.user.User;
import com.financeassistant.user.UserRepository;

@Service
@RequiredArgsConstructor
public class GoalService {

    private final GoalRepository goalRepository;
    private final GoalContributionRepository contributionRepository;
    private final TransactionRepository transactionRepository;
    private final UserRepository userRepository;

    public List<GoalProgressResponse> listGoals(UUID householdId) {
        return goalRepository.findByHouseholdIdOrderByCreatedAtAsc(householdId)
                .stream()
                .map(this::toProgress)
                .toList();
    }

    @Transactional
    public GoalProgressResponse createGoal(UUID userId, UUID householdId, CreateGoalRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        Goal goal = Goal.builder()
                .user(user)
                .householdId(householdId)
                .name(request.name())
                .description(request.description())
                .targetAmount(request.targetAmount())
                .targetDate(request.targetDate())
                .build();
        return toProgress(goalRepository.save(goal));
    }

    @Transactional
    public GoalProgressResponse updateGoal(UUID householdId, UUID goalId, UpdateGoalRequest request) {
        Goal goal = loadGoal(householdId, goalId);
        goal.setName(request.name());
        goal.setDescription(request.description());
        goal.setTargetAmount(request.targetAmount());
        goal.setTargetDate(request.targetDate());
        return toProgress(goalRepository.save(goal));
    }

    @Transactional
    public void deleteGoal(UUID householdId, UUID goalId) {
        loadGoal(householdId, goalId);
        goalRepository.deleteById(goalId);
    }

    @Transactional
    public GoalProgressResponse contribute(UUID householdId, UUID goalId, ContributeRequest request) {
        Goal goal = loadGoal(householdId, goalId);

        Transaction transaction = null;
        if (request.transactionId() != null) {
            transaction = transactionRepository.findByIdAndHouseholdId(request.transactionId(), householdId)
                    .orElseThrow(() -> new ResourceNotFoundException("Transaction not found"));
        }

        GoalContribution contribution = GoalContribution.builder()
                .goal(goal)
                .transaction(transaction)
                .amount(request.amount())
                .build();
        contributionRepository.save(contribution);

        goal.setCurrentAmount(goal.getCurrentAmount().add(request.amount()));
        return toProgress(goalRepository.save(goal));
    }

    public GoalProgressResponse getGoalPlan(UUID householdId, UUID goalId) {
        return toProgress(loadGoal(householdId, goalId));
    }

    // --- helpers ---

    GoalProgressResponse toProgress(Goal goal) {
        BigDecimal remaining = goal.getTargetAmount().subtract(goal.getCurrentAmount()).max(BigDecimal.ZERO);
        BigDecimal monthlyNeeded = BigDecimal.ZERO;
        boolean onTrack = true;

        if (goal.getTargetDate() != null && remaining.compareTo(BigDecimal.ZERO) > 0) {
            long months = ChronoUnit.MONTHS.between(LocalDate.now().withDayOfMonth(1),
                    goal.getTargetDate().withDayOfMonth(1));
            monthlyNeeded = months <= 0 ? remaining
                    : remaining.divide(BigDecimal.valueOf(months), 0, RoundingMode.CEILING);

            onTrack = goal.getCurrentAmount().compareTo(BigDecimal.ZERO) >= 0
                    && months > 0;
        }

        return GoalProgressResponse.from(goal, monthlyNeeded, onTrack);
    }

    private Goal loadGoal(UUID householdId, UUID goalId) {
        return goalRepository.findByIdAndHouseholdId(goalId, householdId)
                .orElseThrow(() -> new ResourceNotFoundException("Goal not found"));
    }
}
