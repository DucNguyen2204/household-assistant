package com.financeassistant.bankimport.tpbankapi;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.financeassistant.bankimport.shared.AesEncryptionUtil;
import com.financeassistant.bankimport.tpbankapi.dto.TpBankApiConfigRequest;
import com.financeassistant.bankimport.tpbankapi.dto.TpBankApiConfigResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TpBankApiConfigServiceTest {

    @Mock
    private TpBankApiConfigRepository repository;

    @Mock
    private AesEncryptionUtil aesEncryptionUtil;

    @InjectMocks
    private TpBankApiConfigService service;

    private UUID userId;
    private UUID householdId;
    private UUID configId;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        householdId = UUID.randomUUID();
        configId = UUID.randomUUID();
    }

    @Test
    void createEncryptsUsernameAndPassword() {
        when(aesEncryptionUtil.encrypt("myuser")).thenReturn("enc-user");
        when(aesEncryptionUtil.encrypt("mypass")).thenReturn("enc-pass");

        TpBankApiConfig saved = TpBankApiConfig.builder()
                .id(configId).householdId(householdId).userId(userId)
                .accountNo("ACC001").username("enc-user").password("enc-pass")
                .deviceId("dev-123").enabled(true).build();
        when(repository.save(any())).thenReturn(saved);

        TpBankApiConfigRequest request = new TpBankApiConfigRequest(
                "ACC001", "myuser", "mypass", "dev-123", null);

        TpBankApiConfigResponse response = service.create(userId, householdId, request);

        assertThat(response.accountNo()).isEqualTo("ACC001");
        assertThat(response.deviceId()).isEqualTo("dev-123");
        verify(aesEncryptionUtil).encrypt("myuser");
        verify(aesEncryptionUtil).encrypt("mypass");
    }

    @Test
    void createThrowsWhenPasswordBlank() {
        TpBankApiConfigRequest request = new TpBankApiConfigRequest(
                "ACC001", "myuser", "", "dev-123", null);

        assertThatThrownBy(() -> service.create(userId, householdId, request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Password is required");
    }

    @Test
    void updateReEncryptsPasswordWhenProvided() {
        TpBankApiConfig existing = TpBankApiConfig.builder()
                .id(configId).householdId(householdId).userId(userId)
                .accountNo("ACC001").username("old-enc").password("old-pass-enc")
                .deviceId("dev-123").enabled(true).build();

        when(repository.findByIdAndHouseholdId(configId, householdId))
                .thenReturn(Optional.of(existing));
        when(aesEncryptionUtil.encrypt(anyString())).thenReturn("new-enc");
        when(repository.save(any())).thenReturn(existing);

        TpBankApiConfigRequest request = new TpBankApiConfigRequest(
                "ACC001", "myuser", "newpass", "dev-456", true);

        service.update(householdId, configId, request);

        assertThat(existing.getPassword()).isEqualTo("new-enc");
        assertThat(existing.getDeviceId()).isEqualTo("dev-456");
    }

    @Test
    void updateSkipsPasswordEncryptionWhenPasswordBlank() {
        TpBankApiConfig existing = TpBankApiConfig.builder()
                .id(configId).householdId(householdId).userId(userId)
                .accountNo("ACC001").username("old-enc").password("old-pass-enc")
                .deviceId("dev-123").enabled(true).build();

        when(repository.findByIdAndHouseholdId(configId, householdId))
                .thenReturn(Optional.of(existing));
        when(aesEncryptionUtil.encrypt(anyString())).thenReturn("new-enc");
        when(repository.save(any())).thenReturn(existing);

        TpBankApiConfigRequest request = new TpBankApiConfigRequest(
                "ACC001", "myuser", null, "dev-123", true);

        service.update(householdId, configId, request);

        // Password field unchanged
        assertThat(existing.getPassword()).isEqualTo("old-pass-enc");
    }

    @Test
    void updateThrowsWhenConfigNotFound() {
        when(repository.findByIdAndHouseholdId(configId, householdId))
                .thenReturn(Optional.empty());

        TpBankApiConfigRequest request = new TpBankApiConfigRequest(
                "ACC001", "user", "pass", "dev", null);

        assertThatThrownBy(() -> service.update(householdId, configId, request))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("TPBank API config not found");
    }

    @Test
    void deleteRemovesConfig() {
        TpBankApiConfig existing = TpBankApiConfig.builder()
                .id(configId).householdId(householdId).userId(userId)
                .accountNo("ACC001").username("enc").password("enc-pass")
                .deviceId("dev-123").enabled(true).build();

        when(repository.findByIdAndHouseholdId(configId, householdId))
                .thenReturn(Optional.of(existing));

        service.delete(householdId, configId);

        verify(repository).delete(existing);
    }

    @Test
    void listForHouseholdReturnsMappedResponses() {
        TpBankApiConfig c1 = TpBankApiConfig.builder()
                .id(UUID.randomUUID()).householdId(householdId).userId(userId)
                .accountNo("ACC001").username("enc").password("enc").deviceId("dev").build();
        TpBankApiConfig c2 = TpBankApiConfig.builder()
                .id(UUID.randomUUID()).householdId(householdId).userId(userId)
                .accountNo("ACC002").username("enc").password("enc").deviceId("dev2").build();

        when(repository.findByHouseholdId(householdId)).thenReturn(List.of(c1, c2));

        List<TpBankApiConfigResponse> results = service.listForHousehold(householdId);

        assertThat(results).hasSize(2);
        assertThat(results).extracting(TpBankApiConfigResponse::accountNo)
                .containsExactly("ACC001", "ACC002");
    }

    @Test
    void decryptDelegatesToAesUtil() {
        TpBankApiConfig config = TpBankApiConfig.builder()
                .username("enc-u").password("enc-p").build();
        when(aesEncryptionUtil.decrypt("enc-u")).thenReturn("plain-user");
        when(aesEncryptionUtil.decrypt("enc-p")).thenReturn("plain-pass");

        assertThat(service.decryptUsername(config)).isEqualTo("plain-user");
        assertThat(service.decryptPassword(config)).isEqualTo("plain-pass");
    }
}
