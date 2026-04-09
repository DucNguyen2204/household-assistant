package com.financeassistant.bankimport.imports;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "statement_imports")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StatementImport {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "email_config_id")
    private UUID emailConfigId;

    @Column(name = "tpbank_config_id")
    private UUID tpbankConfigId;

    @Enumerated(EnumType.STRING)
    @Column(name = "import_source", nullable = false, length = 20)
    @Builder.Default
    private ImportSource importSource = ImportSource.EMAIL_PDF;

    @Column(name = "account_number", length = 30)
    private String accountNumber;

    @Column(name = "period_start")
    private LocalDate periodStart;

    @Column(name = "period_end")
    private LocalDate periodEnd;

    @Column(name = "imported_at", nullable = false, updatable = false)
    @Builder.Default
    private Instant importedAt = Instant.now();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private ImportStatus status = ImportStatus.PENDING;

    @Column(name = "transaction_count", nullable = false)
    @Builder.Default
    private int transactionCount = 0;

    @Column(name = "imported_count", nullable = false)
    @Builder.Default
    private int importedCount = 0;

    @Column(name = "merged_count", nullable = false)
    @Builder.Default
    private int mergedCount = 0;

    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;
}
