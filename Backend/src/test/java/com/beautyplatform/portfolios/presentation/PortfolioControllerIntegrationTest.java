package com.beautyplatform.portfolios.presentation;

import static org.assertj.core.api.Assertions.assertThat;

import com.beautyplatform.auth.presentation.dto.RegisterRequest;
import com.beautyplatform.integration.BaseIntegrationTest;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

class PortfolioControllerIntegrationTest extends BaseIntegrationTest {

    @Autowired private TestRestTemplate restTemplate;

    @BeforeEach
    void setUp() { cleanDatabase(); }

    @SuppressWarnings("unchecked")
    private String registerAndGetToken(String email) {
        RegisterRequest req = new RegisterRequest(email, "password123", "Alice", "Doe", null);
        ResponseEntity<Map> resp = restTemplate.postForEntity(baseUrl() + "/v1/auth/register", req, Map.class);
        return (String) ((Map<String, Object>) resp.getBody().get("data")).get("accessToken");
    }

    @SuppressWarnings("unchecked")
    private Long createProfile(String token) {
        HttpHeaders h = headers(token);
        String body = "{\"displayName\":\"Pro\",\"city\":\"Yaounde\",\"professionalStatus\":\"INDEPENDENT\"}";
        ResponseEntity<Map> resp = restTemplate.exchange(
                baseUrl() + "/v1/professionals", HttpMethod.POST, new HttpEntity<>(body, h), Map.class);
        return ((Number) ((Map<String, Object>) resp.getBody().get("data")).get("id")).longValue();
    }

    private HttpHeaders headers(String token) {
        HttpHeaders h = new HttpHeaders();
        h.setBearerAuth(token);
        h.setContentType(MediaType.APPLICATION_JSON);
        return h;
    }

    private String portfolioBody(String title) {
        return "{\"title\":\"" + title + "\",\"imageUrl\":\"https://cdn/image.jpg\",\"category\":\"TRESSES\"}";
    }

    @Test
    void createItem_returns201() {
        String token = registerAndGetToken("pro@example.com");
        createProfile(token);

        HttpHeaders h = headers(token);
        ResponseEntity<Map> response = restTemplate.exchange(
                baseUrl() + "/v1/portfolios", HttpMethod.POST,
                new HttpEntity<>(portfolioBody("Tresses Box"), h), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) response.getBody().get("data");
        assertThat(data.get("title")).isEqualTo("Tresses Box");
        assertThat(data.get("imageUrl")).isEqualTo("https://cdn/image.jpg");
    }

    @Test
    @SuppressWarnings("unchecked")
    void listPortfolio_returns200_paginated() {
        String token = registerAndGetToken("pro@example.com");
        Long profileId = createProfile(token);
        HttpHeaders h = headers(token);
        restTemplate.exchange(baseUrl() + "/v1/portfolios", HttpMethod.POST,
                new HttpEntity<>(portfolioBody("Item 1"), h), Map.class);

        ResponseEntity<Map> response = restTemplate.getForEntity(
                baseUrl() + "/v1/professionals/" + profileId + "/portfolio", Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    @SuppressWarnings("unchecked")
    void listPortfolio_returns200_filteredByCategory() {
        String token = registerAndGetToken("pro@example.com");
        Long profileId = createProfile(token);
        HttpHeaders h = headers(token);
        restTemplate.exchange(baseUrl() + "/v1/portfolios", HttpMethod.POST,
                new HttpEntity<>(portfolioBody("Tresses 1"), h), Map.class);

        ResponseEntity<Map> response = restTemplate.getForEntity(
                baseUrl() + "/v1/professionals/" + profileId + "/portfolio?category=TRESSES", Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    @SuppressWarnings("unchecked")
    void updateItem_returns200_whenOwner() {
        String token = registerAndGetToken("pro@example.com");
        createProfile(token);
        HttpHeaders h = headers(token);
        ResponseEntity<Map> createResp = restTemplate.exchange(
                baseUrl() + "/v1/portfolios", HttpMethod.POST,
                new HttpEntity<>(portfolioBody("Original"), h), Map.class);
        Long itemId = ((Number) ((Map<String, Object>) createResp.getBody().get("data")).get("id")).longValue();

        String updateBody = "{\"title\":\"Updated\",\"imageUrl\":\"https://cdn/new.jpg\"}";
        ResponseEntity<Map> response = restTemplate.exchange(
                baseUrl() + "/v1/portfolios/" + itemId, HttpMethod.PUT,
                new HttpEntity<>(updateBody, h), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) response.getBody().get("data");
        assertThat(data.get("title")).isEqualTo("Updated");
    }

    @Test
    @SuppressWarnings("unchecked")
    void updateItem_returns403_whenNotOwner() {
        String aliceToken = registerAndGetToken("alice@example.com");
        createProfile(aliceToken);
        HttpHeaders aliceH = headers(aliceToken);
        ResponseEntity<Map> createResp = restTemplate.exchange(
                baseUrl() + "/v1/portfolios", HttpMethod.POST,
                new HttpEntity<>(portfolioBody("Alice's Work"), aliceH), Map.class);
        Long itemId = ((Number) ((Map<String, Object>) createResp.getBody().get("data")).get("id")).longValue();

        String bobToken = registerAndGetToken("bob@example.com");
        createProfile(bobToken); // Bob needs a profile too so IDOR check can run
        HttpHeaders bobH = headers(bobToken);
        String updateBody = "{\"title\":\"Hacked\",\"imageUrl\":\"https://cdn/h.jpg\"}";
        ResponseEntity<Map> response = restTemplate.exchange(
                baseUrl() + "/v1/portfolios/" + itemId, HttpMethod.PUT,
                new HttpEntity<>(updateBody, bobH), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @SuppressWarnings("unchecked")
    void deleteItem_returns200_whenOwner() {
        String token = registerAndGetToken("pro@example.com");
        createProfile(token);
        HttpHeaders h = headers(token);
        ResponseEntity<Map> createResp = restTemplate.exchange(
                baseUrl() + "/v1/portfolios", HttpMethod.POST,
                new HttpEntity<>(portfolioBody("To Delete"), h), Map.class);
        Long itemId = ((Number) ((Map<String, Object>) createResp.getBody().get("data")).get("id")).longValue();

        ResponseEntity<Map> response = restTemplate.exchange(
                baseUrl() + "/v1/portfolios/" + itemId, HttpMethod.DELETE,
                new HttpEntity<>(h), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    }
}
