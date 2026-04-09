package com.financeassistant.bankimport.tpbankapi.dto;

import jakarta.validation.constraints.NotBlank;

public record TpBankApiConfigRequest(
        @NotBlank String accountNo,
        @NotBlank String username,
        String password,     // blank on update = keep existing
        @NotBlank String deviceId,
        Boolean enabled
) {}
