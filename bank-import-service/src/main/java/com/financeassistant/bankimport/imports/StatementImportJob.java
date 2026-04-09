package com.financeassistant.bankimport.imports;

import java.util.List;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.financeassistant.bankimport.emailconfig.EmailConfig;
import com.financeassistant.bankimport.emailconfig.EmailConfigRepository;

@Component
@RequiredArgsConstructor
public class StatementImportJob {

    private static final Logger log = LoggerFactory.getLogger(StatementImportJob.class);

    private final EmailConfigRepository emailConfigRepository;
    private final StatementImportService statementImportService;

    // 2am on the 1st of every month
    @Scheduled(cron = "0 0 2 1 * *")
    public void runMonthlyImport() {
        log.info("Monthly bank statement import job started");

        List<EmailConfig> enabled = emailConfigRepository.findByEnabledTrue();
        log.info("Processing {} enabled email configs", enabled.size());

        for (EmailConfig config : enabled) {
            try {
                statementImportService.runImport(config.getUserId(), config);
            } catch (Exception e) {
                log.error("Scheduled import failed for config {}: {}", config.getId(), e.getMessage());
            }
        }

        log.info("Monthly bank statement import job completed");
    }
}
