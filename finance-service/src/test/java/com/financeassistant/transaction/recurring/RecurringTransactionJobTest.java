package com.financeassistant.transaction.recurring;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.financeassistant.account.Account;
import com.financeassistant.account.AccountType;
import com.financeassistant.transaction.Transaction;
import com.financeassistant.transaction.TransactionRepository;
import com.financeassistant.transaction.TransactionType;
import com.financeassistant.user.User;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RecurringTransactionJobTest {

    @Mock TransactionRepository transactionRepository;
    @InjectMocks RecurringTransactionJob job;

    private Transaction monthlyTemplate() {
        User user = User.builder().id(UUID.randomUUID()).email("a@b.com").build();
        Account account = Account.builder().id(UUID.randomUUID()).user(user)
                .name("Wallet").type(AccountType.CASH).currency("VND").build();
        return Transaction.builder()
                .id(UUID.randomUUID())
                .user(user).account(account)
                .amount(BigDecimal.valueOf(5_000_000))
                .type(TransactionType.EXPENSE)
                .description("Rent")
                .transactionDate(LocalDate.of(2026, 1, 1))
                .recurring(true)
                .recurrenceRule("MONTHLY")
                .currency("VND")
                .build();
    }

    @Test
    void processTemplate_monthly_onFirstOfMonth_savesTransaction() {
        Transaction template = monthlyTemplate();
        LocalDate firstOfMonth = LocalDate.of(2026, 3, 1);

        when(transactionRepository.existsByRecurrenceKey(any())).thenReturn(false);

        job.processTemplate(template, firstOfMonth);

        ArgumentCaptor<Transaction> captor = ArgumentCaptor.forClass(Transaction.class);
        verify(transactionRepository).save(captor.capture());

        Transaction saved = captor.getValue();
        assertThat(saved.getDescription()).isEqualTo("Rent");
        assertThat(saved.getTransactionDate()).isEqualTo(firstOfMonth);
        assertThat(saved.isRecurring()).isFalse(); // generated copy is not a template
        assertThat(saved.getRecurrenceKey()).isNotNull();
    }

    @Test
    void processTemplate_monthly_notFirstOfMonth_skips() {
        Transaction template = monthlyTemplate();
        LocalDate midMonth = LocalDate.of(2026, 3, 15);

        job.processTemplate(template, midMonth);

        verify(transactionRepository, never()).save(any());
    }

    @Test
    void processTemplate_keyAlreadyExists_skips() {
        Transaction template = monthlyTemplate();
        LocalDate firstOfMonth = LocalDate.of(2026, 3, 1);

        when(transactionRepository.existsByRecurrenceKey(any())).thenReturn(true);

        job.processTemplate(template, firstOfMonth);

        verify(transactionRepository, never()).save(any());
    }

    @Test
    void processTemplate_noRecurrenceRule_skips() {
        Transaction template = monthlyTemplate();
        template.setRecurrenceRule(null);

        job.processTemplate(template, LocalDate.now());

        verify(transactionRepository, never()).save(any());
    }

    @Test
    void processTemplate_daily_savesEveryDay() {
        Transaction template = monthlyTemplate();
        template.setRecurrenceRule("DAILY");
        LocalDate today = LocalDate.of(2026, 3, 15);

        when(transactionRepository.existsByRecurrenceKey(any())).thenReturn(false);

        job.processTemplate(template, today);

        verify(transactionRepository).save(any());
    }

    @Test
    void processTemplate_unknownRule_skips() {
        Transaction template = monthlyTemplate();
        template.setRecurrenceRule("YEARLY");

        job.processTemplate(template, LocalDate.now());

        verify(transactionRepository, never()).save(any());
    }
}
