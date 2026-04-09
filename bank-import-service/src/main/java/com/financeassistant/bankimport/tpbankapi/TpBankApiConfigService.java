package com.financeassistant.bankimport.tpbankapi;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.financeassistant.bankimport.shared.AesEncryptionUtil;
import com.financeassistant.bankimport.tpbankapi.dto.TpBankApiConfigRequest;
import com.financeassistant.bankimport.tpbankapi.dto.TpBankApiConfigResponse;

@Service
@RequiredArgsConstructor
public class TpBankApiConfigService {

    private final TpBankApiConfigRepository repository;
    private final AesEncryptionUtil aesEncryptionUtil;

    public List<TpBankApiConfigResponse> listForHousehold(UUID householdId) {
        return repository.findByHouseholdId(householdId).stream()
                .map(TpBankApiConfigResponse::from)
                .toList();
    }

    @Transactional
    public TpBankApiConfigResponse create(UUID userId, UUID householdId, TpBankApiConfigRequest request) {
        if (request.password() == null || request.password().isBlank()) {
            throw new IllegalArgumentException("Password is required when creating a TPBank API config");
        }

        TpBankApiConfig config = TpBankApiConfig.builder()
                .householdId(householdId)
                .userId(userId)
                .accountNo(request.accountNo())
                .username(aesEncryptionUtil.encrypt(request.username()))
                .password(aesEncryptionUtil.encrypt(request.password()))
                .deviceId(request.deviceId())
                .enabled(request.enabled() != null ? request.enabled() : true)
                .build();

        return TpBankApiConfigResponse.from(repository.save(config));
    }

    @Transactional
    public TpBankApiConfigResponse update(UUID householdId, UUID configId, TpBankApiConfigRequest request) {
        TpBankApiConfig config = repository.findByIdAndHouseholdId(configId, householdId)
                .orElseThrow(() -> new RuntimeException("TPBank API config not found"));

        config.setAccountNo(request.accountNo());
        config.setUsername(aesEncryptionUtil.encrypt(request.username()));
        config.setDeviceId(request.deviceId());

        if (request.password() != null && !request.password().isBlank()) {
            config.setPassword(aesEncryptionUtil.encrypt(request.password()));
        }
        if (request.enabled() != null) {
            config.setEnabled(request.enabled());
        }
        config.setUpdatedAt(Instant.now());

        return TpBankApiConfigResponse.from(repository.save(config));
    }

    @Transactional
    public void delete(UUID householdId, UUID configId) {
        TpBankApiConfig config = repository.findByIdAndHouseholdId(configId, householdId)
                .orElseThrow(() -> new RuntimeException("TPBank API config not found"));
        repository.delete(config);
    }

    public String decryptUsername(TpBankApiConfig config) {
        return aesEncryptionUtil.decrypt(config.getUsername());
    }

    public String decryptPassword(TpBankApiConfig config) {
        return aesEncryptionUtil.decrypt(config.getPassword());
    }
}
