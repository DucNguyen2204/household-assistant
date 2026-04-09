package com.financeassistant.recommendation;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class RecommendationGenerationJob {

    private final RecommendationEngine recommendationEngine;

    @Scheduled(cron = "0 5 1 * * *") // daily at 01:05 (after recurring transactions at 01:00)
    public void run() {
        log.info("RecommendationGenerationJob: starting daily generation");
        recommendationEngine.generateForAllUsers();
        log.info("RecommendationGenerationJob: complete");
    }
}
