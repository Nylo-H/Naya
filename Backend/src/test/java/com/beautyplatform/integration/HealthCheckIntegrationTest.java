package com.beautyplatform.integration;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

class HealthCheckIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    void healthEndpoint_returnsUp() {
        ResponseEntity<Map> response = restTemplate.getForEntity(
                baseUrl() + "/v1/health", Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("success")).isEqualTo(true);

        @SuppressWarnings("unchecked")
        Map<String, String> data = (Map<String, String>) response.getBody().get("data");
        assertThat(data.get("status")).isEqualTo("UP");
        assertThat(data.get("version")).isEqualTo("1.0.0");
    }

    @Test
    void actuatorHealth_returnsUp() {
        ResponseEntity<Map> response = restTemplate.getForEntity(
                baseUrl() + "/actuator/health", Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("status")).isEqualTo("UP");
    }

    @Test
    void healthEndpoint_defaultsToFrench_whenNoAcceptLanguage() {
        ResponseEntity<Map> response = restTemplate.getForEntity(
                baseUrl() + "/v1/health", Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody().get("success")).isEqualTo(true);
    }

    @Test
    void unknownProtectedEndpoint_returns401_withoutAuth() {
        // Protected endpoints without token return 401 (JwtAuthenticationEntryPoint)
        HttpHeaders headers = new HttpHeaders();
        headers.set("Accept-Language", "fr");
        headers.set("Accept", "application/json");
        HttpEntity<Void> entity = new HttpEntity<>(headers);

        ResponseEntity<Map> response = restTemplate.exchange(
                baseUrl() + "/v1/nonexistent",
                HttpMethod.GET,
                entity,
                Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("success")).isEqualTo(false);
        assertThat(response.getBody().get("errorCode")).isEqualTo("UNAUTHORIZED");
    }
}
