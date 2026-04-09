package com.financeassistant.gateway.filter;

import javax.crypto.SecretKey;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.factory.AbstractGatewayFilterFactory;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

@Component
public class JwtAuthGatewayFilter extends AbstractGatewayFilterFactory<JwtAuthGatewayFilter.Config> {

    private static final Logger log = LoggerFactory.getLogger(JwtAuthGatewayFilter.class);
    private static final String BEARER_PREFIX = "Bearer ";
    private static final String CLAIM_TYPE = "type";
    private static final String CLAIM_HOUSEHOLD_ID = "householdId";
    private static final String CLAIM_ROLE = "role";
    private static final String ACCESS_TOKEN_TYPE = "access";

    @Value("${jwt.secret}")
    private String jwtSecret;

    public JwtAuthGatewayFilter() {
        super(Config.class);
    }

    @Override
    public GatewayFilter apply(Config config) {
        return (exchange, chain) -> {
            // Preflight requests must pass through — CORS filter handles them
            if (HttpMethod.OPTIONS.equals(exchange.getRequest().getMethod())) {
                return chain.filter(exchange);
            }

            String authHeader = exchange.getRequest().getHeaders().getFirst("Authorization");

            if (authHeader == null || !authHeader.startsWith(BEARER_PREFIX)) {
                return reject(exchange, "Missing or malformed Authorization header");
            }

            String token = authHeader.substring(BEARER_PREFIX.length());

            try {
                Claims claims = parseToken(token);

                if (!ACCESS_TOKEN_TYPE.equals(claims.get(CLAIM_TYPE, String.class))) {
                    return reject(exchange, "Not an access token");
                }

                String userId = claims.getSubject();
                String householdId = claims.get(CLAIM_HOUSEHOLD_ID, String.class);
                String role = claims.get(CLAIM_ROLE, String.class);

                ServerHttpRequest.Builder requestBuilder = exchange.getRequest().mutate()
                        .header("X-User-Id", userId);

                if (householdId != null) {
                    requestBuilder.header("X-Household-Id", householdId);
                }
                if (role != null) {
                    requestBuilder.header("X-User-Role", role);
                }

                return chain.filter(exchange.mutate().request(requestBuilder.build()).build());

            } catch (JwtException e) {
                log.debug("JWT validation failed: {}", e.getMessage());
                return reject(exchange, "Invalid token");
            }
        };
    }

    private Claims parseToken(String token) {
        SecretKey key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(jwtSecret));
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    private Mono<Void> reject(ServerWebExchange exchange, String reason) {
        log.debug("Gateway auth rejected: {}", reason);
        exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
        return exchange.getResponse().setComplete();
    }

    public static class Config {
        // no config fields needed
    }
}
