package com.financeassistant.household.identity.dto;

import java.time.Instant;
import java.util.UUID;

import com.financeassistant.household.identity.HouseholdMember;

public record MemberResponse(
        UUID userId,
        String displayName,
        String avatarUrl,
        Instant joinedAt
) {
    public static MemberResponse from(HouseholdMember m) {
        return new MemberResponse(m.getUserId(), m.getDisplayName(), m.getAvatarUrl(), m.getJoinedAt());
    }
}
