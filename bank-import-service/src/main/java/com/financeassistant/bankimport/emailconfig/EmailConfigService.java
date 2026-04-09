package com.financeassistant.bankimport.emailconfig;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.financeassistant.bankimport.emailconfig.dto.EmailConfigRequest;
import com.financeassistant.bankimport.emailconfig.dto.EmailConfigResponse;
import com.financeassistant.bankimport.shared.AesEncryptionUtil;

@Service
@RequiredArgsConstructor
public class EmailConfigService {

    private final EmailConfigRepository repository;
    private final AesEncryptionUtil aesEncryptionUtil;

    public List<EmailConfigResponse> listForUser(UUID userId) {
        return repository.findByUserId(userId).stream()
                .map(EmailConfigResponse::from)
                .toList();
    }

    @Transactional
    public EmailConfigResponse create(UUID userId, EmailConfigRequest request) {
        EmailConfig config = EmailConfig.builder()
                .userId(userId)
                .bankName(request.bankName())
                .emailAddress(request.emailAddress())
                .appPassword(aesEncryptionUtil.encrypt(request.appPassword()))
                .subjectPattern(request.subjectPattern())
                .imapHost(request.imapHost() != null ? request.imapHost() : "imap.gmail.com")
                .imapPort(request.imapPort() != null ? request.imapPort() : 993)
                .enabled(request.enabled() != null ? request.enabled() : true)
                .build();
        return EmailConfigResponse.from(repository.save(config));
    }

    @Transactional
    public EmailConfigResponse update(UUID userId, UUID configId, EmailConfigRequest request) {
        EmailConfig config = repository.findByIdAndUserId(configId, userId)
                .orElseThrow(() -> new RuntimeException("Email config not found"));

        config.setBankName(request.bankName());
        config.setEmailAddress(request.emailAddress());
        if (request.appPassword() != null && !request.appPassword().isBlank()) {
            config.setAppPassword(aesEncryptionUtil.encrypt(request.appPassword()));
        }
        config.setSubjectPattern(request.subjectPattern());
        if (request.imapHost() != null) config.setImapHost(request.imapHost());
        if (request.imapPort() != null) config.setImapPort(request.imapPort());
        if (request.enabled() != null) config.setEnabled(request.enabled());
        config.setUpdatedAt(Instant.now());

        return EmailConfigResponse.from(repository.save(config));
    }

    @Transactional
    public void delete(UUID userId, UUID configId) {
        EmailConfig config = repository.findByIdAndUserId(configId, userId)
                .orElseThrow(() -> new RuntimeException("Email config not found"));
        repository.delete(config);
    }

    public String decryptPassword(EmailConfig config) {
        return aesEncryptionUtil.decrypt(config.getAppPassword());
    }
}
