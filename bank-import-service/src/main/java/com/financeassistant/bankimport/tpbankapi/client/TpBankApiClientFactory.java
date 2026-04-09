package com.financeassistant.bankimport.tpbankapi.client;

import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * Creates {@link TpBankApiClient} instances with a pre-configured RestClient.
 * Separated into a factory so that tests can inject a mock factory and stub
 * client behaviour without making real HTTP calls.
 */
@Component
public class TpBankApiClientFactory {

    public TpBankApiClient create(String username, String password,
                                  String deviceId, String accountNo) {
        RestClient restClient = RestClient.builder()
                .baseUrl(TpBankApiClient.BASE_URL)
                .build();
        return new TpBankApiClient(username, password, deviceId, accountNo, restClient);
    }
}
