package com.financeassistant.account.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import com.financeassistant.account.Account;
import com.financeassistant.account.AccountType;

public record AccountResponse(
        UUID id,
        String name,
        AccountType type,
        BigDecimal initialBalance,
        String currency,
        Instant createdAt
) {
    public static AccountResponse from(Account account) {
        return new AccountResponse(
                account.getId(),
                account.getName(),
                account.getType(),
                account.getInitialBalance(),
                account.getCurrency(),
                account.getCreatedAt()
        );
    }
}
