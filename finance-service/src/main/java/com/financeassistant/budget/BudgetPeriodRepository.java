package com.financeassistant.budget;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BudgetPeriodRepository extends JpaRepository<BudgetPeriod, UUID> {

    Optional<BudgetPeriod> findByBudgetIdAndYearAndMonth(UUID budgetId, int year, int month);

    @Query("""
            SELECT COALESCE(SUM(t.amount), 0)
            FROM Transaction t
            WHERE t.householdId = :householdId
              AND t.category.id = :categoryId
              AND t.type = com.financeassistant.transaction.TransactionType.EXPENSE
              AND EXTRACT(YEAR FROM t.transactionDate) = :year
              AND EXTRACT(MONTH FROM t.transactionDate) = :month
            """)
    BigDecimal sumExpenseForCategoryAndPeriod(
            @Param("householdId") UUID householdId,
            @Param("categoryId") UUID categoryId,
            @Param("year") int year,
            @Param("month") int month
    );
}
