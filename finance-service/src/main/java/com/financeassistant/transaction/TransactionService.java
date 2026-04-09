package com.financeassistant.transaction;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.financeassistant.account.Account;
import com.financeassistant.account.AccountRepository;
import com.financeassistant.category.Category;
import com.financeassistant.category.CategoryRepository;
import com.financeassistant.shared.exception.ResourceNotFoundException;
import com.financeassistant.transaction.dto.CreateTransactionRequest;
import com.financeassistant.transaction.dto.ParseResponse;
import com.financeassistant.transaction.dto.QuickEntryRequest;
import com.financeassistant.transaction.dto.TransactionResponse;
import com.financeassistant.transaction.dto.UpdateTransactionRequest;
import com.financeassistant.transaction.event.TransactionChangedEvent;
import com.financeassistant.transaction.quick.CategoryKeywordMatcher;
import com.financeassistant.user.User;
import com.financeassistant.user.UserRepository;

@Service
@RequiredArgsConstructor
public class TransactionService {

    private final TransactionRepository transactionRepository;
    private final AccountRepository accountRepository;
    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;
    private final CategoryKeywordMatcher keywordMatcher;
    private final ApplicationEventPublisher eventPublisher;

    public Page<TransactionResponse> listTransactions(
            UUID householdId,
            UUID categoryId,
            TransactionType type,
            LocalDate from,
            LocalDate to,
            String search,
            Pageable pageable
    ) {
        return transactionRepository
                .findAll(TransactionSpecification.withFilters(householdId, categoryId, type, from, to, search), pageable)
                .map(TransactionResponse::from);
    }

    public List<TransactionResponse> listRecurring(UUID householdId) {
        return transactionRepository.findRecurringByHouseholdId(householdId)
                .stream()
                .map(TransactionResponse::from)
                .toList();
    }

    @Transactional
    public TransactionResponse create(UUID userId, UUID householdId, CreateTransactionRequest request) {
        User user = loadUser(userId);
        Account account = loadAccountForHousehold(request.accountId(), householdId);
        Category category = request.categoryId() != null ? loadCategory(request.categoryId()) : null;

        Transaction transaction = Transaction.builder()
                .user(user)
                .householdId(householdId)
                .account(account)
                .category(category)
                .amount(request.amount())
                .type(request.type())
                .description(request.description())
                .transactionDate(request.transactionDate())
                .recurring(request.recurring())
                .recurrenceRule(request.recurrenceRule())
                .tags(request.tags() != null ? request.tags().toArray(new String[0]) : null)
                .notes(request.notes())
                .build();

        TransactionResponse response = TransactionResponse.from(transactionRepository.save(transaction));
        publishIfExpense(request.type(), householdId, category, request.transactionDate());
        return response;
    }

    @Transactional
    public TransactionResponse update(UUID householdId, UUID transactionId, UpdateTransactionRequest request) {
        Transaction existing = transactionRepository.findByIdAndHouseholdId(transactionId, householdId)
                .orElseThrow(() -> new ResourceNotFoundException("Transaction not found"));

        UUID oldCategoryId = existing.getCategory() != null ? existing.getCategory().getId() : null;
        LocalDate oldDate = existing.getTransactionDate();
        TransactionType oldType = existing.getType();

        Account account = loadAccountForHousehold(request.accountId(), householdId);
        Category newCategory = request.categoryId() != null ? loadCategory(request.categoryId()) : null;

        existing.setAccount(account);
        existing.setCategory(newCategory);
        existing.setAmount(request.amount());
        existing.setType(request.type());
        existing.setDescription(request.description());
        existing.setTransactionDate(request.transactionDate());
        existing.setRecurring(request.recurring());
        existing.setRecurrenceRule(request.recurrenceRule());
        existing.setTags(request.tags() != null ? request.tags().toArray(new String[0]) : null);
        existing.setNotes(request.notes());

        TransactionResponse response = TransactionResponse.from(transactionRepository.save(existing));

        publishIfExpense(oldType, householdId, oldCategoryId, oldDate);
        publishIfExpense(request.type(), householdId, newCategory, request.transactionDate());

        return response;
    }

    @Transactional
    public void delete(UUID householdId, UUID transactionId) {
        Transaction transaction = transactionRepository.findByIdAndHouseholdId(transactionId, householdId)
                .orElseThrow(() -> new ResourceNotFoundException("Transaction not found"));

        UUID categoryId = transaction.getCategory() != null ? transaction.getCategory().getId() : null;
        LocalDate date = transaction.getTransactionDate();
        TransactionType type = transaction.getType();

        transactionRepository.delete(transaction);
        publishIfExpense(type, householdId, categoryId, date);
    }

    @Transactional
    public TransactionResponse quickEntry(UUID userId, UUID householdId, QuickEntryRequest request) {
        User user = loadUser(userId);

        Account account = request.accountId() != null
                ? loadAccountForHousehold(request.accountId(), householdId)
                : accountRepository.findFirstByHouseholdIdOrderByCreatedAtAsc(householdId)
                        .orElseThrow(() -> new ResourceNotFoundException("No accounts found. Create an account first."));

        Category category = request.categoryId() != null
                ? loadCategory(request.categoryId())
                : categoryRepository.findByNameAndUserIsNull("Other Expense").orElse(null);

        LocalDate date = request.transactionDate() != null ? request.transactionDate() : LocalDate.now();

        Transaction transaction = Transaction.builder()
                .user(user)
                .householdId(householdId)
                .account(account)
                .category(category)
                .amount(request.amount())
                .type(TransactionType.EXPENSE)
                .description(request.description() != null ? request.description() : "")
                .transactionDate(date)
                .build();

        TransactionResponse response = TransactionResponse.from(transactionRepository.save(transaction));
        publishIfExpense(TransactionType.EXPENSE, householdId, category, date);
        return response;
    }

    public ParseResponse parseQuickInput(String input) {
        return keywordMatcher.parse(input);
    }

    // --- private helpers ---

    private void publishIfExpense(TransactionType type, UUID householdId, Category category, LocalDate date) {
        if (type == TransactionType.EXPENSE && category != null) {
            eventPublisher.publishEvent(
                    new TransactionChangedEvent(householdId, category.getId(), date.getYear(), date.getMonthValue()));
        }
    }

    private void publishIfExpense(TransactionType type, UUID householdId, UUID categoryId, LocalDate date) {
        if (type == TransactionType.EXPENSE && categoryId != null) {
            eventPublisher.publishEvent(
                    new TransactionChangedEvent(householdId, categoryId, date.getYear(), date.getMonthValue()));
        }
    }

    private User loadUser(UUID userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private Account loadAccountForHousehold(UUID accountId, UUID householdId) {
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found"));
        if (!householdId.equals(account.getHouseholdId())) {
            throw new ResourceNotFoundException("Account not found");
        }
        return account;
    }

    private Category loadCategory(UUID categoryId) {
        return categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));
    }
}
