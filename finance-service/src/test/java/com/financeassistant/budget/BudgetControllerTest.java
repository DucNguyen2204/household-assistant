package com.financeassistant.budget;

import java.math.BigDecimal;
import java.util.List;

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
import com.financeassistant.auth.dto.AuthResponse;
import com.financeassistant.auth.dto.RegisterRequest;
import com.financeassistant.budget.dto.BudgetResponse;
import com.financeassistant.budget.dto.BudgetStatusResponse;
import com.financeassistant.budget.dto.CreateBudgetRequest;
import com.financeassistant.category.CategoryType;
import com.financeassistant.category.dto.CategoryResponse;
import com.financeassistant.common.model.ApiResponse;

import static org.assertj.core.api.Assertions.assertThat;

class BudgetControllerTest extends BaseIntegrationTest {

    @Autowired TestRestTemplate rest;

    private String accessToken;
    private java.util.UUID expenseCategoryId;

    @BeforeEach
    void setUp() {
        RegisterRequest reg = new RegisterRequest("budget-ctrl@example.com", "Password1!", "Budget Tester");
        ResponseEntity<ApiResponse<AuthResponse>> authResp = rest.exchange(
                "/api/v1/auth/register", HttpMethod.POST,
                new HttpEntity<>(reg), new ParameterizedTypeReference<>() {});
        accessToken = authResp.getBody().data().accessToken();

        // use a seeded system expense category
        ResponseEntity<ApiResponse<List<CategoryResponse>>> cats = rest.exchange(
                "/api/v1/categories", HttpMethod.GET,
                new HttpEntity<>(authHeaders()), new ParameterizedTypeReference<>() {});
        expenseCategoryId = cats.getBody().data().stream()
                .filter(c -> c.type() == CategoryType.EXPENSE && c.system())
                .findFirst().get().id();
    }

    private HttpHeaders authHeaders() {
        HttpHeaders h = new HttpHeaders();
        h.setBearerAuth(accessToken);
        return h;
    }

    @Test
    void createBudget_validRequest_returns201() {
        CreateBudgetRequest request = new CreateBudgetRequest(expenseCategoryId, BigDecimal.valueOf(2_000_000), 80, BudgetType.CAP);

        ResponseEntity<ApiResponse<BudgetResponse>> response = rest.exchange(
                "/api/v1/budgets", HttpMethod.POST,
                new HttpEntity<>(request, authHeaders()),
                new ParameterizedTypeReference<>() {});

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody().data().monthlyLimit()).isEqualByComparingTo(BigDecimal.valueOf(2_000_000));
        assertThat(response.getBody().data().alertThresholdPct()).isEqualTo(80);
    }

    @Test
    void createBudget_duplicate_returns409() {
        CreateBudgetRequest request = new CreateBudgetRequest(expenseCategoryId, BigDecimal.valueOf(1_000_000), null, null);
        rest.exchange("/api/v1/budgets", HttpMethod.POST,
                new HttpEntity<>(request, authHeaders()), new ParameterizedTypeReference<>() {});

        ResponseEntity<String> second = rest.exchange("/api/v1/budgets", HttpMethod.POST,
                new HttpEntity<>(request, authHeaders()), String.class);

        assertThat(second.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void listBudgets_returnsCreatedBudgets() {
        CreateBudgetRequest request = new CreateBudgetRequest(expenseCategoryId, BigDecimal.valueOf(500_000), null, null);
        rest.exchange("/api/v1/budgets", HttpMethod.POST,
                new HttpEntity<>(request, authHeaders()), new ParameterizedTypeReference<>() {});

        ResponseEntity<ApiResponse<List<BudgetResponse>>> response = rest.exchange(
                "/api/v1/budgets", HttpMethod.GET,
                new HttpEntity<>(authHeaders()),
                new ParameterizedTypeReference<>() {});

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody().data()).isNotEmpty();
    }

    @Test
    void getBudgetStatus_noSpend_returnsZeroPercent() {
        CreateBudgetRequest request = new CreateBudgetRequest(expenseCategoryId, BigDecimal.valueOf(1_000_000), 80, BudgetType.CAP);
        rest.exchange("/api/v1/budgets", HttpMethod.POST,
                new HttpEntity<>(request, authHeaders()), new ParameterizedTypeReference<>() {});

        ResponseEntity<ApiResponse<List<BudgetStatusResponse>>> response = rest.exchange(
                "/api/v1/budgets/status", HttpMethod.GET,
                new HttpEntity<>(authHeaders()),
                new ParameterizedTypeReference<>() {});

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody().data()).anyMatch(s -> s.spentPercent() == 0 && !s.alertFired());
    }

    @Test
    void deleteBudget_owned_returns200() {
        CreateBudgetRequest request = new CreateBudgetRequest(expenseCategoryId, BigDecimal.valueOf(100_000), null, null);
        ResponseEntity<ApiResponse<BudgetResponse>> created = rest.exchange(
                "/api/v1/budgets", HttpMethod.POST,
                new HttpEntity<>(request, authHeaders()),
                new ParameterizedTypeReference<>() {});

        java.util.UUID budgetId = created.getBody().data().id();

        ResponseEntity<String> delete = rest.exchange(
                "/api/v1/budgets/" + budgetId, HttpMethod.DELETE,
                new HttpEntity<>(authHeaders()), String.class);

        assertThat(delete.getStatusCode()).isEqualTo(HttpStatus.OK);
    }
}
