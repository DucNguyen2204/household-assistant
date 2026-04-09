package com.financeassistant.category;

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
import com.financeassistant.category.dto.CategoryResponse;
import com.financeassistant.category.dto.CreateCategoryRequest;
import com.financeassistant.common.model.ApiResponse;

import static org.assertj.core.api.Assertions.assertThat;

class CategoryControllerTest extends BaseIntegrationTest {

    @Autowired TestRestTemplate rest;

    private String accessToken;

    @BeforeEach
    void setUp() {
        RegisterRequest reg = new RegisterRequest("category-test@example.com", "Password1!", "Cat Tester");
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
    void listCategories_returnsSystemCategories() {
        ResponseEntity<ApiResponse<List<CategoryResponse>>> response = rest.exchange(
                "/api/v1/categories", HttpMethod.GET,
                new HttpEntity<>(authHeaders()),
                new ParameterizedTypeReference<>() {});

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        // V2 migration seeds 16 system categories
        assertThat(response.getBody().data()).hasSizeGreaterThanOrEqualTo(16);
        assertThat(response.getBody().data()).anyMatch(c -> c.name().equals("Food & Dining"));
        assertThat(response.getBody().data()).anyMatch(c -> c.name().equals("Salary"));
    }

    @Test
    void createCategory_validRequest_returns201() {
        CreateCategoryRequest request = new CreateCategoryRequest("My Category", CategoryType.EXPENSE, "#abcdef", "tag");

        ResponseEntity<ApiResponse<CategoryResponse>> response = rest.exchange(
                "/api/v1/categories", HttpMethod.POST,
                new HttpEntity<>(request, authHeaders()),
                new ParameterizedTypeReference<>() {});

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody().data().name()).isEqualTo("My Category");
        assertThat(response.getBody().data().system()).isFalse();
    }

    @Test
    void createCategory_duplicate_returns409() {
        CreateCategoryRequest request = new CreateCategoryRequest("Unique Cat", CategoryType.EXPENSE, null, null);
        rest.exchange("/api/v1/categories", HttpMethod.POST,
                new HttpEntity<>(request, authHeaders()), new ParameterizedTypeReference<>() {});

        ResponseEntity<String> second = rest.exchange("/api/v1/categories", HttpMethod.POST,
                new HttpEntity<>(request, authHeaders()), String.class);

        assertThat(second.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void deleteCategory_systemCategory_returns401() {
        // get a system category id
        ResponseEntity<ApiResponse<List<CategoryResponse>>> list = rest.exchange(
                "/api/v1/categories", HttpMethod.GET,
                new HttpEntity<>(authHeaders()),
                new ParameterizedTypeReference<>() {});

        java.util.UUID systemCatId = list.getBody().data().stream()
                .filter(CategoryResponse::system).findFirst().get().id();

        ResponseEntity<String> response = rest.exchange(
                "/api/v1/categories/" + systemCatId, HttpMethod.DELETE,
                new HttpEntity<>(authHeaders()), String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void listCategories_unauthenticated_returns401() {
        ResponseEntity<String> response = rest.getForEntity("/api/v1/categories", String.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }
}
