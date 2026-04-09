package com.financeassistant.household.identity.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.financeassistant.household.identity.Household;

public record HouseholdResponse(
        UUID id,
        String name,
        String inviteCode,
        Instant createdAt,
        List<MemberResponse> members,
        List<ChildProfileResponse> children
) {
    public static HouseholdResponse from(Household h) {
        return new HouseholdResponse(
                h.getId(),
                h.getName(),
                h.getInviteCode(),
                h.getCreatedAt(),
                h.getMembers().stream().map(MemberResponse::from).toList(),
                h.getChildren().stream().map(ChildProfileResponse::from).toList()
        );
    }
}
