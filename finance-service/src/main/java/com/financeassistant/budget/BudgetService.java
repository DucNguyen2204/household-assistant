package com.financeassistant.budget;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.financeassistant.budget.dto.BudgetResponse;
import com.financeassistant.budget.dto.BudgetStatusResponse;
import com.financeassistant.budget.dto.CreateBudgetRequest;
import com.financeassistant.budget.dto.UpdateBudgetRequest;
import com.financeassistant.category.Category;
import com.financeassistant.category.CategoryRepository;
import com.financeassistant.shared.exception.DuplicateResourceException;
import com.financeassistant.shared.exception.ResourceNotFoundException;
import com.financeassistant.user.User;
import com.financeassistant.user.UserRepository;

@Service
@RequiredArgsConstructor
public class BudgetService {

    private final BudgetRepository budgetRepository;
    private final BudgetPeriodRepository budgetPeriodRepository;
    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;

    public List<BudgetResponse> listBudgets(UUID householdId) {
        return budgetRepository.findByHouseholdId(householdId)
                .stream()
                .map(BudgetResponse::from)
                .toList();
    }

    @Transactional
    public BudgetResponse createBudget(UUID userId, UUID householdId, CreateBudgetRequest request) {
        if (budgetRepository.existsByHouseholdIdAndCategoryId(householdId, request.categoryId())) {
            throw new DuplicateResourceException("Budget already exists for this category");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        Category category = categoryRepository.findById(request.categoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));

        Budget budget = Budget.builder()
                .user(user)
                .householdId(householdId)
                .category(category)
                .monthlyLimit(request.monthlyLimit())
                .alertThresholdPct(request.alertThresholdPct() != null ? request.alertThresholdPct() : 80)
                .type(request.type() != null ? request.type() : BudgetType.CAP)
                .build();

        return BudgetResponse.from(budgetRepository.save(budget));
    }

    @Transactional
    public BudgetResponse updateBudget(UUID householdId, UUID budgetId, UpdateBudgetRequest request) {
        Budget budget = loadBudgetForHousehold(budgetId, householdId);

        budget.setMonthlyLimit(request.monthlyLimit());
        if (request.alertThresholdPct() != null) {
            budget.setAlertThresholdPct(request.alertThresholdPct());
        }
        if (request.type() != null) {
            budget.setType(request.type());
        }

        return BudgetResponse.from(budgetRepository.save(budget));
    }

    @Transactional
    public void deleteBudget(UUID householdId, UUID budgetId) {
        loadBudgetForHousehold(budgetId, householdId);
        budgetRepository.deleteById(budgetId);
    }

    public List<BudgetStatusResponse> getBudgetStatus(UUID householdId) {
        LocalDate now = LocalDate.now();
        int year = now.getYear();
        int month = now.getMonthValue();

        return budgetRepository.findByHouseholdId(householdId)
                .stream()
                .map(budget -> buildStatusResponse(budget, householdId, year, month))
                .toList();
    }

    /**
     * Recalculates spent_amount for the budget period matching the given category and date.
     * Creates the period record if it doesn't exist. Called by BudgetSpendListener.
     */
    @Transactional
    public void recalculateSpend(UUID householdId, UUID categoryId, int year, int month) {
        budgetRepository.findByHouseholdIdAndCategoryId(householdId, categoryId).ifPresent(budget -> {
            BigDecimal spent = budgetPeriodRepository
                    .sumExpenseForCategoryAndPeriod(householdId, categoryId, year, month);

            BudgetPeriod period = budgetPeriodRepository
                    .findByBudgetIdAndYearAndMonth(budget.getId(), year, month)
                    .orElseGet(() -> BudgetPeriod.builder().budget(budget).year(year).month(month).build());

            period.setSpentAmount(spent);
            budgetPeriodRepository.save(period);
        });
    }

    // --- private helpers ---

    private BudgetStatusResponse buildStatusResponse(Budget budget, UUID householdId, int year, int month) {
        BigDecimal spent = budgetPeriodRepository
                .findByBudgetIdAndYearAndMonth(budget.getId(), year, month)
                .map(BudgetPeriod::getSpentAmount)
                .orElse(BigDecimal.ZERO);

        int spentPercent = budget.getMonthlyLimit().compareTo(BigDecimal.ZERO) == 0 ? 0
                : spent.multiply(BigDecimal.valueOf(100))
                        .divide(budget.getMonthlyLimit(), 0, RoundingMode.FLOOR)
                        .intValue();

        boolean alertFired = spentPercent >= budget.getAlertThresholdPct();

        return new BudgetStatusResponse(
                budget.getId(),
                budget.getCategory().getId(),
                budget.getCategory().getName(),
                budget.getMonthlyLimit(),
                spent,
                spentPercent,
                budget.getAlertThresholdPct(),
                alertFired,
                budget.getType()
        );
    }

    private Budget loadBudgetForHousehold(UUID budgetId, UUID householdId) {
        return budgetRepository.findById(budgetId)
                .filter(b -> householdId.equals(b.getHouseholdId()))
                .orElseThrow(() -> new ResourceNotFoundException("Budget not found"));
    }
}
