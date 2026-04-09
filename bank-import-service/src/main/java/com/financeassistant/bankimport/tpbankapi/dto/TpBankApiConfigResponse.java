package com.financeassistant.bankimport.tpbankapi.dto;

import java.time.Instant;
import java.util.UUID;

import com.financeassistant.bankimport.tpbankapi.TpBankApiConfig;

public record TpBankApiConfigResponse(
        UUID id,
        UUID householdId,
        String accountNo,
        String deviceId,
        boolean enabled,
        Instant lastSyncedAt,
        Instant createdAt
) {
    public static TpBankApiConfigResponse from(TpBankApiConfig c) {
        return new TpBankApiConfigResponse(
                c.getId(), c.getHouseholdId(), c.getAccountNo(), c.getDeviceId(),
                c.isEnabled(), c.getLastSyncedAt(), c.getCreatedAt());
    }
}
