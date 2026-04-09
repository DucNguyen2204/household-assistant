package com.financeassistant.household.identity;

import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

public class HouseholdMemberId implements Serializable {

    private UUID household;
    private UUID userId;

    public HouseholdMemberId() {}

    public HouseholdMemberId(UUID household, UUID userId) {
        this.household = household;
        this.userId = userId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof HouseholdMemberId other)) return false;
        return Objects.equals(household, other.household) && Objects.equals(userId, other.userId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(household, userId);
    }
}
