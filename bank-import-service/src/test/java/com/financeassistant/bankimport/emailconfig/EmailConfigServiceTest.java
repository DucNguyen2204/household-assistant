package com.financeassistant.bankimport.emailconfig;

import com.financeassistant.bankimport.emailconfig.dto.EmailConfigRequest;
import com.financeassistant.bankimport.emailconfig.dto.EmailConfigResponse;
import com.financeassistant.bankimport.shared.AesEncryptionUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EmailConfigServiceTest {

    @Mock
    private EmailConfigRepository repository;

    @Mock
    private AesEncryptionUtil aesEncryptionUtil;

    @InjectMocks
    private EmailConfigService service;

    private UUID userId;
    private UUID configId;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        configId = UUID.randomUUID();
    }

    @Test
    void createEncryptsPasswordBeforeSaving() {
        when(aesEncryptionUtil.encrypt("raw-password")).thenReturn("encrypted-password");
        EmailConfigRequest request = new EmailConfigRequest(
                "TPBank", "user@gmail.com", "raw-password",
                "Sao ke", null, null, null);

        EmailConfig saved = EmailConfig.builder()
                .id(configId)
                .userId(userId)
                .bankName("TPBank")
                .emailAddress("user@gmail.com")
                .appPassword("encrypted-password")
                .subjectPattern("Sao ke")
                .build();
        when(repository.save(any())).thenReturn(saved);

        service.create(userId, request);

        ArgumentCaptor<EmailConfig> captor = ArgumentCaptor.forClass(EmailConfig.class);
        verify(repository).save(captor.capture());
        assertThat(captor.getValue().getAppPassword()).isEqualTo("encrypted-password");
        verify(aesEncryptionUtil).encrypt("raw-password");
    }

    @Test
    void createUsesDefaultImapHostAndPortWhenNotProvided() {
        when(aesEncryptionUtil.encrypt(anyString())).thenReturn("enc");
        EmailConfigRequest request = new EmailConfigRequest(
                "TPBank", "user@gmail.com", "pass", "Sao ke", null, null, null);

        EmailConfig saved = EmailConfig.builder()
                .id(configId).userId(userId).bankName("TPBank")
                .emailAddress("user@gmail.com").appPassword("enc")
                .subjectPattern("Sao ke").build();
        when(repository.save(any())).thenReturn(saved);

        service.create(userId, request);

        ArgumentCaptor<EmailConfig> captor = ArgumentCaptor.forClass(EmailConfig.class);
        verify(repository).save(captor.capture());
        assertThat(captor.getValue().getImapHost()).isEqualTo("imap.gmail.com");
        assertThat(captor.getValue().getImapPort()).isEqualTo(993);
    }

    @Test
    void updateReEncryptsPasswordWhenNewPasswordProvided() {
        EmailConfig existing = EmailConfig.builder()
                .id(configId).userId(userId).bankName("TPBank")
                .emailAddress("old@gmail.com").appPassword("old-encrypted")
                .subjectPattern("old-pattern").build();
        when(repository.findByIdAndUserId(configId, userId)).thenReturn(Optional.of(existing));
        when(aesEncryptionUtil.encrypt("new-password")).thenReturn("new-encrypted");
        when(repository.save(any())).thenReturn(existing);

        EmailConfigRequest request = new EmailConfigRequest(
                "TPBank", "old@gmail.com", "new-password", "old-pattern", null, null, null);

        service.update(userId, configId, request);

        verify(aesEncryptionUtil).encrypt("new-password");
        assertThat(existing.getAppPassword()).isEqualTo("new-encrypted");
    }

    @Test
    void updateKeepsOldPasswordWhenNewPasswordIsBlank() {
        EmailConfig existing = EmailConfig.builder()
                .id(configId).userId(userId).bankName("TPBank")
                .emailAddress("old@gmail.com").appPassword("original-encrypted")
                .subjectPattern("Sao ke").build();
        when(repository.findByIdAndUserId(configId, userId)).thenReturn(Optional.of(existing));
        when(repository.save(any())).thenReturn(existing);

        // appPassword is blank — should not re-encrypt
        EmailConfigRequest request = new EmailConfigRequest(
                "TPBank", "old@gmail.com", "   ", "Sao ke", null, null, null);

        service.update(userId, configId, request);

        verify(aesEncryptionUtil, never()).encrypt(anyString());
        assertThat(existing.getAppPassword()).isEqualTo("original-encrypted");
    }

    @Test
    void deleteRemovesTheConfig() {
        EmailConfig config = EmailConfig.builder()
                .id(configId).userId(userId).build();
        when(repository.findByIdAndUserId(configId, userId)).thenReturn(Optional.of(config));

        service.delete(userId, configId);

        verify(repository).delete(config);
    }

    @Test
    void deleteThrowsWhenConfigNotFoundForUser() {
        when(repository.findByIdAndUserId(configId, userId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.delete(userId, configId))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Email config not found");
    }

    @Test
    void listForUserReturnsOnlyConfigsForThatUser() {
        UUID otherUser = UUID.randomUUID();
        EmailConfig c1 = EmailConfig.builder().id(UUID.randomUUID()).userId(userId)
                .bankName("TPBank").emailAddress("a@b.com").appPassword("enc")
                .subjectPattern("Sao ke").build();
        EmailConfig c2 = EmailConfig.builder().id(UUID.randomUUID()).userId(userId)
                .bankName("VCB").emailAddress("b@c.com").appPassword("enc")
                .subjectPattern("Statement").build();
        when(repository.findByUserId(userId)).thenReturn(List.of(c1, c2));
        when(repository.findByUserId(otherUser)).thenReturn(List.of());

        List<EmailConfigResponse> results = service.listForUser(userId);
        assertThat(results).hasSize(2);

        List<EmailConfigResponse> otherResults = service.listForUser(otherUser);
        assertThat(otherResults).isEmpty();
    }

    @Test
    void decryptPasswordCallsDecryptOnStoredValue() {
        EmailConfig config = EmailConfig.builder()
                .appPassword("stored-encrypted").build();
        when(aesEncryptionUtil.decrypt("stored-encrypted")).thenReturn("plaintext-pass");

        String result = service.decryptPassword(config);

        assertThat(result).isEqualTo("plaintext-pass");
        verify(aesEncryptionUtil).decrypt("stored-encrypted");
    }
}
