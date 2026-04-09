package com.financeassistant.goal.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import com.financeassistant.goal.Goal;

public record GoalProgressResponse(
        UUID id,
        String name,
        String description,
        BigDecimal targetAmount,
        BigDecimal currentAmount,
        int progressPct,
        BigDecimal remaining,
        LocalDate targetDate,
        BigDecimal monthlyNeeded,
        boolean onTrack
) {
    public static GoalProgressResponse from(Goal goal, BigDecimal monthlyNeeded, boolean onTrack) {
        BigDecimal remaining = goal.getTargetAmount().subtract(goal.getCurrentAmount());
        int pct = goal.getTargetAmount().compareTo(BigDecimal.ZERO) == 0 ? 0
                : goal.getCurrentAmount().multiply(BigDecimal.valueOf(100))
                        .divide(goal.getTargetAmount(), 0, java.math.RoundingMode.FLOOR).intValue();
        return new GoalProgressResponse(
                goal.getId(), goal.getName(), goal.getDescription(),
                goal.getTargetAmount(), goal.getCurrentAmount(),
                Math.min(pct, 100), remaining.max(BigDecimal.ZERO),
                goal.getTargetDate(), monthlyNeeded, onTrack);
    }
}
