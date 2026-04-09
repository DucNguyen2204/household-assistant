package com.financeassistant.transaction.event;

import java.util.UUID;

/**
 * Published after any transaction mutation (create, update, delete).
 * Carries enough context for the budget spend listener to recalculate
 * the affected budget_period without knowing the full transaction.
 * Scoped by householdId — budgets are household-wide.
 */
public record TransactionChangedEvent(
        UUID householdId,
        UUID categoryId, // may be null — listener skips if so
        int year,
        int month
) {}
