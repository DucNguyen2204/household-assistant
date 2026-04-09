package com.financeassistant.budget;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.financeassistant.budget.dto.BudgetResponse;
import com.financeassistant.budget.dto.BudgetStatusResponse;
import com.financeassistant.budget.dto.CreateBudgetRequest;
import com.financeassistant.budget.dto.UpdateBudgetRequest;
import com.financeassistant.category.Category;
import com.financeassistant.category.CategoryRepository;
import com.financeassistant.category.CategoryType;
import com.financeassistant.shared.exception.DuplicateResourceException;
import com.financeassistant.shared.exception.ResourceNotFoundException;
import com.financeassistant.user.User;
import com.financeassistant.user.UserRepository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BudgetServiceTest {

    @Mock BudgetRepository budgetRepository;
    @Mock BudgetPeriodRepository budgetPeriodRepository;
    @Mock CategoryRepository categoryRepository;
    @Mock UserRepository userRepository;
    @InjectMocks BudgetService budgetService;

    private User user(UUID id) {
        return User.builder().id(id).email("a@b.com").build();
    }

    private Category category(UUID id) {
        return Category.builder().id(id).name("Food").type(CategoryType.EXPENSE).system(true).build();
    }

    @Test
    void createBudget_savesAndReturns() {
        UUID userId = UUID.randomUUID();
        UUID householdId = UUID.randomUUID();
        UUID catId = UUID.randomUUID();
        User u = user(userId);
        Category cat = category(catId);
        CreateBudgetRequest request = new CreateBudgetRequest(catId, BigDecimal.valueOf(2_000_000), 80, BudgetType.CAP);
        Budget saved = Budget.builder().id(UUID.randomUUID()).user(u).householdId(householdId).category(cat)
                .monthlyLimit(BigDecimal.valueOf(2_000_000)).alertThresholdPct(80).type(BudgetType.CAP).build();

        when(budgetRepository.existsByHouseholdIdAndCategoryId(householdId, catId)).thenReturn(false);
        when(userRepository.findById(userId)).thenReturn(Optional.of(u));
        when(categoryRepository.findById(catId)).thenReturn(Optional.of(cat));
        when(budgetRepository.save(any())).thenReturn(saved);

        BudgetResponse response = budgetService.createBudget(userId, householdId, request);

        assertThat(response.monthlyLimit()).isEqualByComparingTo(BigDecimal.valueOf(2_000_000));
        assertThat(response.categoryName()).isEqualTo("Food");
    }

    @Test
    void createBudget_duplicate_throwsDuplicateResourceException() {
        UUID userId = UUID.randomUUID();
        UUID householdId = UUID.randomUUID();
        UUID catId = UUID.randomUUID();
        when(budgetRepository.existsByHouseholdIdAndCategoryId(householdId, catId)).thenReturn(true);

        assertThatThrownBy(() -> budgetService.createBudget(userId, householdId,
                new CreateBudgetRequest(catId, BigDecimal.ONE, null, null)))
                .isInstanceOf(DuplicateResourceException.class);
    }

    @Test
    void updateBudget_wrongHousehold_throwsResourceNotFoundException() {
        UUID householdId = UUID.randomUUID();
        UUID otherHouseholdId = UUID.randomUUID();
        UUID budgetId = UUID.randomUUID();
        Budget budget = Budget.builder().id(budgetId).householdId(otherHouseholdId).build();
        when(budgetRepository.findById(budgetId)).thenReturn(Optional.of(budget));

        assertThatThrownBy(() -> budgetService.updateBudget(householdId, budgetId,
                new UpdateBudgetRequest(BigDecimal.ONE, null, null)))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void deleteBudget_owned_deletesSuccessfully() {
        UUID householdId = UUID.randomUUID();
        UUID budgetId = UUID.randomUUID();
        Budget budget = Budget.builder().id(budgetId).householdId(householdId).build();
        when(budgetRepository.findById(budgetId)).thenReturn(Optional.of(budget));

        budgetService.deleteBudget(householdId, budgetId);

        verify(budgetRepository).deleteById(budgetId);
    }

    @Test
    void getBudgetStatus_belowThreshold_alertFiredFalse() {
        UUID householdId = UUID.randomUUID();
        UUID catId = UUID.randomUUID();
        UUID budgetId = UUID.randomUUID();
        Category cat = category(catId);
        Budget budget = Budget.builder().id(budgetId).householdId(householdId).category(cat)
                .monthlyLimit(BigDecimal.valueOf(1_000_000)).alertThresholdPct(80).type(BudgetType.CAP).build();
        BudgetPeriod period = BudgetPeriod.builder().budget(budget).year(2026).month(3)
                .spentAmount(BigDecimal.valueOf(500_000)).build();

        when(budgetRepository.findByHouseholdId(householdId)).thenReturn(List.of(budget));
        when(budgetPeriodRepository.findByBudgetIdAndYearAndMonth(any(), any(int.class), any(int.class)))
                .thenReturn(Optional.of(period));

        List<BudgetStatusResponse> status = budgetService.getBudgetStatus(householdId);

        assertThat(status).hasSize(1);
        assertThat(status.get(0).spentPercent()).isEqualTo(50);
        assertThat(status.get(0).alertFired()).isFalse();
    }

    @Test
    void getBudgetStatus_atThreshold_alertFiredTrue() {
        UUID householdId = UUID.randomUUID();
        UUID catId = UUID.randomUUID();
        UUID budgetId = UUID.randomUUID();
        Category cat = category(catId);
        Budget budget = Budget.builder().id(budgetId).householdId(householdId).category(cat)
                .monthlyLimit(BigDecimal.valueOf(1_000_000)).alertThresholdPct(80).type(BudgetType.CAP).build();
        BudgetPeriod period = BudgetPeriod.builder().budget(budget).year(2026).month(3)
                .spentAmount(BigDecimal.valueOf(850_000)).build();

        when(budgetRepository.findByHouseholdId(householdId)).thenReturn(List.of(budget));
        when(budgetPeriodRepository.findByBudgetIdAndYearAndMonth(any(), any(int.class), any(int.class)))
                .thenReturn(Optional.of(period));

        List<BudgetStatusResponse> status = budgetService.getBudgetStatus(householdId);

        assertThat(status.get(0).spentPercent()).isEqualTo(85);
        assertThat(status.get(0).alertFired()).isTrue();
    }

    @Test
    void recalculateSpend_noBudgetForCategory_skips() {
        UUID householdId = UUID.randomUUID();
        UUID catId = UUID.randomUUID();
        when(budgetRepository.findByHouseholdIdAndCategoryId(householdId, catId)).thenReturn(Optional.empty());

        // should not throw
        budgetService.recalculateSpend(householdId, catId, 2026, 3);

        verify(budgetPeriodRepository, org.mockito.Mockito.never()).save(any());
    }

    @Test
    void deleteBudget_notFound_throwsResourceNotFoundException() {
        UUID householdId = UUID.randomUUID();
        UUID budgetId = UUID.randomUUID();
        when(budgetRepository.findById(budgetId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> budgetService.deleteBudget(householdId, budgetId))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
