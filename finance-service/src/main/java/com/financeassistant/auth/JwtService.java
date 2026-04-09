package com.financeassistant.auth;

import java.util.Date;
import java.util.UUID;

import javax.crypto.SecretKey;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.financeassistant.user.User;

@Service
public class JwtService {

    private static final String CLAIM_TYPE = "type";
    private static final String CLAIM_HOUSEHOLD_ID = "householdId";
    private static final String CLAIM_ROLE = "role";
    private static final String TYPE_ACCESS = "access";
    private static final String TYPE_REFRESH = "refresh";
    private static final String ROLE_PARENT = "PARENT";

    private final SecretKey signingKey;
    private final long accessExpiryMs;
    private final long refreshExpiryMs;

    public JwtService(
            @Value("${jwt.secret}") String secret,
            @Value("${jwt.access-expiry-ms}") long accessExpiryMs,
            @Value("${jwt.refresh-expiry-ms}") long refreshExpiryMs) {
        this.signingKey = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret));
        this.accessExpiryMs = accessExpiryMs;
        this.refreshExpiryMs = refreshExpiryMs;
    }

    public String generateAccessToken(User user) {
        long now = System.currentTimeMillis();
        var builder = Jwts.builder()
                .subject(user.getId().toString())
                .claim(CLAIM_TYPE, TYPE_ACCESS);

        if (user.getHouseholdId() != null) {
            builder.claim(CLAIM_HOUSEHOLD_ID, user.getHouseholdId().toString())
                   .claim(CLAIM_ROLE, ROLE_PARENT);
        }

        return builder
                .issuedAt(new Date(now))
                .expiration(new Date(now + accessExpiryMs))
                .signWith(signingKey)
                .compact();
    }

    public String generateRefreshToken(User user) {
        return buildToken(user.getId().toString(), TYPE_REFRESH, refreshExpiryMs);
    }

    public boolean isAccessToken(String token) {
        return TYPE_ACCESS.equals(extractClaim(token, CLAIM_TYPE));
    }

    public boolean isRefreshToken(String token) {
        return TYPE_REFRESH.equals(extractClaim(token, CLAIM_TYPE));
    }

    /** Returns the userId UUID string embedded as the JWT subject. */
    public String extractUserId(String token) {
        return parseClaims(token).getSubject();
    }

    public boolean isTokenValid(String token) {
        try {
            return !parseClaims(token).getExpiration().before(new Date());
        } catch (Exception e) {
            return false;
        }
    }

    private String buildToken(String subject, String type, long expiryMs) {
        long now = System.currentTimeMillis();
        return Jwts.builder()
                .subject(subject)
                .claim(CLAIM_TYPE, type)
                .issuedAt(new Date(now))
                .expiration(new Date(now + expiryMs))
                .signWith(signingKey)
                .compact();
    }

    private String extractClaim(String token, String claimName) {
        return parseClaims(token).get(claimName, String.class);
    }

    private Claims parseClaims(String token) {
        return Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
