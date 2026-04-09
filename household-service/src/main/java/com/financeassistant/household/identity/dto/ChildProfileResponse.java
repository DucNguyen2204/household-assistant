package com.financeassistant.household.identity.dto;

import java.time.LocalDate;
import java.util.UUID;

import com.financeassistant.household.identity.ChildProfile;

public record ChildProfileResponse(
        UUID id,
        UUID householdId,
        String name,
        LocalDate birthDate,
        String avatarUrl,
        int pointsBalance
) {
    public static ChildProfileResponse from(ChildProfile c) {
        return new ChildProfileResponse(
                c.getId(),
                c.getHousehold().getId(),
                c.getName(),
                c.getBirthDate(),
                c.getAvatarUrl(),
                c.getPointsBalance()
        );
    }
}
