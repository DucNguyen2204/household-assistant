package com.financeassistant.transaction.recurring;

import java.time.LocalDate;
import java.util.List;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.financeassistant.transaction.Transaction;
import com.financeassistant.transaction.TransactionRepository;

/**
 * Daily job that generates new transactions from recurring templates.
 * Uses recurrence_key for idempotency — skips if the key already exists.
 *
 * Supported recurrence rules: DAILY, WEEKLY, MONTHLY
 * Key format: {sourceId}_{year}_{period}
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RecurringTransactionJob {

    private final TransactionRepository transactionRepository;

    @Scheduled(cron = "0 0 1 * * *") // daily at 01:00
    @Transactional
    public void generateRecurringTransactions() {
        LocalDate today = LocalDate.now();
        List<Transaction> templates = transactionRepository.findAllRecurring();

        log.info("RecurringTransactionJob: processing {} templates for {}", templates.size(), today);

        for (Transaction template : templates) {
            processTemplate(template, today);
        }
    }

    void processTemplate(Transaction template, LocalDate date) {
        String rule = template.getRecurrenceRule();
        if (rule == null || rule.isBlank()) {
            return;
        }

        String key = buildRecurrenceKey(template.getId().toString(), rule, date);
        if (key == null || transactionRepository.existsByRecurrenceKey(key)) {
            return; // already generated for this period
        }

        if (!shouldGenerateToday(rule, date)) {
            return;
        }

        Transaction generated = Transaction.builder()
                .user(template.getUser())
                .householdId(template.getHouseholdId())
                .account(template.getAccount())
                .category(template.getCategory())
                .amount(template.getAmount())
                .type(template.getType())
                .description(template.getDescription())
                .transactionDate(date)
                .recurring(false)
                .recurrenceRule(null)
                .recurrenceKey(key)
                .tags(template.getTags())
                .notes(template.getNotes())
                .currency(template.getCurrency())
                .build();

        transactionRepository.save(generated);
        log.debug("Generated recurring transaction for key {}", key);
    }

    private boolean shouldGenerateToday(String rule, LocalDate date) {
        return switch (rule.toUpperCase()) {
            case "DAILY" -> true;
            case "WEEKLY" -> true; // key already scopes to week — just generate on any day of that week
            case "MONTHLY" -> date.getDayOfMonth() == 1;
            default -> {
                log.warn("Unknown recurrence rule: {}", rule);
                yield false;
            }
        };
    }

    private String buildRecurrenceKey(String sourceId, String rule, LocalDate date) {
        return switch (rule.toUpperCase()) {
            case "DAILY" -> "%s_%d_%d".formatted(sourceId, date.getYear(), date.getDayOfYear());
            case "WEEKLY" -> "%s_%d_W%d".formatted(sourceId, date.getYear(), date.get(java.time.temporal.WeekFields.ISO.weekOfWeekBasedYear()));
            case "MONTHLY" -> "%s_%d_%d".formatted(sourceId, date.getYear(), date.getMonthValue());
            default -> null;
        };
    }
}
