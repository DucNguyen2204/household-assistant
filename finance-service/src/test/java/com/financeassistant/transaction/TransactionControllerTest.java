package com.financeassistant.transaction;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import com.financeassistant.BaseIntegrationTest;
import com.financeassistant.account.AccountType;
import com.financeassistant.account.dto.AccountResponse;
import com.financeassistant.account.dto.CreateAccountRequest;
import com.financeassistant.auth.dto.AuthResponse;
import com.financeassistant.auth.dto.RegisterRequest;
import com.financeassistant.common.model.ApiResponse;
import com.financeassistant.transaction.dto.CreateTransactionRequest;
import com.financeassistant.transaction.dto.ParseRequest;
import com.financeassistant.transaction.dto.ParseResponse;
import com.financeassistant.transaction.dto.QuickEntryRequest;
import com.financeassistant.transaction.dto.TransactionResponse;

import static org.assertj.core.api.Assertions.assertThat;

class TransactionControllerTest extends BaseIntegrationTest {

    @Autowired TestRestTemplate rest;

    private String accessToken;
    private UUID accountId;

    @BeforeEach
    void setUp() {
        RegisterRequest reg = new RegisterRequest("tx-test@example.com", "Password1!", "Tx Tester");
        ResponseEntity<ApiResponse<AuthResponse>> authResp = rest.exchange(
                "/api/v1/auth/register", HttpMethod.POST,
                new HttpEntity<>(reg), new ParameterizedTypeReference<>() {});
        accessToken = authResp.getBody().data().accessToken();

        // create an account to use in tests
        CreateAccountRequest accountReq = new CreateAccountRequest("Wallet", AccountType.CASH, BigDecimal.valueOf(1_000_000));
        ResponseEntity<ApiResponse<AccountResponse>> accountResp = rest.exchange(
                "/api/v1/accounts", HttpMethod.POST,
                new HttpEntity<>(accountReq, authHeaders()),
                new ParameterizedTypeReference<>() {});
        accountId = accountResp.getBody().data().id();
    }

    private HttpHeaders authHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(accessToken);
        return headers;
    }

    @Test
    void createTransaction_validRequest_returns201() {
        CreateTransactionRequest request = new CreateTransactionRequest(
                accountId, null, BigDecimal.valueOf(50_000),
                TransactionType.EXPENSE, "Coffee", LocalDate.now(),
                false, null, null, null);

        ResponseEntity<ApiResponse<TransactionResponse>> response = rest.exchange(
                "/api/v1/transactions", HttpMethod.POST,
                new HttpEntity<>(request, authHeaders()),
                new ParameterizedTypeReference<>() {});

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody().data().description()).isEqualTo("Coffee");
        assertThat(response.getBody().data().amount()).isEqualByComparingTo(BigDecimal.valueOf(50_000));
    }

    @Test
    void listTransactions_filterByType_returnsOnlyMatchingType() {
        // create INCOME transaction
        CreateTransactionRequest income = new CreateTransactionRequest(
                accountId, null, BigDecimal.valueOf(1_000_000),
                TransactionType.INCOME, "Salary", LocalDate.now(),
                false, null, null, null);
        rest.exchange("/api/v1/transactions", HttpMethod.POST,
                new HttpEntity<>(income, authHeaders()), new ParameterizedTypeReference<>() {});

        ResponseEntity<String> response = rest.exchange(
                "/api/v1/transactions?type=INCOME", HttpMethod.GET,
                new HttpEntity<>(authHeaders()), String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).contains("INCOME");
        assertThat(response.getBody()).doesNotContain("EXPENSE");
    }

    @Test
    void deleteTransaction_ownedTransaction_returns200() {
        CreateTransactionRequest request = new CreateTransactionRequest(
                accountId, null, BigDecimal.valueOf(10_000),
                TransactionType.EXPENSE, "ToDelete", LocalDate.now(),
                false, null, null, null);
        ResponseEntity<ApiResponse<TransactionResponse>> created = rest.exchange(
                "/api/v1/transactions", HttpMethod.POST,
                new HttpEntity<>(request, authHeaders()),
                new ParameterizedTypeReference<>() {});

        UUID txId = created.getBody().data().id();

        ResponseEntity<String> deleteResp = rest.exchange(
                "/api/v1/transactions/" + txId, HttpMethod.DELETE,
                new HttpEntity<>(authHeaders()), String.class);

        assertThat(deleteResp.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void quickEntry_minimalRequest_returns201WithDefaults() {
        QuickEntryRequest request = new QuickEntryRequest(BigDecimal.valueOf(35_000), null, null, null, null);

        ResponseEntity<ApiResponse<TransactionResponse>> response = rest.exchange(
                "/api/v1/transactions/quick", HttpMethod.POST,
                new HttpEntity<>(request, authHeaders()),
                new ParameterizedTypeReference<>() {});

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody().data().type()).isEqualTo(TransactionType.EXPENSE);
        assertThat(response.getBody().data().transactionDate()).isEqualTo(LocalDate.now());
    }

    @Test
    void parseQuickInput_35kGrab_returnsTransportCategory() {
        ParseRequest request = new ParseRequest("35k grab");

        ResponseEntity<ApiResponse<ParseResponse>> response = rest.exchange(
                "/api/v1/transactions/quick/parse", HttpMethod.POST,
                new HttpEntity<>(request, authHeaders()),
                new ParameterizedTypeReference<>() {});

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody().data().amount()).isEqualByComparingTo(BigDecimal.valueOf(35_000));
        assertThat(response.getBody().data().description()).isEqualTo("grab");
        assertThat(response.getBody().data().suggestedCategoryName()).isEqualTo("Transport");
    }

    @Test
    void createTransaction_unauthenticated_returns401() {
        CreateTransactionRequest request = new CreateTransactionRequest(
                UUID.randomUUID(), null, BigDecimal.ONE,
                TransactionType.EXPENSE, "X", LocalDate.now(),
                false, null, null, null);

        ResponseEntity<String> response = rest.postForEntity("/api/v1/transactions", request, String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }
}
