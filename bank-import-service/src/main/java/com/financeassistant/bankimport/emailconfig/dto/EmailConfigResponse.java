package com.financeassistant.bankimport.emailconfig.dto;

import com.financeassistant.bankimport.emailconfig.EmailConfig;

import java.time.Instant;
import java.util.UUID;

public record EmailConfigResponse(
        UUID id,
        String bankName,
        String emailAddress,
        String subjectPattern,
        String imapHost,
        int imapPort,
        boolean enabled,
        Instant createdAt
) {
    public static EmailConfigResponse from(EmailConfig c) {
        return new EmailConfigResponse(
                c.getId(), c.getBankName(), c.getEmailAddress(),
                c.getSubjectPattern(), c.getImapHost(), c.getImapPort(),
                c.isEnabled(), c.getCreatedAt());
    }
}
