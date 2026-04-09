package com.financeassistant.auth.dto;

import java.util.UUID;

public record AuthResponse(
        String accessToken,
        String refreshToken,
        UUID userId,
        UUID householdId,
        String email,
        String displayName
) {}
