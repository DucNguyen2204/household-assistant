package com.financeassistant.bankimport.tpbankapi;

import java.util.List;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class TpBankApiSyncJob {

    private static final Logger log = LoggerFactory.getLogger(TpBankApiSyncJob.class);

    private final TpBankApiConfigRepository configRepository;
    private final TpBankApiImportService importService;

    @Scheduled(cron = "0 0 3 * * *")
    public void syncAll() {
        List<TpBankApiConfig> configs = configRepository.findByEnabledTrue();
        log.info("TPBank API sync job started — {} enabled configs", configs.size());

        for (TpBankApiConfig config : configs) {
            try {
                importService.runImport(config.getUserId(), config);
                log.info("Synced config {} for household {}", config.getId(), config.getHouseholdId());
            } catch (Exception e) {
                log.error("Sync failed for config {}: {}", config.getId(), e.getMessage());
            }
        }

        log.info("TPBank API sync job completed");
    }
}
