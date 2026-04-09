package com.financeassistant.bankimport.tpbankapi;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

import com.financeassistant.bankimport.imports.ImportSource;
import com.financeassistant.bankimport.imports.ImportStatus;
import com.financeassistant.bankimport.imports.StatementImport;
import com.financeassistant.bankimport.imports.StatementImportRepository;
import com.financeassistant.bankimport.tpbankapi.client.TpBankApiClient;
import com.financeassistant.bankimport.tpbankapi.client.TpBankApiClientFactory;
import com.financeassistant.bankimport.tpbankapi.dto.TpBankTransactionInfo;
import com.financeassistant.common.grpc.BatchImportRequest;
import com.financeassistant.common.grpc.BatchImportResponse;
import com.financeassistant.common.grpc.TransactionImportServiceGrpc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class TpBankApiImportServiceTest {

    @Mock
    private TpBankApiConfigRepository configRepository;

    @Mock
    private TpBankApiConfigService configService;

    @Mock
    private StatementImportRepository importRepository;

    @Mock
    private TpBankApiClientFactory clientFactory;

    @Mock
    private TransactionImportServiceGrpc.TransactionImportServiceBlockingStub financeStub;

    @InjectMocks
    private TpBankApiImportService service;

    private UUID userId;
    private UUID householdId;
    private UUID configId;
    private TpBankApiConfig config;
    private TpBankApiClient mockClient;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        householdId = UUID.randomUUID();
        configId = UUID.randomUUID();

        config = TpBankApiConfig.builder()
                .id(configId).householdId(householdId).userId(userId)
                .accountNo("ACC001").username("enc-u").password("enc-p")
                .deviceId("dev-123").enabled(true).build();

        mockClient = mock(TpBankApiClient.class);

        ReflectionTestUtils.setField(service, "financeStub", financeStub);
        ReflectionTestUtils.setField(service, "serviceKey", "test-key");

        // Lenient: these stubs are only needed for tests that reach client creation
        when(configService.decryptUsername(config)).thenReturn("plain-user");
        when(configService.decryptPassword(config)).thenReturn("plain-pass");
        when(clientFactory.create("plain-user", "plain-pass", "dev-123", "ACC001"))
                .thenReturn(mockClient);
        when(importRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void runImportSuccessWithTransactions() {
        String today = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        TpBankTransactionInfo tx = new TpBankTransactionInfo(
                "TX001", "arr1", "ref1", "Coffee", today, today, "50000", "VND", "DBIT", "950000");
        when(mockClient.getTransactionHistory(30, 1, 400)).thenReturn(List.of(tx));

        BatchImportResponse grpcResp = BatchImportResponse.newBuilder()
                .setImportedCount(1).setMergedCount(0).build();
        when(financeStub.batchImport(any(BatchImportRequest.class))).thenReturn(grpcResp);

        service.runImport(userId, config);

        ArgumentCaptor<StatementImport> captor = ArgumentCaptor.forClass(StatementImport.class);
        verify(importRepository, times(2)).save(captor.capture());

        StatementImport finalRecord = captor.getAllValues().get(1);
        assertThat(finalRecord.getStatus()).isEqualTo(ImportStatus.SUCCESS);
        assertThat(finalRecord.getImportedCount()).isEqualTo(1);
        assertThat(finalRecord.getTransactionCount()).isEqualTo(1);
        assertThat(finalRecord.getImportSource()).isEqualTo(ImportSource.TPBANK_API);
    }

    @Test
    void runImportSetsPartialWhenGrpcReturnsErrors() {
        String today = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        TpBankTransactionInfo tx = new TpBankTransactionInfo(
                "TX001", "arr1", "ref1", "Test", today, today, "10000", "VND", "CRDT", "1010000");
        when(mockClient.getTransactionHistory(30, 1, 400)).thenReturn(List.of(tx));

        BatchImportResponse grpcResp = BatchImportResponse.newBuilder()
                .setImportedCount(0).addErrors("Duplicate").build();
        when(financeStub.batchImport(any(BatchImportRequest.class))).thenReturn(grpcResp);

        service.runImport(userId, config);

        ArgumentCaptor<StatementImport> captor = ArgumentCaptor.forClass(StatementImport.class);
        verify(importRepository, times(2)).save(captor.capture());

        StatementImport finalRecord = captor.getAllValues().get(1);
        assertThat(finalRecord.getStatus()).isEqualTo(ImportStatus.PARTIAL);
        assertThat(finalRecord.getErrorMessage()).contains("Duplicate");
    }

    @Test
    void runImportSetsSuccessWithMessageWhenNoTransactions() {
        when(mockClient.getTransactionHistory(30, 1, 400)).thenReturn(List.of());

        service.runImport(userId, config);

        ArgumentCaptor<StatementImport> captor = ArgumentCaptor.forClass(StatementImport.class);
        verify(importRepository, times(2)).save(captor.capture());

        StatementImport finalRecord = captor.getAllValues().get(1);
        assertThat(finalRecord.getStatus()).isEqualTo(ImportStatus.SUCCESS);
        assertThat(finalRecord.getErrorMessage()).contains("No transactions found");
    }

    @Test
    void runImportSetsFailedOnException() {
        when(mockClient.getTransactionHistory(30, 1, 400))
                .thenThrow(new RuntimeException("Connection refused"));

        service.runImport(userId, config);

        ArgumentCaptor<StatementImport> captor = ArgumentCaptor.forClass(StatementImport.class);
        verify(importRepository, times(2)).save(captor.capture());

        StatementImport finalRecord = captor.getAllValues().get(1);
        assertThat(finalRecord.getStatus()).isEqualTo(ImportStatus.FAILED);
        assertThat(finalRecord.getErrorMessage()).contains("Connection refused");
    }

    @Test
    void triggerForHouseholdSkipsDisabledConfigs() {
        TpBankApiConfig disabled = TpBankApiConfig.builder()
                .id(UUID.randomUUID()).householdId(householdId).userId(userId)
                .accountNo("ACC002").username("enc").password("enc").deviceId("dev")
                .enabled(false).build();

        when(configRepository.findByHouseholdId(householdId))
                .thenReturn(List.of(config, disabled));
        when(mockClient.getTransactionHistory(30, 1, 400)).thenReturn(List.of());

        List<?> results = service.triggerForHousehold(userId, householdId);

        assertThat(results).hasSize(1); // only enabled config processed
    }

    @Test
    void triggerForConfigThrowsWhenNotFound() {
        UUID unknownId = UUID.randomUUID();
        when(configRepository.findByIdAndHouseholdId(unknownId, householdId))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.triggerForConfig(userId, householdId, unknownId))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("TPBank API config not found");
    }

    @Test
    void crdtMapsToIncomeInGrpcRequest() {
        String today = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        TpBankTransactionInfo tx = new TpBankTransactionInfo(
                "TX001", "a", "r", "Salary", today, today, "10000000", "VND", "CRDT", "11000000");
        when(mockClient.getTransactionHistory(30, 1, 400)).thenReturn(List.of(tx));

        when(financeStub.batchImport(any(BatchImportRequest.class))).thenAnswer(inv -> {
            BatchImportRequest req = inv.getArgument(0);
            assertThat(req.getRows(0).getType()).isEqualTo("INCOME");
            return BatchImportResponse.newBuilder().setImportedCount(1).build();
        });

        service.runImport(userId, config);
    }

    @Test
    void dbitMapsToExpenseInGrpcRequest() {
        String today = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        TpBankTransactionInfo tx = new TpBankTransactionInfo(
                "TX002", "a", "r", "Rent", today, today, "5000000", "VND", "DBIT", "6000000");
        when(mockClient.getTransactionHistory(30, 1, 400)).thenReturn(List.of(tx));

        when(financeStub.batchImport(any(BatchImportRequest.class))).thenAnswer(inv -> {
            BatchImportRequest req = inv.getArgument(0);
            assertThat(req.getRows(0).getType()).isEqualTo("EXPENSE");
            return BatchImportResponse.newBuilder().setImportedCount(1).build();
        });

        service.runImport(userId, config);
    }
}
