package com.financeassistant.household.client;

import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * Calls finance-service internal API to update a user's householdId after they
 * join or create a household. This lets finance-service embed householdId in the
 * JWT on the user's next login or token refresh.
 */
@Component
public class FinanceServiceClient {

    private static final Logger log = LoggerFactory.getLogger(FinanceServiceClient.class);

    private final RestClient restClient;
    private final String serviceKey;

    public FinanceServiceClient(
            @Value("${services.finance.url}") String financeServiceUrl,
            @Value("${service.key}") String serviceKey) {
        this.restClient = RestClient.builder()
                .baseUrl(financeServiceUrl)
                .build();
        this.serviceKey = serviceKey;
    }

    public void updateUserHousehold(UUID userId, UUID householdId) {
        try {
            restClient.patch()
                    .uri("/internal/users/{userId}/household", userId)
                    .header("X-Service-Key", serviceKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(new UpdateUserHouseholdRequest(householdId))
                    .retrieve()
                    .toBodilessEntity();
        } catch (Exception e) {
            // Log but don't fail the household operation — user can get the householdId
            // embedded in their JWT by refreshing their token once finance-service recovers.
            log.error("Failed to update householdId on finance-service for user {}: {}", userId, e.getMessage());
            throw new RuntimeException("Failed to sync household with finance service", e);
        }
    }

    private record UpdateUserHouseholdRequest(UUID householdId) {}
}
