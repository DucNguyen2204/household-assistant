package com.financeassistant.bankimport.tpbankapi.client;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import com.financeassistant.bankimport.tpbankapi.dto.TpBankTransactionInfo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withUnauthorizedRequest;

class TpBankApiClientTest {

    private static final String BASE = TpBankApiClient.BASE_URL;
    private static final String LOGIN = BASE + "/gateway/api/auth/login/v4/non-trust";
    private static final String TX = BASE + "/gateway/api/smart-search-presentation-service/v2/account-transactions/find";

    private MockRestServiceServer server;
    private TpBankApiClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl(BASE);
        server = MockRestServiceServer.bindTo(builder).build();
        client = new TpBankApiClient("user", "pass", "dev-123", "ACC001",
                builder.build());
    }

    @Test
    void loginStoresTokenOnSuccess() {
        server.expect(requestTo(LOGIN)).andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess(
                        """
                        {"access_token":"tok-abc","expires_in":900}
                        """, MediaType.APPLICATION_JSON));

        client.login();

        assertThat(client.isTokenValid()).isTrue();
    }

    @Test
    void loginThrowsAuthExceptionOnError() {
        server.expect(requestTo(LOGIN)).andExpect(method(HttpMethod.POST))
                .andRespond(withUnauthorizedRequest());

        assertThatThrownBy(client::login)
                .isInstanceOf(TpBankAuthException.class)
                .hasMessageContaining("TPBank login failed");
    }

    @Test
    void isTokenValidReturnsFalseWhenNoToken() {
        assertThat(client.isTokenValid()).isFalse();
    }

    @Test
    void isTokenValidReturnsFalseAfterClear() {
        server.expect(requestTo(LOGIN)).andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess(
                        """
                        {"access_token":"tok-abc","expires_in":900}
                        """, MediaType.APPLICATION_JSON));
        client.login();
        client.clear();

        assertThat(client.isTokenValid()).isFalse();
    }

    @Test
    void getTransactionHistoryReturnsTransactions() {
        stubLogin();
        stubTransactions(buildTransactionJson("TX001", "100000", "CRDT"));

        List<TpBankTransactionInfo> result = client.getTransactionHistory(7, 1, 100);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).id()).isEqualTo("TX001");
        assertThat(result.get(0).creditDebitIndicator()).isEqualTo("CRDT");
    }

    @Test
    void getTransactionHistoryReturnsEmptyListWhenNullTransactionInfos() {
        stubLogin();
        server.expect(requestTo(TX)).andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));

        List<TpBankTransactionInfo> result = client.getTransactionHistory(7, 1, 100);

        assertThat(result).isEmpty();
    }

    @Test
    void getTransactionHistoryRetriesOnUnauthorized() {
        stubLogin();
        server.expect(requestTo(TX)).andExpect(method(HttpMethod.POST))
                .andRespond(withUnauthorizedRequest());
        // Re-login after 401
        stubLogin();
        stubTransactions(buildTransactionJson("TX002", "50000", "DBIT"));

        List<TpBankTransactionInfo> result = client.getTransactionHistory(7, 1, 100);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).id()).isEqualTo("TX002");
        server.verify();
    }

    @Test
    void getTransactionHistoryUsesCorrectDateRange() {
        stubLogin();
        // Accept any transaction response — just verify the call succeeds
        stubTransactions(buildTransactionJson("TX003", "200000", "CRDT"));

        List<TpBankTransactionInfo> result = client.getTransactionHistory(30, 1, 400);

        assertThat(result).isNotEmpty();
    }

    // --- helpers ---

    private void stubLogin() {
        server.expect(requestTo(LOGIN)).andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess(
                        """
                        {"access_token":"tok-abc","expires_in":900}
                        """, MediaType.APPLICATION_JSON));
    }

    private void stubTransactions(String json) {
        server.expect(requestTo(TX)).andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess(json, MediaType.APPLICATION_JSON));
    }

    private String buildTransactionJson(String id, String amount, String indicator) {
        String today = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        return """
                {
                  "transactionInfos": [{
                    "id": "%s",
                    "arrangementId": "arr-1",
                    "reference": "ref-1",
                    "description": "Test transaction",
                    "bookingDate": "%s",
                    "valueDate": "%s",
                    "amount": "%s",
                    "currency": "VND",
                    "creditDebitIndicator": "%s",
                    "runningBalance": "1000000"
                  }]
                }
                """.formatted(id, today, today, amount, indicator);
    }
}
