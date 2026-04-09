package com.financeassistant.bankimport.emailconfig.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record EmailConfigRequest(
        @NotBlank String bankName,
        @NotBlank @Email String emailAddress,
        @NotBlank String appPassword,
        @NotBlank String subjectPattern,
        String imapHost,
        Integer imapPort,
        Boolean enabled
) {}
