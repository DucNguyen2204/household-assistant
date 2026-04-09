package com.financeassistant.grpc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import io.grpc.stub.StreamObserver;
import lombok.RequiredArgsConstructor;
import net.devh.boot.grpc.server.service.GrpcService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.transaction.annotation.Transactional;

import com.financeassistant.account.AccountRepository;
import com.financeassistant.category.CategoryRepository;
import com.financeassistant.common.grpc.BatchImportRequest;
import com.financeassistant.common.grpc.BatchImportResponse;
import com.financeassistant.common.grpc.ImportRow;
import com.financeassistant.common.grpc.TransactionImportServiceGrpc;
import com.financeassistant.transaction.Transaction;
import com.financeassistant.transaction.TransactionRepository;
import com.financeassistant.transaction.TransactionSource;
import com.financeassistant.transaction.TransactionType;
import com.financeassistant.transaction.event.TransactionChangedEvent;
import com.financeassistant.user.User;
import com.financeassistant.user.UserRepository;

@GrpcService
@RequiredArgsConstructor
public class FinanceGrpcServiceImpl extends TransactionImportServiceGrpc.TransactionImportServiceImplBase {

    private static final Logger log = LoggerFactory.getLogger(FinanceGrpcServiceImpl.class);

    private final TransactionRepository transactionRepository;
    private final AccountRepository accountRepository;
    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;
    private final ImportFailureLogRepository failureLogRepository;
    private final ApplicationEventPublisher eventPublisher;

    @Value("${service.key}")
    private String serviceKey;

    @Override
    @Transactional
    public void batchImport(BatchImportRequest request, StreamObserver<BatchImportResponse> responseObserver) {
        if (!serviceKey.equals(request.getServiceKey())) {
            log.warn("gRPC batch import rejected: invalid service key");
            responseObserver.onError(
                    io.grpc.Status.UNAUTHENTICATED.withDescription("Invalid service key").asRuntimeException());
            return;
        }

        UUID userId;
        try {
            userId = UUID.fromString(request.getUserId());
        } catch (IllegalArgumentException e) {
            responseObserver.onError(
                    io.grpc.Status.INVALID_ARGUMENT.withDescription("Invalid user_id").asRuntimeException());
            return;
        }

        User user = userRepository.findById(userId).orElse(null);
        if (user == null) {
            responseObserver.onError(
                    io.grpc.Status.NOT_FOUND.withDescription("User not found").asRuntimeException());
            return;
        }

        // Prefer household_id from request; fall back to user's current household
        UUID householdId = null;
        String protoHouseholdId = request.getHouseholdId();
        if (protoHouseholdId != null && !protoHouseholdId.isBlank()) {
            try {
                householdId = UUID.fromString(protoHouseholdId);
            } catch (IllegalArgumentException ignored) {}
        }
        if (householdId == null) {
            householdId = user.getHouseholdId();
        }
        if (householdId == null) {
            responseObserver.onError(
                    io.grpc.Status.FAILED_PRECONDITION.withDescription("User has no household").asRuntimeException());
            return;
        }

        var defaultAccount = accountRepository.findFirstByHouseholdIdOrderByCreatedAtAsc(householdId).orElse(null);
        var defaultCategory = categoryRepository.findByNameAndUserIsNull("Other Expense").orElse(null);

        int imported = 0;
        int merged = 0;
        List<String> errors = new ArrayList<>();
        final UUID resolvedHouseholdId = householdId;

        for (ImportRow row : request.getRowsList()) {
            try {
                LocalDate date = LocalDate.parse(row.getDate());
                BigDecimal amount = new BigDecimal(row.getAmount());
                TransactionType type = TransactionType.valueOf(row.getType());

                Optional<Transaction> existingOpt = transactionRepository
                        .findMergeCandidate(resolvedHouseholdId, date, amount);

                if (existingOpt.isPresent()) {
                    Transaction existing = existingOpt.get();
                    existing.setSource(TransactionSource.MERGED);
                    existing.setImportReference(row.getImportReference());
                    transactionRepository.save(existing);
                    merged++;
                } else {
                    if (transactionRepository.existsByImportReference(row.getImportReference())) {
                        continue;
                    }

                    if (defaultAccount == null) {
                        String err = "No account found for household, skipping row: " + row.getImportReference();
                        errors.add(err);
                        logFailure(userId, row, err);
                        continue;
                    }

                    Transaction transaction = Transaction.builder()
                            .user(userRepository.getReferenceById(userId))
                            .householdId(resolvedHouseholdId)
                            .account(defaultAccount)
                            .category(defaultCategory)
                            .amount(amount)
                            .type(type)
                            .description(row.getDescription())
                            .transactionDate(date)
                            .source(TransactionSource.BANK_IMPORT)
                            .importReference(row.getImportReference())
                            .build();

                    transactionRepository.save(transaction);
                    imported++;

                    if (type == TransactionType.EXPENSE && defaultCategory != null) {
                        eventPublisher.publishEvent(new TransactionChangedEvent(
                                resolvedHouseholdId, defaultCategory.getId(), date.getYear(), date.getMonthValue()));
                    }
                }
            } catch (Exception e) {
                String err = "Failed row " + row.getImportReference() + ": " + e.getMessage();
                errors.add(err);
                logFailure(userId, row, e.getMessage());
                log.warn("Import row failed: reference={}, reason={}", row.getImportReference(), e.getMessage());
            }
        }

        log.info("gRPC batch import complete: householdId={}, userId={}, imported={}, merged={}, errors={}",
                resolvedHouseholdId, userId, imported, merged, errors.size());

        responseObserver.onNext(BatchImportResponse.newBuilder()
                .setImportedCount(imported)
                .setMergedCount(merged)
                .addAllErrors(errors)
                .build());
        responseObserver.onCompleted();
    }

    private void logFailure(UUID userId, ImportRow row, String reason) {
        try {
            LocalDate date = null;
            try { date = LocalDate.parse(row.getDate()); } catch (Exception ignored) {}

            ImportFailureLog failureLog = ImportFailureLog.builder()
                    .userId(userId)
                    .importReference(row.getImportReference())
                    .bankName(row.getBankName())
                    .amount(row.getAmount())
                    .transactionDate(date)
                    .description(row.getDescription())
                    .reason(reason)
                    .build();
            failureLogRepository.save(failureLog);
        } catch (Exception ex) {
            log.error("Failed to persist import failure log: {}", ex.getMessage());
        }
    }
}
