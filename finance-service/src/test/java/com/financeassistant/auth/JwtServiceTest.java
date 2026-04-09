package com.financeassistant.auth;

import java.util.UUID;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.financeassistant.user.User;

import static org.assertj.core.api.Assertions.assertThat;

class JwtServiceTest {

    // base64 of "test-secret-key-must-be-at-least-32-chars"
    private static final String TEST_SECRET =
            "dGVzdC1zZWNyZXQta2V5LW11c3QtYmUtYXQtbGVhc3QtMzItY2hhcnM=";

    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService(TEST_SECRET, 900_000L, 604_800_000L);
    }

    @Test
    void generateAccessToken_usesUserIdAsSubject() {
        User user = userWithNoHousehold();
        String token = jwtService.generateAccessToken(user);
        assertThat(jwtService.extractUserId(token)).isEqualTo(user.getId().toString());
    }

    @Test
    void generateAccessToken_embedsHouseholdId_whenPresent() {
        UUID householdId = UUID.randomUUID();
        User user = userWithHousehold(householdId);
        String token = jwtService.generateAccessToken(user);

        Claims claims = parseClaims(token);
        assertThat(claims.get("householdId", String.class)).isEqualTo(householdId.toString());
        assertThat(claims.get("role", String.class)).isEqualTo("PARENT");
    }

    @Test
    void generateAccessToken_omitsHouseholdClaims_whenNoHousehold() {
        User user = userWithNoHousehold();
        String token = jwtService.generateAccessToken(user);

        Claims claims = parseClaims(token);
        assertThat(claims.get("householdId", String.class)).isNull();
        assertThat(claims.get("role", String.class)).isNull();
    }

    @Test
    void generateRefreshToken_usesUserIdAsSubject() {
        User user = userWithNoHousehold();
        String token = jwtService.generateRefreshToken(user);
        assertThat(jwtService.extractUserId(token)).isEqualTo(user.getId().toString());
    }

    @Test
    void isAccessToken_returnsTrueForAccessToken() {
        String token = jwtService.generateAccessToken(userWithNoHousehold());
        assertThat(jwtService.isAccessToken(token)).isTrue();
        assertThat(jwtService.isRefreshToken(token)).isFalse();
    }

    @Test
    void isRefreshToken_returnsTrueForRefreshToken() {
        String token = jwtService.generateRefreshToken(userWithNoHousehold());
        assertThat(jwtService.isRefreshToken(token)).isTrue();
        assertThat(jwtService.isAccessToken(token)).isFalse();
    }

    @Test
    void isTokenValid_freshToken_returnsTrue() {
        String token = jwtService.generateAccessToken(userWithNoHousehold());
        assertThat(jwtService.isTokenValid(token)).isTrue();
    }

    @Test
    void isTokenValid_expiredToken_returnsFalse() {
        JwtService shortLived = new JwtService(TEST_SECRET, 1L, 1L);
        String token = shortLived.generateAccessToken(userWithNoHousehold());

        try { Thread.sleep(10); } catch (InterruptedException ignored) {}

        assertThat(shortLived.isTokenValid(token)).isFalse();
    }

    @Test
    void isTokenValid_malformedToken_returnsFalse() {
        assertThat(jwtService.isTokenValid("not.a.valid.token")).isFalse();
    }

    // --- helpers ---

    private User userWithNoHousehold() {
        return User.builder()
                .id(UUID.randomUUID())
                .email("test@example.com")
                .passwordHash("hash")
                .displayName("Test User")
                .build();
    }

    private User userWithHousehold(UUID householdId) {
        User user = userWithNoHousehold();
        user.setHouseholdId(householdId);
        return user;
    }

    private Claims parseClaims(String token) {
        return Jwts.parser()
                .verifyWith(Keys.hmacShaKeyFor(Decoders.BASE64.decode(TEST_SECRET)))
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
