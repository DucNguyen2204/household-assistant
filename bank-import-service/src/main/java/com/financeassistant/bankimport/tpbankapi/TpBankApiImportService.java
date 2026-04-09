package com.financeassistant.bankimport.tpbankapi;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.financeassistant.bankimport.imports.ImportSource;
import com.financeassistant.bankimport.imports.ImportStatus;
import com.financeassistant.bankimport.imports.StatementImport;
import com.financeassistant.bankimport.imports.StatementImportRepository;
import com.financeassistant.bankimport.imports.dto.StatementImportResponse;
import com.financeassistant.bankimport.parser.RawStatementRow;
import com.financeassistant.bankimport.tpbankapi.client.TpBankApiClient;
import com.financeassistant.bankimport.tpbankapi.client.TpBankApiClientFactory;
import com.financeassistant.bankimport.tpbankapi.dto.TpBankTransactionInfo;
import com.financeassistant.common.grpc.BatchImportRequest;
import com.financeassistant.common.grpc.BatchImportResponse;
import com.financeassistant.common.grpc.ImportRow;
import com.financeassistant.common.grpc.TransactionImportServiceGrpc;
import net.devh.boot.grpc.client.inject.GrpcClient;

@Service
@RequiredArgsConstructor
public class TpBankApiImportService {

    private static final Logger log = LoggerFactory.getLogger(TpBankApiImportService.class);
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final int DEFAULT_DAYS = 30;

    private final TpBankApiConfigRepository configRepository;
    private final TpBankApiConfigService configService;
    private final StatementImportRepository importRepository;
    private final TpBankApiClientFactory clientFactory;

    @GrpcClient("finance-service")
    private TransactionImportServiceGrpc.TransactionImportServiceBlockingStub financeStub;

    @Value("${service.key}")
    private String serviceKey;

    // Caches one client per config so the access token survives across calls
    private final Map<UUID, TpBankApiClient> clientCache = new ConcurrentHashMap<>();

    public List<StatementImportResponse> triggerForHousehold(UUID userId, UUID householdId) {
        return configRepository.findByHouseholdId(householdId).stream()
                .filter(TpBankApiConfig::isEnabled)
                .map(c -> runImport(userId, c))
                .toList();
    }

    public StatementImportResponse triggerForConfig(UUID userId, UUID householdId, UUID configId) {
        TpBankApiConfig config = configRepository.findByIdAndHouseholdId(configId, householdId)
                .orElseThrow(() -> new RuntimeException("TPBank API config not found"));
        return runImport(userId, config);
    }

    public StatementImportResponse runImport(UUID userId, TpBankApiConfig config) {
        StatementImport record = StatementImport.builder()
                .userId(userId)
                .tpbankConfigId(config.getId())
                .accountNumber(config.getAccountNo())
                .importSource(ImportSource.TPBANK_API)
                .status(ImportStatus.PENDING)
                .build();
        record = importRepository.save(record);

        try {
            TpBankApiClient client = getOrCreateClient(config);
            List<TpBankTransactionInfo> transactions = client.getTransactionHistory(DEFAULT_DAYS, 1, 400);

            if (transactions.isEmpty()) {
                record.setStatus(ImportStatus.SUCCESS);
                record.setErrorMessage("No transactions found in the last " + DEFAULT_DAYS + " days");
                return StatementImportResponse.from(importRepository.save(record));
            }

            List<RawStatementRow> rows = transactions.stream()
                    .map(this::toRawRow)
                    .toList();

            BatchImportRequest grpcRequest = buildGrpcRequest(userId, config.getHouseholdId(), rows);
            BatchImportResponse grpcResponse = financeStub.batchImport(grpcRequest);

            record.setTransactionCount(transactions.size());
            record.setImportedCount(grpcResponse.getImportedCount());
            record.setMergedCount(grpcResponse.getMergedCount());
            record.setPeriodStart(rows.stream().map(RawStatementRow::date).min(Comparator.naturalOrder()).orElse(null));
            record.setPeriodEnd(rows.stream().map(RawStatementRow::date).max(Comparator.naturalOrder()).orElse(null));
            record.setStatus(grpcResponse.getErrorsList().isEmpty() ? ImportStatus.SUCCESS : ImportStatus.PARTIAL);
            if (!grpcResponse.getErrorsList().isEmpty()) {
                record.setErrorMessage(String.join("; ", grpcResponse.getErrorsList()));
            }

            config.setLastSyncedAt(Instant.now());
            configRepository.save(config);

        } catch (Exception e) {
            log.error("TPBank API import failed for config {}: {}", config.getId(), e.getMessage());
            record.setStatus(ImportStatus.FAILED);
            record.setErrorMessage(e.getMessage());
            clientCache.remove(config.getId()); // force re-auth on next attempt
        }

        return StatementImportResponse.from(importRepository.save(record));
    }

    /** Evict cached client when credentials change so the next call re-authenticates. */
    public void evictClient(UUID configId) {
        clientCache.remove(configId);
    }

    private TpBankApiClient getOrCreateClient(TpBankApiConfig config) {
        return clientCache.computeIfAbsent(config.getId(), id -> {
            String username = configService.decryptUsername(config);
            String password = configService.decryptPassword(config);
            return clientFactory.create(username, password, config.getDeviceId(), config.getAccountNo());
        });
    }

    private RawStatementRow toRawRow(TpBankTransactionInfo tx) {
        LocalDate date = LocalDate.parse(tx.bookingDate(), DATE_FMT);
        BigDecimal amount = new BigDecimal(tx.amount());
        String type = "CRDT".equals(tx.creditDebitIndicator()) ? "INCOME" : "EXPENSE";
        return new RawStatementRow(date, amount, type, tx.description(), tx.id());
    }

    private BatchImportRequest buildGrpcRequest(UUID userId, UUID householdId, List<RawStatementRow> rows) {
        BatchImportRequest.Builder builder = BatchImportRequest.newBuilder()
                .setUserId(userId.toString())
                .setHouseholdId(householdId.toString())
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
