package com.financeassistant.account;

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
import com.financeassistant.account.dto.AccountResponse;
import com.financeassistant.account.dto.CreateAccountRequest;
import com.financeassistant.auth.dto.AuthResponse;
import com.financeassistant.auth.dto.RegisterRequest;
import com.financeassistant.common.model.ApiResponse;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class AccountControllerTest extends BaseIntegrationTest {

    @Autowired TestRestTemplate rest;

    private String accessToken;

    @BeforeEach
    void setUp() {
        RegisterRequest reg = new RegisterRequest("account-test@example.com", "Password1!", "Account Tester");
        ResponseEntity<ApiResponse<AuthResponse>> authResp = rest.exchange(
                "/api/v1/auth/register", HttpMethod.POST,
                new HttpEntity<>(reg), new ParameterizedTypeReference<>() {});
        accessToken = authResp.getBody().data().accessToken();
    }

    private HttpHeaders authHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(accessToken);
        return headers;
    }

    @Test
    void createAccount_validRequest_returns201() {
        CreateAccountRequest request = new CreateAccountRequest("My Wallet", AccountType.CASH, BigDecimal.valueOf(500_000));

        ResponseEntity<ApiResponse<AccountResponse>> response = rest.exchange(
                "/api/v1/accounts", HttpMethod.POST,
                new HttpEntity<>(request, authHeaders()),
                new ParameterizedTypeReference<>() {});

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody().data().name()).isEqualTo("My Wallet");
        assertThat(response.getBody().data().type()).isEqualTo(AccountType.CASH);
        assertThat(response.getBody().data().id()).isNotNull();
    }

    @Test
    void listAccounts_returnsCreatedAccounts() {
        CreateAccountRequest request = new CreateAccountRequest("Savings", AccountType.SAVINGS, BigDecimal.ZERO);
        rest.exchange("/api/v1/accounts", HttpMethod.POST,
                new HttpEntity<>(request, authHeaders()), new ParameterizedTypeReference<>() {});

        ResponseEntity<ApiResponse<List<AccountResponse>>> response = rest.exchange(
                "/api/v1/accounts", HttpMethod.GET,
                new HttpEntity<>(authHeaders()),
                new ParameterizedTypeReference<>() {});

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody().data()).anyMatch(a -> a.name().equals("Savings"));
    }

    @Test
    void createAccount_unauthenticated_returns401() {
        CreateAccountRequest request = new CreateAccountRequest("X", AccountType.CASH, null);

        ResponseEntity<String> response = rest.postForEntity("/api/v1/accounts", request, String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void deleteAccount_ownedAccount_returns200() {
        CreateAccountRequest request = new CreateAccountRequest("ToDelete", AccountType.CASH, null);
        ResponseEntity<ApiResponse<AccountResponse>> created = rest.exchange(
                "/api/v1/accounts", HttpMethod.POST,
                new HttpEntity<>(request, authHeaders()),
                new ParameterizedTypeReference<>() {});

        java.util.UUID accountId = created.getBody().data().id();

        ResponseEntity<String> deleteResp = rest.exchange(
                "/api/v1/accounts/" + accountId, HttpMethod.DELETE,
                new HttpEntity<>(authHeaders()), String.class);

        assertThat(deleteResp.getStatusCode()).isEqualTo(HttpStatus.OK);
    }
}
