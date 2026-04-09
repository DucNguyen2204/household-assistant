package com.financeassistant.context;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import com.financeassistant.analytics.AnalyticsService;
import com.financeassistant.analytics.dto.MonthlySummaryResponse;
import com.financeassistant.budget.BudgetService;
import com.financeassistant.budget.dto.BudgetStatusResponse;
import com.financeassistant.goal.GoalService;
import com.financeassistant.goal.dto.GoalProgressResponse;

/**
 * Serialises the user's current financial snapshot into a compact text block
 * suitable for injection into an AI system prompt.
 * Used by AiService to give Claude relevant context before each chat message.
 */
@Service
@RequiredArgsConstructor
public class ContextBuilderService {

    private final AnalyticsService analyticsService;
    private final BudgetService budgetService;
    private final GoalService goalService;

    public String buildContext(UUID householdId) {
        LocalDate now = LocalDate.now();
        MonthlySummaryResponse summary = analyticsService.getMonthlySummary(householdId, now.getYear(), now.getMonthValue());
        List<BudgetStatusResponse> budgets = budgetService.getBudgetStatus(householdId);
        List<GoalProgressResponse> goals = goalService.listGoals(householdId);

        StringBuilder sb = new StringBuilder();
        sb.append("# User Financial Snapshot — ").append(now.getMonth()).append(" ").append(now.getYear()).append("\n\n");

        sb.append("## This Month\n");
        sb.append("- Income: ").append(summary.totalIncome()).append(" VND\n");
        sb.append("- Expenses: ").append(summary.totalExpense()).append(" VND\n");
        sb.append("- Net balance: ").append(summary.netBalance()).append(" VND\n");
        sb.append("- Savings rate: ").append(summary.savingsRatePct()).append("%\n\n");

        if (!budgets.isEmpty()) {
            sb.append("## Budgets\n");
            for (BudgetStatusResponse b : budgets) {
                sb.append("- ").append(b.categoryName()).append(": ")
                        .append(b.spentAmount()).append(" / ").append(b.monthlyLimit())
                        .append(" VND (").append(b.spentPercent()).append("%)");
                if (b.alertFired()) sb.append(" ⚠️ over threshold");
                sb.append("\n");
            }
            sb.append("\n");
        }

        if (!goals.isEmpty()) {
            sb.append("## Savings Goals\n");
            for (GoalProgressResponse g : goals) {
                sb.append("- ").append(g.name()).append(": ")
                        .append(g.currentAmount()).append(" / ").append(g.targetAmount())
                        .append(" VND (").append(g.progressPct()).append("%)");
                if (g.targetDate() != null) sb.append(", target: ").append(g.targetDate());
                sb.append("\n");
            }
        }

        return sb.toString();
    }
}
