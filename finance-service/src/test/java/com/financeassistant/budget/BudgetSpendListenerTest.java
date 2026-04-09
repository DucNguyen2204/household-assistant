package com.financeassistant.budget;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.financeassistant.transaction.event.TransactionChangedEvent;

import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class BudgetSpendListenerTest {

    @Mock BudgetService budgetService;
    @InjectMocks BudgetSpendListener listener;

    @Test
    void onTransactionChanged_withCategory_callsRecalculate() {
        UUID userId = UUID.randomUUID();
        UUID categoryId = UUID.randomUUID();
        TransactionChangedEvent event = new TransactionChangedEvent(userId, categoryId, 2026, 3);

        listener.onTransactionChanged(event);

        verify(budgetService).recalculateSpend(userId, categoryId, 2026, 3);
    }

    @Test
    void onTransactionChanged_nullCategory_skips() {
        UUID userId = UUID.randomUUID();
        TransactionChangedEvent event = new TransactionChangedEvent(userId, null, 2026, 3);

        listener.onTransactionChanged(event);

        verify(budgetService, never()).recalculateSpend(any(), any(), anyInt(), anyInt());
    }

    private static UUID any() { return org.mockito.ArgumentMatchers.any(); }
    private static int anyInt() { return org.mockito.ArgumentMatchers.anyInt(); }
}
