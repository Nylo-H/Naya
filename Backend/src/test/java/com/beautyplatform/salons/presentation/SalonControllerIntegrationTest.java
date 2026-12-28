package com.beautyplatform.salons.presentation;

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

class SalonControllerIntegrationTest extends BaseIntegrationTest {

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
    private Long createSalon(String token) {
        HttpHeaders h = headers(token);
        String body = "{\"name\":\"Salon Beaute\",\"city\":\"Yaounde\"}";
        ResponseEntity<Map> resp = restTemplate.exchange(
                baseUrl() + "/v1/salons", HttpMethod.POST, new HttpEntity<>(body, h), Map.class);
        return ((Number) ((Map<String, Object>) resp.getBody().get("data")).get("id")).longValue();
    }

    private HttpHeaders headers(String token) {
        HttpHeaders h = new HttpHeaders();
        h.setBearerAuth(token);
        h.setContentType(MediaType.APPLICATION_JSON);
        return h;
    }

    @Test
    void createSalon_returns201() {
        String token = registerAndGetToken("alice@example.com");
        HttpHeaders h = headers(token);
        String body = "{\"name\":\"Salon Beaute\",\"city\":\"Yaounde\",\"phoneNumber\":\"+237600000000\"}";

        ResponseEntity<Map> response = restTemplate.exchange(
                baseUrl() + "/v1/salons", HttpMethod.POST, new HttpEntity<>(body, h), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) response.getBody().get("data");
        assertThat(data.get("name")).isEqualTo("Salon Beaute");
        assertThat(data.get("verificationStatus")).isEqualTo("UNVERIFIED");
    }

    @Test
    void createSalon_returns400_withInvalidData() {
        String token = registerAndGetToken("alice@example.com");
        HttpHeaders h = headers(token);
        String body = "{\"name\":\"\",\"city\":\"Yaounde\"}";

        ResponseEntity<Map> response = restTemplate.exchange(
                baseUrl() + "/v1/salons", HttpMethod.POST, new HttpEntity<>(body, h), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody().get("errorCode")).isEqualTo("VALIDATION_ERROR");
    }

    @Test
    void getSalon_returns200() {
        String token = registerAndGetToken("alice@example.com");
        Long id = createSalon(token);

        ResponseEntity<Map> response = restTemplate.getForEntity(baseUrl() + "/v1/salons/" + id, Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void listSalons_returns200_withPagination() {
        String token = registerAndGetToken("alice@example.com");
        createSalon(token);

        ResponseEntity<Map> response = restTemplate.getForEntity(
                baseUrl() + "/v1/salons?page=0&size=10", Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void updateSalon_returns200_whenOwner() {
        String token = registerAndGetToken("alice@example.com");
        Long id = createSalon(token);

        HttpHeaders h = headers(token);
        String body = "{\"name\":\"Salon Updated\",\"city\":\"Douala\"}";
        ResponseEntity<Map> response = restTemplate.exchange(
                baseUrl() + "/v1/salons/" + id, HttpMethod.PUT, new HttpEntity<>(body, h), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) response.getBody().get("data");
        assertThat(data.get("name")).isEqualTo("Salon Updated");
    }

    @Test
    void updateSalon_returns403_whenNotOwner() {
        String aliceToken = registerAndGetToken("alice@example.com");
        Long id = createSalon(aliceToken);
        String bobToken = registerAndGetToken("bob@example.com");

        HttpHeaders h = headers(bobToken);
        String body = "{\"name\":\"Hacked\",\"city\":\"Douala\"}";
        ResponseEntity<Map> response = restTemplate.exchange(
                baseUrl() + "/v1/salons/" + id, HttpMethod.PUT, new HttpEntity<>(body, h), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void getMySalons_returns200() {
        String token = registerAndGetToken("alice@example.com");
        createSalon(token);

        HttpHeaders h = headers(token);
        ResponseEntity<Map> response = restTemplate.exchange(
                baseUrl() + "/v1/salons/me", HttpMethod.GET, new HttpEntity<>(h), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void getMySalons_returns401_withoutToken() {
        // C1 fix: /v1/salons/me must NOT be accessible without auth (wildcard was matching /me)
        ResponseEntity<Map> response = restTemplate.getForEntity(
                baseUrl() + "/v1/salons/me", Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }
}
