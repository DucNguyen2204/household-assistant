package com.financeassistant.gateway.config;

import com.financeassistant.gateway.filter.JwtAuthGatewayFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@RequiredArgsConstructor
public class RouteConfig {

    private final JwtAuthGatewayFilter jwtAuthGatewayFilter;

    @Value("${services.finance.url}")
    private String financeServiceUrl;

    @Value("${services.bank-import.url}")
    private String bankImportServiceUrl;

    @Value("${services.household.url}")
    private String householdServiceUrl;

    @Value("${services.shopping.url}")
    private String shoppingServiceUrl;

    @Value("${services.notification.url}")
    private String notificationServiceUrl;

    @Bean
    public RouteLocator routes(RouteLocatorBuilder builder) {
        JwtAuthGatewayFilter.Config authConfig = new JwtAuthGatewayFilter.Config();

        return builder.routes()

                // Auth endpoints — no JWT required
                .route("finance-auth", r -> r
                        .path("/api/v1/auth/**")
                        .uri(financeServiceUrl))

                // Finance service — JWT required
                .route("finance-transactions", r -> r
                        .path("/api/v1/transactions/**")
                        .filters(f -> f.filter(jwtAuthGatewayFilter.apply(authConfig)))
                        .uri(financeServiceUrl))

                .route("finance-accounts", r -> r
                        .path("/api/v1/accounts/**")
                        .filters(f -> f.filter(jwtAuthGatewayFilter.apply(authConfig)))
                        .uri(financeServiceUrl))

                .route("finance-categories", r -> r
                        .path("/api/v1/categories/**")
                        .filters(f -> f.filter(jwtAuthGatewayFilter.apply(authConfig)))
                        .uri(financeServiceUrl))

                .route("finance-budgets", r -> r
                        .path("/api/v1/budgets/**")
                        .filters(f -> f.filter(jwtAuthGatewayFilter.apply(authConfig)))
                        .uri(financeServiceUrl))

                .route("finance-analytics", r -> r
                        .path("/api/v1/analytics/**")
                        .filters(f -> f.filter(jwtAuthGatewayFilter.apply(authConfig)))
                        .uri(financeServiceUrl))

                .route("finance-goals", r -> r
                        .path("/api/v1/goals/**")
                        .filters(f -> f.filter(jwtAuthGatewayFilter.apply(authConfig)))
                        .uri(financeServiceUrl))

                .route("finance-recommendations", r -> r
                        .path("/api/v1/recommendations/**")
                        .filters(f -> f.filter(jwtAuthGatewayFilter.apply(authConfig)))
                        .uri(financeServiceUrl))

                .route("finance-dashboard", r -> r
                        .path("/api/v1/dashboard/**")
                        .filters(f -> f.filter(jwtAuthGatewayFilter.apply(authConfig)))
                        .uri(financeServiceUrl))

                .route("finance-ai", r -> r
                        .path("/api/v1/ai/**")
                        .filters(f -> f.filter(jwtAuthGatewayFilter.apply(authConfig)))
                        .uri(financeServiceUrl))

                // Bank import service — JWT required
                .route("bank-import-email-configs", r -> r
                        .path("/api/v1/email-configs/**")
                        .filters(f -> f.filter(jwtAuthGatewayFilter.apply(authConfig)))
                        .uri(bankImportServiceUrl))

                .route("bank-import-imports", r -> r
                        .path("/api/v1/bank-imports/**")
                        .filters(f -> f.filter(jwtAuthGatewayFilter.apply(authConfig)))
                        .uri(bankImportServiceUrl))

                .route("bank-import-statements", r -> r
                        .path("/api/v1/statements/**")
                        .filters(f -> f.filter(jwtAuthGatewayFilter.apply(authConfig)))
                        .uri(bankImportServiceUrl))

                // Household service — JWT required
                .route("household-household", r -> r
                        .path("/api/v1/household/**")
                        .filters(f -> f.filter(jwtAuthGatewayFilter.apply(authConfig)))
                        .uri(householdServiceUrl))

                .route("household-chores", r -> r
                        .path("/api/v1/chores/**")
                        .filters(f -> f.filter(jwtAuthGatewayFilter.apply(authConfig)))
                        .uri(householdServiceUrl))

                .route("household-calendar", r -> r
                        .path("/api/v1/calendar/**")
                        .filters(f -> f.filter(jwtAuthGatewayFilter.apply(authConfig)))
                        .uri(householdServiceUrl))

                // Shopping service — JWT required
                .route("shopping-lists", r -> r
                        .path("/api/v1/shopping/**")
                        .filters(f -> f.filter(jwtAuthGatewayFilter.apply(authConfig)))
                        .uri(shoppingServiceUrl))

                .route("shopping-tasks", r -> r
                        .path("/api/v1/tasks/**")
                        .filters(f -> f.filter(jwtAuthGatewayFilter.apply(authConfig)))
                        .uri(shoppingServiceUrl))

                // Notification service — JWT required
                .route("notifications", r -> r
                        .path("/api/v1/notifications/**")
                        .filters(f -> f.filter(jwtAuthGatewayFilter.apply(authConfig)))
                        .uri(notificationServiceUrl))

                .build();
    }
}
