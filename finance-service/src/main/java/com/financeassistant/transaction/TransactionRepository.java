package com.financeassistant.transaction;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TransactionRepository extends JpaRepository<Transaction, UUID>,
        JpaSpecificationExecutor<Transaction> {

    Optional<Transaction> findByIdAndHouseholdId(UUID id, UUID householdId);

    boolean existsByRecurrenceKey(String recurrenceKey);

    @Query("SELECT t FROM Transaction t WHERE t.householdId = :householdId AND t.recurring = true")
    List<Transaction> findRecurringByHouseholdId(@Param("householdId") UUID householdId);

    @Query("SELECT t FROM Transaction t WHERE t.recurring = true")
    List<Transaction> findAllRecurring();

    Page<Transaction> findByHouseholdId(UUID householdId, Pageable pageable);

    // --- Analytics queries (all scoped by householdId) ---

    @Query("""
            SELECT COALESCE(SUM(t.amount), 0) FROM Transaction t
            WHERE t.householdId = :householdId AND t.type = :type
              AND EXTRACT(YEAR FROM t.transactionDate) = :year
              AND EXTRACT(MONTH FROM t.transactionDate) = :month
            """)
    BigDecimal sumByTypeAndPeriod(@Param("householdId") UUID householdId,
                                  @Param("type") TransactionType type,
                                  @Param("year") int year,
                                  @Param("month") int month);

    /** Returns rows: [categoryId(UUID), categoryName(String), type(TransactionType), total(BigDecimal)] */
    @Query("""
            SELECT t.category.id, t.category.name, t.type, SUM(t.amount)
            FROM Transaction t
            WHERE t.householdId = :householdId AND t.category IS NOT NULL
              AND EXTRACT(YEAR FROM t.transactionDate) = :year
              AND EXTRACT(MONTH FROM t.transactionDate) = :month
            GROUP BY t.category.id, t.category.name, t.type
            """)
    List<Object[]> categoryBreakdownByPeriod(@Param("householdId") UUID householdId,
                                             @Param("year") int year,
                                             @Param("month") int month);

    /** Returns rows: [year(Number), month(Number), type(TransactionType), total(BigDecimal)] */
    @Query("""
            SELECT EXTRACT(YEAR FROM t.transactionDate),
                   EXTRACT(MONTH FROM t.transactionDate),
                   t.type, SUM(t.amount)
            FROM Transaction t
            WHERE t.householdId = :householdId AND t.transactionDate >= :from
            GROUP BY EXTRACT(YEAR FROM t.transactionDate),
                     EXTRACT(MONTH FROM t.transactionDate), t.type
            ORDER BY EXTRACT(YEAR FROM t.transactionDate) ASC,
                     EXTRACT(MONTH FROM t.transactionDate) ASC
            """)
    List<Object[]> monthlyTotals(@Param("householdId") UUID householdId, @Param("from") LocalDate from);

    @Query("""
            SELECT COALESCE(SUM(t.amount), 0) FROM Transaction t
            WHERE t.householdId = :householdId AND t.type = :type AND t.transactionDate <= :upTo
            """)
    BigDecimal sumByTypeUpTo(@Param("householdId") UUID householdId,
                             @Param("type") TransactionType type,
                             @Param("upTo") LocalDate upTo);

    @Query("""
            SELECT COALESCE(SUM(t.amount), 0) FROM Transaction t
            WHERE t.householdId = :householdId AND t.type = :type
              AND t.transactionDate >= :from AND t.transactionDate <= :to
            """)
    BigDecimal sumByTypeAndDateRange(@Param("householdId") UUID householdId,
                                     @Param("type") TransactionType type,
                                     @Param("from") LocalDate from,
                                     @Param("to") LocalDate to);

    /** Returns rows: [categoryId(UUID), categoryName(String), total(BigDecimal)] */
    @Query("""
            SELECT t.category.id, t.category.name, SUM(t.amount)
            FROM Transaction t
            WHERE t.householdId = :householdId AND t.type = com.financeassistant.transaction.TransactionType.INCOME
              AND t.category IS NOT NULL
              AND EXTRACT(YEAR FROM t.transactionDate) = :year
              AND EXTRACT(MONTH FROM t.transactionDate) = :month
            GROUP BY t.category.id, t.category.name
            """)
    List<Object[]> incomeByCategoryAndPeriod(@Param("householdId") UUID householdId,
                                              @Param("year") int year,
                                              @Param("month") int month);

    /** Returns rows: [categoryId(UUID), categoryName(String), total(BigDecimal)] */
    @Query("""
            SELECT t.category.id, t.category.name, SUM(t.amount)
            FROM Transaction t
            WHERE t.householdId = :householdId
              AND t.type = com.financeassistant.transaction.TransactionType.EXPENSE
              AND t.category IS NOT NULL
              AND t.transactionDate >= :from AND t.transactionDate <= :to
            GROUP BY t.category.id, t.category.name
            """)
    List<Object[]> expenseByCategoryInRange(@Param("householdId") UUID householdId,
                                            @Param("from") LocalDate from,
                                            @Param("to") LocalDate to);

    @Query("SELECT t FROM Transaction t WHERE t.householdId = :householdId ORDER BY t.transactionDate DESC, t.createdAt DESC")
    List<Transaction> findRecentByHouseholdId(@Param("householdId") UUID householdId, Pageable pageable);

    @Query("""
            SELECT t FROM Transaction t
            WHERE t.householdId = :householdId
              AND t.transactionDate = :date
              AND t.amount = :amount
              AND t.importReference IS NULL
              AND t.source IN :sources
            ORDER BY t.createdAt ASC
            """)
    List<Transaction> findMergeCandidates(
            @Param("householdId") UUID householdId,
            @Param("date") LocalDate date,
            @Param("amount") BigDecimal amount,
            @Param("sources") List<TransactionSource> sources,
            Pageable pageable
    );

    default Optional<Transaction> findMergeCandidate(UUID householdId, LocalDate date, BigDecimal amount) {
        List<Transaction> results = findMergeCandidates(
                householdId, date, amount,
                List.of(TransactionSource.MANUAL, TransactionSource.QUICK_ENTRY),
                PageRequest.of(0, 1)
        );
        return results.isEmpty() ? Optional.empty() : Optional.of(results.get(0));
    }

    boolean existsByImportReference(String importReference);
}
