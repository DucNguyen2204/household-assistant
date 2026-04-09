package com.financeassistant.gateway.filter;

import java.util.Date;
import java.util.UUID;

import javax.crypto.SecretKey;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.test.util.ReflectionTestUtils;
import reactor.core.publisher.Mono;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtAuthGatewayFilterTest {

    // base64 of "test-secret-key-must-be-at-least-32-chars"
    private static final String TEST_SECRET =
            "dGVzdC1zZWNyZXQta2V5LW11c3QtYmUtYXQtbGVhc3QtMzItY2hhcnM=";
    private static final String TEST_USER_ID = UUID.randomUUID().toString();
    private static final String TEST_HOUSEHOLD_ID = UUID.randomUUID().toString();

    private JwtAuthGatewayFilter jwtAuthGatewayFilter;
    private SecretKey secretKey;

    @BeforeEach
    void setUp() {
        jwtAuthGatewayFilter = new JwtAuthGatewayFilter();
        ReflectionTestUtils.setField(jwtAuthGatewayFilter, "jwtSecret", TEST_SECRET);
        // Gateway now uses Decoders.BASE64.decode() — key must be built the same way
        secretKey = Keys.hmacShaKeyFor(Decoders.BASE64.decode(TEST_SECRET));
    }

    private String buildToken(String userId, String type, Date expiry) {
        return Jwts.builder()
                .subject(userId)
                .claim("type", type)
                .expiration(expiry)
                .signWith(secretKey)
                .compact();
    }

    private String buildTokenWithHousehold(String userId, String householdId, String type, Date expiry) {
        return Jwts.builder()
                .subject(userId)
                .claim("type", type)
                .claim("householdId", householdId)
                .claim("role", "PARENT")
                .expiration(expiry)
                .signWith(secretKey)
                .compact();
    }

    private GatewayFilter filter() {
        return jwtAuthGatewayFilter.apply(new JwtAuthGatewayFilter.Config());
    }

    @Test
    void validAccessToken_forwardsUserIdHeader() {
        String token = buildToken(TEST_USER_ID, "access", futureDate());
        var exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/v1/transactions")
                        .header("Authorization", "Bearer " + token)
                        .build());

        final String[] capturedUserId = {null};
        filter().filter(exchange, ex -> {
            capturedUserId[0] = ex.getRequest().getHeaders().getFirst("X-User-Id");
            return Mono.empty();
        }).block();

        assertEquals(TEST_USER_ID, capturedUserId[0]);
    }

    @Test
    void validAccessToken_withHousehold_forwardsAllThreeHeaders() {
        String token = buildTokenWithHousehold(TEST_USER_ID, TEST_HOUSEHOLD_ID, "access", futureDate());
        var exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/v1/household")
                        .header("Authorization", "Bearer " + token)
                        .build());

        final String[] userId = {null}, householdId = {null}, role = {null};
        filter().filter(exchange, ex -> {
            userId[0] = ex.getRequest().getHeaders().getFirst("X-User-Id");
            householdId[0] = ex.getRequest().getHeaders().getFirst("X-Household-Id");
            role[0] = ex.getRequest().getHeaders().getFirst("X-User-Role");
            return Mono.empty();
        }).block();

        assertEquals(TEST_USER_ID, userId[0]);
        assertEquals(TEST_HOUSEHOLD_ID, householdId[0]);
        assertEquals("PARENT", role[0]);
    }

    @Test
    void validAccessToken_noHousehold_doesNotInjectHouseholdHeaders() {
        String token = buildToken(TEST_USER_ID, "access", futureDate());
        var exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/v1/transactions")
                        .header("Authorization", "Bearer " + token)
                        .build());

        final String[] householdId = {null}, role = {null};
        filter().filter(exchange, ex -> {
            householdId[0] = ex.getRequest().getHeaders().getFirst("X-Household-Id");
            role[0] = ex.getRequest().getHeaders().getFirst("X-User-Role");
            return Mono.empty();
        }).block();

        assertNull(householdId[0]);
        assertNull(role[0]);
    }

    @Test
    void missingAuthorizationHeader_returns401() {
        var exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/v1/transactions").build());

        filter().filter(exchange, ex -> Mono.empty()).block();

        assertEquals(HttpStatus.UNAUTHORIZED, exchange.getResponse().getStatusCode());
    }

    @Test
    void missingBearerPrefix_returns401() {
        String token = buildToken(TEST_USER_ID, "access", futureDate());
        var exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/v1/transactions")
                        .header("Authorization", token)
                        .build());

        filter().filter(exchange, ex -> Mono.empty()).block();

        assertEquals(HttpStatus.UNAUTHORIZED, exchange.getResponse().getStatusCode());
    }

    @Test
    void expiredToken_returns401() {
        String token = buildToken(TEST_USER_ID, "access", pastDate());
        var exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/v1/transactions")
                        .header("Authorization", "Bearer " + token)
                        .build());

        filter().filter(exchange, ex -> Mono.empty()).block();

        assertEquals(HttpStatus.UNAUTHORIZED, exchange.getResponse().getStatusCode());
    }

    @Test
    void refreshToken_returns401() {
        String token = buildToken(TEST_USER_ID, "refresh", futureDate());
        var exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/v1/transactions")
                        .header("Authorization", "Bearer " + token)
                        .build());

        filter().filter(exchange, ex -> Mono.empty()).block();

        assertEquals(HttpStatus.UNAUTHORIZED, exchange.getResponse().getStatusCode());
    }

    @Test
    void tamperedSignature_returns401() {
        String token = buildToken(TEST_USER_ID, "access", futureDate());
        String tampered = token.substring(0, token.lastIndexOf('.') + 1) + "invalidsignature";
        var exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/v1/transactions")
                        .header("Authorization", "Bearer " + tampered)
                        .build());

        filter().filter(exchange, ex -> Mono.empty()).block();

        assertEquals(HttpStatus.UNAUTHORIZED, exchange.getResponse().getStatusCode());
    }

    @Test
    void optionsPreflightRequest_passesThrough() {
        var request = MockServerHttpRequest.options("/api/v1/transactions")
                .header("Origin", "http://localhost:3000")
                .header("Access-Control-Request-Method", "POST")
                .build();
        var exchange = MockServerWebExchange.from(request);

        final boolean[] chainCalled = {false};
        filter().filter(exchange, ex -> {
            chainCalled[0] = true;
            return Mono.empty();
        }).block();

        assertNull(exchange.getResponse().getStatusCode());
        assertTrue(chainCalled[0]);
    }

    private Date futureDate() {
        return new Date(System.currentTimeMillis() + 3_600_000L);
    }

    private Date pastDate() {
        return new Date(System.currentTimeMillis() - 3_600_000L);
    }
}
