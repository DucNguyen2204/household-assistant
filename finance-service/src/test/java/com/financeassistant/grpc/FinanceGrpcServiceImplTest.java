package com.financeassistant.grpc;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import io.grpc.StatusRuntimeException;
import io.grpc.stub.StreamObserver;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;

import com.financeassistant.account.Account;
import com.financeassistant.account.AccountRepository;
import com.financeassistant.category.Category;
import com.financeassistant.category.CategoryRepository;
import com.financeassistant.common.grpc.BatchImportRequest;
import com.financeassistant.common.grpc.BatchImportResponse;
import com.financeassistant.common.grpc.ImportRow;
import com.financeassistant.transaction.Transaction;
import com.financeassistant.transaction.TransactionRepository;
import com.financeassistant.transaction.TransactionSource;
import com.financeassistant.user.User;
import com.financeassistant.user.UserRepository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FinanceGrpcServiceImplTest {

    @Mock private TransactionRepository transactionRepository;
    @Mock private AccountRepository accountRepository;
    @Mock private CategoryRepository categoryRepository;
    @Mock private UserRepository userRepository;
    @Mock private ImportFailureLogRepository failureLogRepository;
    @Mock private ApplicationEventPublisher eventPublisher;

    private FinanceGrpcServiceImpl service;

    private static final String VALID_SERVICE_KEY = "test-key";
    private static final UUID USER_ID = UUID.randomUUID();
    private static final UUID HOUSEHOLD_ID = UUID.randomUUID();

    private User userWithHousehold() {
        return User.builder().id(USER_ID).email("a@b.com").householdId(HOUSEHOLD_ID).build();
    }

    @BeforeEach
    void setUp() {
        service = new FinanceGrpcServiceImpl(
                transactionRepository,
                accountRepository,
                categoryRepository,
                userRepository,
                failureLogRepository,
                eventPublisher
        );
        ReflectionTestUtils.setField(service, "serviceKey", VALID_SERVICE_KEY);
    }

    // --- Test 1: valid batch imports new transactions ---

    @Test
    void batchImport_validRows_importsAndReturnsCorrectCounts() {
        Account account = mock(Account.class);
        Category category = mock(Category.class);
        when(category.getId()).thenReturn(UUID.randomUUID());
        User user = userWithHousehold();

        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));
        when(userRepository.getReferenceById(USER_ID)).thenReturn(user);
        when(accountRepository.findFirstByHouseholdIdOrderByCreatedAtAsc(HOUSEHOLD_ID)).thenReturn(Optional.of(account));
        when(categoryRepository.findByNameAndUserIsNull("Other Expense")).thenReturn(Optional.of(category));
        when(transactionRepository.findMergeCandidate(eq(HOUSEHOLD_ID), any(), any())).thenReturn(Optional.empty());
        when(transactionRepository.existsByImportReference(any())).thenReturn(false);
        when(transactionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ImportRow row = ImportRow.newBuilder()
                .setDate("2024-01-15")
                .setAmount("100.00")
                .setType("EXPENSE")
                .setDescription("Coffee")
                .setImportReference("REF-001")
                .build();

        BatchImportRequest request = BatchImportRequest.newBuilder()
                .setServiceKey(VALID_SERVICE_KEY)
                .setUserId(USER_ID.toString())
                .addRows(row)
                .build();

        StreamObserver<BatchImportResponse> observer = mock(StreamObserver.class);
        ArgumentCaptor<BatchImportResponse> captor = ArgumentCaptor.forClass(BatchImportResponse.class);

        service.batchImport(request, observer);

        verify(observer).onNext(captor.capture());
        verify(observer).onCompleted();
        BatchImportResponse response = captor.getValue();
        assertThat(response.getImportedCount()).isEqualTo(1);
        assertThat(response.getMergedCount()).isEqualTo(0);
        assertThat(response.getErrorsList()).isEmpty();
    }

    // --- Test 2: merge candidate found -> updates to MERGED ---

    @Test
    void batchImport_mergeCandidateExists_updatesSourceToMerged() {
        Transaction existing = mock(Transaction.class);
        User user = userWithHousehold();

        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));
        when(accountRepository.findFirstByHouseholdIdOrderByCreatedAtAsc(HOUSEHOLD_ID)).thenReturn(Optional.of(mock(Account.class)));
        when(categoryRepository.findByNameAndUserIsNull("Other Expense")).thenReturn(Optional.empty());
        when(transactionRepository.findMergeCandidate(eq(HOUSEHOLD_ID), any(), any())).thenReturn(Optional.of(existing));
        when(transactionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ImportRow row = ImportRow.newBuilder()
                .setDate("2024-01-15")
                .setAmount("50.00")
                .setType("EXPENSE")
                .setDescription("Lunch")
                .setImportReference("REF-002")
                .build();

        BatchImportRequest request = BatchImportRequest.newBuilder()
                .setServiceKey(VALID_SERVICE_KEY)
                .setUserId(USER_ID.toString())
                .addRows(row)
                .build();

        StreamObserver<BatchImportResponse> observer = mock(StreamObserver.class);
        ArgumentCaptor<BatchImportResponse> captor = ArgumentCaptor.forClass(BatchImportResponse.class);

        service.batchImport(request, observer);

        verify(existing).setSource(TransactionSource.MERGED);
        verify(existing).setImportReference("REF-002");
        verify(observer).onNext(captor.capture());
        assertThat(captor.getValue().getMergedCount()).isEqualTo(1);
        assertThat(captor.getValue().getImportedCount()).isEqualTo(0);
    }

    // --- Test 3: duplicate import_reference is skipped ---

    @Test
    void batchImport_duplicateImportReference_skippedSilently() {
        User user = userWithHousehold();

        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));
        when(accountRepository.findFirstByHouseholdIdOrderByCreatedAtAsc(HOUSEHOLD_ID)).thenReturn(Optional.of(mock(Account.class)));
        when(categoryRepository.findByNameAndUserIsNull("Other Expense")).thenReturn(Optional.empty());
        when(transactionRepository.findMergeCandidate(any(), any(), any())).thenReturn(Optional.empty());
        when(transactionRepository.existsByImportReference("REF-DUPE")).thenReturn(true);

        ImportRow row = ImportRow.newBuilder()
                .setDate("2024-01-15")
                .setAmount("20.00")
                .setType("EXPENSE")
                .setDescription("Already imported")
                .setImportReference("REF-DUPE")
                .build();

        BatchImportRequest request = BatchImportRequest.newBuilder()
                .setServiceKey(VALID_SERVICE_KEY)
                .setUserId(USER_ID.toString())
                .addRows(row)
                .build();

        StreamObserver<BatchImportResponse> observer = mock(StreamObserver.class);
        ArgumentCaptor<BatchImportResponse> captor = ArgumentCaptor.forClass(BatchImportResponse.class);

        service.batchImport(request, observer);

        verify(transactionRepository, never()).save(any());
        verify(observer).onNext(captor.capture());
        assertThat(captor.getValue().getImportedCount()).isEqualTo(0);
        assertThat(captor.getValue().getMergedCount()).isEqualTo(0);
        assertThat(captor.getValue().getErrorsList()).isEmpty();
    }

    // --- Test 4: invalid service key -> UNAUTHENTICATED ---

    @Test
    void batchImport_invalidServiceKey_returnsUnauthenticated() {
        BatchImportRequest request = BatchImportRequest.newBuilder()
                .setServiceKey("wrong-key")
                .setUserId(USER_ID.toString())
                .build();

        StreamObserver<BatchImportResponse> observer = mock(StreamObserver.class);
        ArgumentCaptor<Throwable> errorCaptor = ArgumentCaptor.forClass(Throwable.class);

        service.batchImport(request, observer);

        verify(observer).onError(errorCaptor.capture());
        verify(observer, never()).onCompleted();
        StatusRuntimeException ex = (StatusRuntimeException) errorCaptor.getValue();
        assertThat(ex.getStatus().getCode()).isEqualTo(io.grpc.Status.Code.UNAUTHENTICATED);
    }

    // --- Test 5: invalid user_id format -> INVALID_ARGUMENT ---

    @Test
    void batchImport_invalidUserIdFormat_returnsInvalidArgument() {
        BatchImportRequest request = BatchImportRequest.newBuilder()
                .setServiceKey(VALID_SERVICE_KEY)
                .setUserId("not-a-uuid")
                .build();

        StreamObserver<BatchImportResponse> observer = mock(StreamObserver.class);
        ArgumentCaptor<Throwable> errorCaptor = ArgumentCaptor.forClass(Throwable.class);

        service.batchImport(request, observer);

        verify(observer).onError(errorCaptor.capture());
        StatusRuntimeException ex = (StatusRuntimeException) errorCaptor.getValue();
        assertThat(ex.getStatus().getCode()).isEqualTo(io.grpc.Status.Code.INVALID_ARGUMENT);
    }

    // --- Test 6: user not found -> NOT_FOUND ---

    @Test
    void batchImport_userNotFound_returnsNotFound() {
        when(userRepository.findById(USER_ID)).thenReturn(Optional.empty());

        BatchImportRequest request = BatchImportRequest.newBuilder()
                .setServiceKey(VALID_SERVICE_KEY)
                .setUserId(USER_ID.toString())
                .build();

        StreamObserver<BatchImportResponse> observer = mock(StreamObserver.class);
        ArgumentCaptor<Throwable> errorCaptor = ArgumentCaptor.forClass(Throwable.class);

        service.batchImport(request, observer);

        verify(observer).onError(errorCaptor.capture());
        StatusRuntimeException ex = (StatusRuntimeException) errorCaptor.getValue();
        assertThat(ex.getStatus().getCode()).isEqualTo(io.grpc.Status.Code.NOT_FOUND);
    }

    // --- Test 7: unparseable date -> logged to ImportFailureLog, error in response ---

    @Test
    void batchImport_unparseableDate_logsFailureAndAddsError() {
        User user = userWithHousehold();
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));
        when(accountRepository.findFirstByHouseholdIdOrderByCreatedAtAsc(HOUSEHOLD_ID)).thenReturn(Optional.of(mock(Account.class)));
        when(categoryRepository.findByNameAndUserIsNull("Other Expense")).thenReturn(Optional.empty());

        ImportRow row = ImportRow.newBuilder()
                .setDate("not-a-date")
                .setAmount("10.00")
                .setType("EXPENSE")
                .setDescription("Bad date row")
                .setImportReference("REF-BAD-DATE")
                .build();

        BatchImportRequest request = BatchImportRequest.newBuilder()
                .setServiceKey(VALID_SERVICE_KEY)
                .setUserId(USER_ID.toString())
                .addRows(row)
                .build();

        StreamObserver<BatchImportResponse> observer = mock(StreamObserver.class);
        ArgumentCaptor<BatchImportResponse> captor = ArgumentCaptor.forClass(BatchImportResponse.class);

        service.batchImport(request, observer);

        verify(failureLogRepository).save(any(ImportFailureLog.class));
        verify(observer).onNext(captor.capture());
        BatchImportResponse response = captor.getValue();
        assertThat(response.getImportedCount()).isEqualTo(0);
        assertThat(response.getErrorsList()).hasSize(1);
        assertThat(response.getErrorsList().get(0)).contains("REF-BAD-DATE");
    }

    // --- Test 8: no account available -> logged to ImportFailureLog, error in response ---

    @Test
    void batchImport_noAccountAvailable_logsFailureAndAddsError() {
        User user = userWithHousehold();
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));
        when(accountRepository.findFirstByHouseholdIdOrderByCreatedAtAsc(HOUSEHOLD_ID)).thenReturn(Optional.empty());
        when(categoryRepository.findByNameAndUserIsNull("Other Expense")).thenReturn(Optional.empty());
        when(transactionRepository.findMergeCandidate(any(), any(), any())).thenReturn(Optional.empty());
        when(transactionRepository.existsByImportReference(any())).thenReturn(false);

        ImportRow row = ImportRow.newBuilder()
                .setDate("2024-01-15")
                .setAmount("30.00")
                .setType("EXPENSE")
                .setDescription("No account")
                .setImportReference("REF-NO-ACCT")
                .build();

        BatchImportRequest request = BatchImportRequest.newBuilder()
                .setServiceKey(VALID_SERVICE_KEY)
                .setUserId(USER_ID.toString())
                .addRows(row)
                .build();

        StreamObserver<BatchImportResponse> observer = mock(StreamObserver.class);
        ArgumentCaptor<BatchImportResponse> captor = ArgumentCaptor.forClass(BatchImportResponse.class);

        service.batchImport(request, observer);

        verify(failureLogRepository).save(any(ImportFailureLog.class));
        verify(transactionRepository, never()).save(any());
        verify(observer).onNext(captor.capture());
        assertThat(captor.getValue().getImportedCount()).isEqualTo(0);
        assertThat(captor.getValue().getErrorsList()).hasSize(1);
    }

    // --- Test 9: mixed success and failure batch -> partial success with correct counts ---

    @Test
    void batchImport_mixedBatch_partialSuccessWithCorrectCounts() {
        Account account = mock(Account.class);
        User user = userWithHousehold();

        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));
        when(userRepository.getReferenceById(USER_ID)).thenReturn(user);
        when(accountRepository.findFirstByHouseholdIdOrderByCreatedAtAsc(HOUSEHOLD_ID)).thenReturn(Optional.of(account));
        when(categoryRepository.findByNameAndUserIsNull("Other Expense")).thenReturn(Optional.empty());
        when(transactionRepository.findMergeCandidate(any(), any(), any())).thenReturn(Optional.empty());
        when(transactionRepository.existsByImportReference(any())).thenReturn(false);
        when(transactionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ImportRow goodRow = ImportRow.newBuilder()
                .setDate("2024-02-10")
                .setAmount("200.00")
                .setType("INCOME")
                .setDescription("Salary")
                .setImportReference("REF-GOOD")
                .build();

        ImportRow badRow = ImportRow.newBuilder()
                .setDate("bad-date")
                .setAmount("50.00")
                .setType("EXPENSE")
                .setDescription("Broken")
                .setImportReference("REF-BAD")
                .build();

        BatchImportRequest request = BatchImportRequest.newBuilder()
                .setServiceKey(VALID_SERVICE_KEY)
                .setUserId(USER_ID.toString())
                .addRows(goodRow)
                .addRows(badRow)
                .build();

        StreamObserver<BatchImportResponse> observer = mock(StreamObserver.class);
        ArgumentCaptor<BatchImportResponse> captor = ArgumentCaptor.forClass(BatchImportResponse.class);

        service.batchImport(request, observer);

        verify(observer).onNext(captor.capture());
        verify(observer).onCompleted();
        BatchImportResponse response = captor.getValue();
        assertThat(response.getImportedCount()).isEqualTo(1);
        assertThat(response.getMergedCount()).isEqualTo(0);
        assertThat(response.getErrorsList()).hasSize(1);
        assertThat(response.getErrorsList().get(0)).contains("REF-BAD");
    }
}
