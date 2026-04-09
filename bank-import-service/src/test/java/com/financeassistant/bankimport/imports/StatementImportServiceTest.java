package com.financeassistant.bankimport.imports;

import com.financeassistant.bankimport.emailconfig.EmailConfig;
import com.financeassistant.bankimport.emailconfig.EmailConfigRepository;
import com.financeassistant.bankimport.emailconfig.EmailConfigService;
import com.financeassistant.bankimport.imports.dto.StatementImportResponse;
import com.financeassistant.bankimport.parser.ParserRegistry;
import com.financeassistant.bankimport.parser.RawStatementRow;
import com.financeassistant.bankimport.parser.StatementParser;
import com.financeassistant.bankimport.scanner.EmailScannerService;
import com.financeassistant.common.grpc.BatchImportRequest;
import com.financeassistant.common.grpc.BatchImportResponse;
import com.financeassistant.common.grpc.TransactionImportServiceGrpc;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StatementImportServiceTest {

    @Mock
    private EmailConfigRepository emailConfigRepository;

    @Mock
    private EmailConfigService emailConfigService;

    @Mock
    private EmailScannerService emailScannerService;

    @Mock
    private ParserRegistry parserRegistry;

    @Mock
    private StatementImportRepository importRepository;

    @Mock
    private TransactionImportServiceGrpc.TransactionImportServiceBlockingStub financeStub;

    @InjectMocks
    private StatementImportService service;

    private UUID userId;
    private UUID configId;
    private EmailConfig enabledConfig;
    private EmailConfig disabledConfig;
    private StatementParser mockParser;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        configId = UUID.randomUUID();

        enabledConfig = EmailConfig.builder()
                .id(configId).userId(userId).bankName("TPBank")
                .emailAddress("user@gmail.com").appPassword("enc")
                .subjectPattern("Sao ke").enabled(true).build();

        disabledConfig = EmailConfig.builder()
                .id(UUID.randomUUID()).userId(userId).bankName("TPBank")
                .emailAddress("other@gmail.com").appPassword("enc")
                .subjectPattern("Statement").enabled(false).build();

        mockParser = mock(StatementParser.class);

        // Inject @GrpcClient stub via ReflectionTestUtils (field injection bypasses constructor)
        ReflectionTestUtils.setField(service, "financeStub", financeStub);
        ReflectionTestUtils.setField(service, "serviceKey", "test-service-key");
    }

    @Test
    void triggerForUserRunsImportForEachEnabledConfigSkipsDisabled() {
        when(emailConfigRepository.findByUserId(userId))
                .thenReturn(List.of(enabledConfig, disabledConfig));

        StatementImport pendingRecord = StatementImport.builder()
                .id(UUID.randomUUID()).userId(userId).status(ImportStatus.PENDING).build();
        when(importRepository.save(any())).thenReturn(pendingRecord);
        when(parserRegistry.getParser("TPBank")).thenReturn(Optional.of(mockParser));
        when(emailConfigService.decryptPassword(any())).thenReturn("plain-pass");
        when(emailScannerService.scanForPdfAttachments(any(), anyString())).thenReturn(List.of());

        List<StatementImportResponse> results = service.triggerForUser(userId);

        // Only one import triggered (disabled config skipped)
        assertThat(results).hasSize(1);
        verify(emailScannerService, times(1)).scanForPdfAttachments(any(), anyString());
    }

    @Test
    void triggerForConfigRunsImportForSpecifiedConfigOnly() {
        when(emailConfigRepository.findByIdAndUserId(configId, userId))
                .thenReturn(Optional.of(enabledConfig));

        StatementImport pendingRecord = StatementImport.builder()
                .id(UUID.randomUUID()).userId(userId).status(ImportStatus.PENDING).build();
        when(importRepository.save(any())).thenReturn(pendingRecord);
        when(parserRegistry.getParser("TPBank")).thenReturn(Optional.of(mockParser));
        when(emailConfigService.decryptPassword(any())).thenReturn("plain-pass");
        when(emailScannerService.scanForPdfAttachments(any(), anyString())).thenReturn(List.of());

        StatementImportResponse result = service.triggerForConfig(userId, configId);

        assertThat(result).isNotNull();
        verify(emailScannerService, times(1)).scanForPdfAttachments(any(), anyString());
    }

    @Test
    void triggerForConfigThrowsWhenConfigNotFound() {
        when(emailConfigRepository.findByIdAndUserId(configId, userId))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.triggerForConfig(userId, configId))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Email config not found");
    }

    @Test
    void successfulImportSavesStatementImportWithStatusSuccess() {
        StatementImport pendingRecord = StatementImport.builder()
                .id(UUID.randomUUID()).userId(userId).status(ImportStatus.PENDING).build();
        when(importRepository.save(any())).thenReturn(pendingRecord);
        when(parserRegistry.getParser("TPBank")).thenReturn(Optional.of(mockParser));
        when(emailConfigService.decryptPassword(any())).thenReturn("plain-pass");

        byte[] fakePdf = new byte[]{1, 2, 3};
        when(emailScannerService.scanForPdfAttachments(any(), anyString()))
                .thenReturn(List.of(fakePdf));

        RawStatementRow row = new RawStatementRow(
                LocalDate.now(), BigDecimal.valueOf(100_000), "EXPENSE", "Test", "REF001");
        when(mockParser.parse(fakePdf)).thenReturn(List.of(row));

        BatchImportResponse grpcResponse = BatchImportResponse.newBuilder()
                .setImportedCount(1).setMergedCount(0).build();
        when(financeStub.batchImport(any(BatchImportRequest.class))).thenReturn(grpcResponse);

        service.runImport(userId, enabledConfig);

        // Save called twice: once for PENDING, once for final status
        verify(importRepository, times(2)).save(any());
        assertThat(pendingRecord.getStatus()).isEqualTo(ImportStatus.SUCCESS);
        assertThat(pendingRecord.getImportedCount()).isEqualTo(1);
    }

    @Test
    void noPdfsFoundSavesSuccessWithMessage() {
        StatementImport pendingRecord = StatementImport.builder()
                .id(UUID.randomUUID()).userId(userId).status(ImportStatus.PENDING).build();
        when(importRepository.save(any())).thenReturn(pendingRecord);
        when(parserRegistry.getParser("TPBank")).thenReturn(Optional.of(mockParser));
        when(emailConfigService.decryptPassword(any())).thenReturn("plain-pass");
        when(emailScannerService.scanForPdfAttachments(any(), anyString())).thenReturn(List.of());

        service.runImport(userId, enabledConfig);

        assertThat(pendingRecord.getStatus()).isEqualTo(ImportStatus.SUCCESS);
        assertThat(pendingRecord.getErrorMessage()).isEqualTo("No PDF attachments found");
        verify(financeStub, never()).batchImport(any());
    }

    @Test
    void grpcResponseWithErrorsSavesPartialStatus() {
        StatementImport pendingRecord = StatementImport.builder()
                .id(UUID.randomUUID()).userId(userId).status(ImportStatus.PENDING).build();
        when(importRepository.save(any())).thenReturn(pendingRecord);
        when(parserRegistry.getParser("TPBank")).thenReturn(Optional.of(mockParser));
        when(emailConfigService.decryptPassword(any())).thenReturn("plain-pass");

        byte[] fakePdf = new byte[]{1, 2, 3};
        when(emailScannerService.scanForPdfAttachments(any(), anyString()))
                .thenReturn(List.of(fakePdf));

        RawStatementRow row = new RawStatementRow(
                LocalDate.now(), BigDecimal.valueOf(50_000), "EXPENSE", "Cafe", "REF002");
        when(mockParser.parse(fakePdf)).thenReturn(List.of(row));

        BatchImportResponse grpcResponse = BatchImportResponse.newBuilder()
                .setImportedCount(0).setMergedCount(0)
                .addErrors("Duplicate transaction skipped")
                .build();
        when(financeStub.batchImport(any(BatchImportRequest.class))).thenReturn(grpcResponse);

        service.runImport(userId, enabledConfig);

        assertThat(pendingRecord.getStatus()).isEqualTo(ImportStatus.PARTIAL);
        assertThat(pendingRecord.getErrorMessage()).contains("Duplicate transaction skipped");
    }

    @Test
    void emailScanThrowsSavesFailedStatus() {
        StatementImport pendingRecord = StatementImport.builder()
                .id(UUID.randomUUID()).userId(userId).status(ImportStatus.PENDING).build();
        when(importRepository.save(any())).thenReturn(pendingRecord);
        when(parserRegistry.getParser("TPBank")).thenReturn(Optional.of(mockParser));
        when(emailConfigService.decryptPassword(any())).thenReturn("plain-pass");
        when(emailScannerService.scanForPdfAttachments(any(), anyString()))
                .thenThrow(new RuntimeException("IMAP connection refused"));

        service.runImport(userId, enabledConfig);

        assertThat(pendingRecord.getStatus()).isEqualTo(ImportStatus.FAILED);
        assertThat(pendingRecord.getErrorMessage()).contains("IMAP connection refused");
    }

    @Test
    void listForUserDelegatesToRepositoryAndMapsToResponse() {
        StatementImport record1 = StatementImport.builder()
                .id(UUID.randomUUID()).userId(userId).status(ImportStatus.SUCCESS).build();
        StatementImport record2 = StatementImport.builder()
                .id(UUID.randomUUID()).userId(userId).status(ImportStatus.FAILED).build();
        when(importRepository.findByUserIdOrderByImportedAtDesc(userId))
                .thenReturn(List.of(record1, record2));

        List<StatementImportResponse> results = service.listForUser(userId);

        assertThat(results).hasSize(2);
        assertThat(results.get(0).status()).isEqualTo(ImportStatus.SUCCESS);
        assertThat(results.get(1).status()).isEqualTo(ImportStatus.FAILED);
    }
}
