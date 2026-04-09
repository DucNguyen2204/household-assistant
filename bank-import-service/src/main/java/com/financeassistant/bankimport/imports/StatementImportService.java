package com.financeassistant.bankimport.imports;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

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
import com.financeassistant.common.grpc.ImportRow;
import com.financeassistant.common.grpc.TransactionImportServiceGrpc;
import net.devh.boot.grpc.client.inject.GrpcClient;

@Service
@RequiredArgsConstructor
public class StatementImportService {

    private static final Logger log = LoggerFactory.getLogger(StatementImportService.class);

    private final EmailConfigRepository emailConfigRepository;
    private final EmailConfigService emailConfigService;
    private final EmailScannerService emailScannerService;
    private final ParserRegistry parserRegistry;
    private final StatementImportRepository importRepository;

    @GrpcClient("finance-service")
    private TransactionImportServiceGrpc.TransactionImportServiceBlockingStub financeStub;

    @Value("${service.key}")
    private String serviceKey;

    public List<StatementImportResponse> listForUser(UUID userId) {
        return importRepository.findByUserIdOrderByImportedAtDesc(userId).stream()
                .map(StatementImportResponse::from)
                .toList();
    }

    public List<StatementImportResponse> triggerForUser(UUID userId) {
        List<EmailConfig> configs = emailConfigRepository.findByUserId(userId)
                .stream().filter(EmailConfig::isEnabled).toList();

        List<StatementImportResponse> results = new ArrayList<>();
        for (EmailConfig config : configs) {
            StatementImportResponse result = runImport(userId, config);
            results.add(result);
        }
        return results;
    }

    public StatementImportResponse triggerForConfig(UUID userId, UUID configId) {
        EmailConfig config = emailConfigRepository.findByIdAndUserId(configId, userId)
                .orElseThrow(() -> new RuntimeException("Email config not found"));
        return runImport(userId, config);
    }

    public StatementImportResponse runImport(UUID userId, EmailConfig config) {
        StatementImport record = StatementImport.builder()
                .userId(userId)
                .emailConfigId(config.getId())
                .status(ImportStatus.PENDING)
                .build();
        record = importRepository.save(record);

        try {
            StatementParser parser = parserRegistry.getParser(config.getBankName())
                    .orElseThrow(() -> new RuntimeException("No parser for bank: " + config.getBankName()));

            String password = emailConfigService.decryptPassword(config);
            List<byte[]> pdfs = emailScannerService.scanForPdfAttachments(config, password);

            if (pdfs.isEmpty()) {
                record.setStatus(ImportStatus.SUCCESS);
                record.setErrorMessage("No PDF attachments found");
                return StatementImportResponse.from(importRepository.save(record));
            }

            int totalImported = 0, totalMerged = 0, totalRows = 0;
            List<String> allErrors = new ArrayList<>();

            for (byte[] pdf : pdfs) {
                List<RawStatementRow> rows = parser.parse(pdf);
                totalRows += rows.size();

                if (rows.isEmpty()) continue;

                BatchImportRequest grpcRequest = buildGrpcRequest(userId, rows);
                BatchImportResponse grpcResponse = financeStub.batchImport(grpcRequest);

                totalImported += grpcResponse.getImportedCount();
                totalMerged += grpcResponse.getMergedCount();
                allErrors.addAll(grpcResponse.getErrorsList());
            }

            record.setTransactionCount(totalRows);
            record.setImportedCount(totalImported);
            record.setMergedCount(totalMerged);
            record.setStatus(allErrors.isEmpty() ? ImportStatus.SUCCESS : ImportStatus.PARTIAL);
            if (!allErrors.isEmpty()) {
                record.setErrorMessage(String.join("; ", allErrors));
            }

        } catch (Exception e) {
            log.error("Import failed for config {}: {}", config.getId(), e.getMessage());
            record.setStatus(ImportStatus.FAILED);
            record.setErrorMessage(e.getMessage());
        }

        return StatementImportResponse.from(importRepository.save(record));
    }

    private BatchImportRequest buildGrpcRequest(UUID userId, List<RawStatementRow> rows) {
        BatchImportRequest.Builder builder = BatchImportRequest.newBuilder()
                .setUserId(userId.toString())
                .setServiceKey(serviceKey);

        for (RawStatementRow row : rows) {
            builder.addRows(ImportRow.newBuilder()
                    .setDate(row.date().toString())
                    .setAmount(row.amount().toPlainString())
                    .setType(row.type())
                    .setDescription(row.description())
                    .setImportReference(row.importReference())
                    .setBankName("TPBank")
                    .build());
        }

        return builder.build();
    }
}
