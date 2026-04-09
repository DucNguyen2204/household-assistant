package com.financeassistant.transaction;

// consistency-critical: these are integration tests requiring Docker (Testcontainers + PostgreSQL).
// Run with: ./gradlew test --tests "com.financeassistant.transaction.TransactionRepositoryMergeCandidateTest"

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase.Replace;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import com.financeassistant.account.Account;
import com.financeassistant.account.AccountRepository;
import com.financeassistant.user.User;
import com.financeassistant.user.UserRepository;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@Testcontainers
@AutoConfigureTestDatabase(replace = Replace.NONE)
class TransactionRepositoryMergeCandidateTest {

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("finance_test")
            .withUsername("test_user")
            .withPassword("test_pass");

    @DynamicPropertySource
    static void overrideDataSource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @Autowired private TransactionRepository transactionRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private AccountRepository accountRepository;

    private User user;
    private Account account;
    private static final LocalDate TEST_DATE = LocalDate.of(2024, 3, 1);
    private static final BigDecimal TEST_AMOUNT = new BigDecimal("150.00");

    @BeforeEach
    void setUp() {
        transactionRepository.deleteAll();
        user = userRepository.save(User.builder()
                .email("merge-test@example.com")
                .passwordHash("hashed")
                .displayName("Test User")
                .build());
        account = accountRepository.save(Account.builder()
                .user(user)
                .name("Checking")
                .build());
    }

    // --- Test 1: findMergeCandidate finds MANUAL transaction with matching date+amount ---

    @Test
    void findMergeCandidate_manualTransaction_returnsMatch() {
        Transaction t = transactionRepository.save(Transaction.builder()
                .user(user)
                .account(account)
                .amount(TEST_AMOUNT)
                .type(TransactionType.EXPENSE)
                .description("Grocery")
                .transactionDate(TEST_DATE)
                .source(TransactionSource.MANUAL)
                .build());

        Optional<Transaction> result = transactionRepository.findMergeCandidate(
                user.getId(), TEST_DATE, TEST_AMOUNT);

        assertThat(result).isPresent();
        assertThat(result.get().getId()).isEqualTo(t.getId());
    }

    // --- Test 2: findMergeCandidate finds QUICK_ENTRY transaction with matching date+amount ---

    @Test
    void findMergeCandidate_quickEntryTransaction_returnsMatch() {
        Transaction t = transactionRepository.save(Transaction.builder()
                .user(user)
                .account(account)
                .amount(TEST_AMOUNT)
                .type(TransactionType.EXPENSE)
                .description("Quick coffee")
                .transactionDate(TEST_DATE)
                .source(TransactionSource.QUICK_ENTRY)
                .build());

        Optional<Transaction> result = transactionRepository.findMergeCandidate(
                user.getId(), TEST_DATE, TEST_AMOUNT);

        assertThat(result).isPresent();
        assertThat(result.get().getId()).isEqualTo(t.getId());
    }

    // --- Test 3: findMergeCandidate returns empty when import_reference already set ---

    @Test
    void findMergeCandidate_importReferenceAlreadySet_returnsEmpty() {
        transactionRepository.save(Transaction.builder()
                .user(user)
                .account(account)
                .amount(TEST_AMOUNT)
                .type(TransactionType.EXPENSE)
                .description("Already imported")
                .transactionDate(TEST_DATE)
                .source(TransactionSource.MANUAL)
                .importReference("EXISTING-REF")
                .build());

        Optional<Transaction> result = transactionRepository.findMergeCandidate(
                user.getId(), TEST_DATE, TEST_AMOUNT);

        assertThat(result).isEmpty();
    }

    // --- Test 4: findMergeCandidate returns empty when no match ---

    @Test
    void findMergeCandidate_noMatchingTransaction_returnsEmpty() {
        transactionRepository.save(Transaction.builder()
                .user(user)
                .account(account)
                .amount(new BigDecimal("999.00"))
                .type(TransactionType.EXPENSE)
                .description("Different amount")
                .transactionDate(TEST_DATE)
                .source(TransactionSource.MANUAL)
                .build());

        Optional<Transaction> result = transactionRepository.findMergeCandidate(
                user.getId(), TEST_DATE, TEST_AMOUNT);

        assertThat(result).isEmpty();
    }

    // --- Test 5: existsByImportReference returns true/false correctly ---

    @Test
    void existsByImportReference_existingRef_returnsTrue() {
        transactionRepository.save(Transaction.builder()
                .user(user)
                .account(account)
                .amount(TEST_AMOUNT)
                .type(TransactionType.INCOME)
                .description("Bank import")
                .transactionDate(TEST_DATE)
                .source(TransactionSource.BANK_IMPORT)
                .importReference("BANK-REF-123")
                .build());

        assertThat(transactionRepository.existsByImportReference("BANK-REF-123")).isTrue();
    }

    @Test
    void existsByImportReference_unknownRef_returnsFalse() {
        assertThat(transactionRepository.existsByImportReference("NO-SUCH-REF")).isFalse();
    }
}
