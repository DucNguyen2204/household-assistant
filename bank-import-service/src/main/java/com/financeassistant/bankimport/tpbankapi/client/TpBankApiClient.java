package com.financeassistant.bankimport.tpbankapi.client;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.financeassistant.bankimport.tpbankapi.dto.TpBankTransactionInfo;
import com.financeassistant.bankimport.tpbankapi.dto.TpBankTransactionResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

/**
 * HTTP client for TPBank's unofficial e-banking API.
 * Handles authentication, token caching, and transaction history retrieval.
 * Java port of the api_tpbank_free Node.js client.
 */
public class TpBankApiClient {

    static final String BASE_URL = "https://ebank.tpb.vn";
    private static final String LOGIN_PATH = "/gateway/api/auth/login/v4/non-trust";
    private static final String TX_PATH = "/gateway/api/smart-search-presentation-service/v2/account-transactions/find";
    private static final ZoneId VIETNAM_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final long BUFFER_SECONDS = 60;
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final String username;
    private final String password;
    private final String deviceId;
    private final String accountNo;
    private final RestClient restClient;

    private String accessToken;
    private Instant tokenExpiry;

    public TpBankApiClient(String username, String password, String deviceId,
                           String accountNo, RestClient restClient) {
        this.username = username;
        this.password = password;
        this.deviceId = deviceId;
        this.accountNo = accountNo;
        this.restClient = restClient;
    }

    public boolean isTokenValid() {
        if (accessToken == null || tokenExpiry == null) return false;
        return Instant.now().isBefore(tokenExpiry.minusSeconds(BUFFER_SECONDS));
    }

    public void login() {
        Map<String, String> body = Map.of(
                "username", username,
                "password", password,
                "deviceId", deviceId,
                "transactionId", "");

        try {
            LoginResponse response = restClient.post()
                    .uri(LOGIN_PATH)
                    .headers(h -> applyHeaders(h, null))
                    .body(body)
                    .retrieve()
                    .body(LoginResponse.class);

            if (response == null || response.accessToken() == null) {
                throw new TpBankAuthException("No access token received from TPBank");
            }

            this.accessToken = response.accessToken();
            this.tokenExpiry = Instant.now().plusSeconds(response.expiresIn());

        } catch (HttpClientErrorException e) {
            throw new TpBankAuthException("TPBank login failed: " + e.getMessage());
        }
    }

    public String ensureAuthenticated() {
        if (!isTokenValid()) login();
        return accessToken;
    }

    public List<TpBankTransactionInfo> getTransactionHistory(int days, int pageNumber, int pageSize) {
        String token = ensureAuthenticated();
        Map<String, Object> body = buildTransactionBody(days, pageNumber, pageSize);

        try {
            return fetchTransactions(body, token);
        } catch (HttpClientErrorException.Unauthorized e) {
            // Token rejected — clear and retry once
            clear();
            String newToken = ensureAuthenticated();
            return fetchTransactions(body, newToken);
        } catch (HttpClientErrorException e) {
            throw new TpBankApiException(
                    "Failed to fetch TPBank transactions: " + e.getMessage(),
                    e.getStatusCode().value());
        }
    }

    public void clear() {
        this.accessToken = null;
        this.tokenExpiry = null;
    }

    private List<TpBankTransactionInfo> fetchTransactions(Map<String, Object> body, String token) {
        TpBankTransactionResponse response = restClient.post()
                .uri(TX_PATH)
                .headers(h -> applyHeaders(h, token))
                .body(body)
                .retrieve()
                .body(TpBankTransactionResponse.class);

        if (response == null || response.transactionInfos() == null) return List.of();
        return response.transactionInfos();
    }

    private Map<String, Object> buildTransactionBody(int days, int pageNumber, int pageSize) {
        LocalDate today = LocalDate.now(VIETNAM_ZONE);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("pageNumber", pageNumber);
        body.put("pageSize", pageSize);
        body.put("accountNo", accountNo);
        body.put("currency", "VND");
        body.put("maxAcentrysrno", "");
        body.put("fromDate", today.minusDays(days).format(DATE_FMT));
        body.put("toDate", today.format(DATE_FMT));
        body.put("keyword", "");
        return body;
    }

    private void applyHeaders(HttpHeaders headers, String token) {
        headers.set("APP_VERSION", "2026.01.30");
        headers.set(HttpHeaders.ACCEPT, "application/json, text/plain, */*");
        headers.set(HttpHeaders.ACCEPT_LANGUAGE, "vi");
        headers.set(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE);
        headers.set("DEVICE_ID", deviceId);
        headers.set("DEVICE_NAME", "Chrome");
        headers.set("PLATFORM_NAME", "WEB");
        headers.set("PLATFORM_VERSION", "145");
        headers.set("SOURCE_APP", "HYDRO");
        headers.set("USER_NAME", "HYD");
        headers.set(HttpHeaders.USER_AGENT,
                "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
                "(KHTML, like Gecko) Chrome/145.0.0.0 Safari/537.36");

        if (token != null) {
            headers.set(HttpHeaders.AUTHORIZATION, "Bearer " + token);
        } else {
            headers.set(HttpHeaders.AUTHORIZATION, "Bearer");
            headers.set("Referer", "https://ebank.tpb.vn/retail/vX/");
        }
    }

    // Inner record — only used within this client
    private record LoginResponse(
            @JsonProperty("access_token") String accessToken,
            @JsonProperty("expires_in") int expiresIn) {}
}
