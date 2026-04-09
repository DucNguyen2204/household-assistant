package com.financeassistant.budget;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import com.financeassistant.transaction.event.TransactionChangedEvent;

/**
 * Listens for transaction mutations and recalculates the matching budget period spend.
 * Skips events where categoryId is null (uncategorised transactions don't affect budgets).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BudgetSpendListener {

    private final BudgetService budgetService;

    @EventListener
    public void onTransactionChanged(TransactionChangedEvent event) {
        if (event.categoryId() == null) {
            return;
        }
        log.debug("Recalculating budget spend for household={} category={} period={}/{}",
                event.householdId(), event.categoryId(), event.year(), event.month());
        budgetService.recalculateSpend(event.householdId(), event.categoryId(), event.year(), event.month());
    }
}
