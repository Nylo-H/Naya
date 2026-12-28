package com.beautyplatform.reliability.presentation;

import static org.assertj.core.api.Assertions.assertThat;

import com.beautyplatform.auth.presentation.dto.RegisterRequest;
import com.beautyplatform.integration.BaseIntegrationTest;
import com.beautyplatform.reliability.domain.ReliabilityEventType;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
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

class ReliabilityControllerIntegrationTest extends BaseIntegrationTest {

    @Autowired private TestRestTemplate restTemplate;
    @Autowired private com.beautyplatform.reliability.application.ReliabilityService reliabilityService;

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

    @SuppressWarnings("unchecked")
    private Long createService(String token, Long profileId) {
        HttpHeaders h = headers(token);
        String body = "{\"name\":\"Tresses\",\"category\":\"TRESSES\",\"price\":5000,\"durationMinutes\":60,"
                + "\"providerType\":\"PROFESSIONAL\",\"providerId\":" + profileId + "}";
        ResponseEntity<Map> resp = restTemplate.exchange(
                baseUrl() + "/v1/services", HttpMethod.POST, new HttpEntity<>(body, h), Map.class);
        return ((Number) ((Map<String, Object>) resp.getBody().get("data")).get("id")).longValue();
    }

    private HttpHeaders headers(String token) {
        HttpHeaders h = new HttpHeaders();
        h.setBearerAuth(token);
        h.setContentType(MediaType.APPLICATION_JSON);
        return h;
    }

    @Test
    void getScore_returnsNewProfile_forNewProfessional() {
        String token = registerAndGetToken("pro@example.com");
        Long profileId = createProfile(token);

        ResponseEntity<Map> response = restTemplate.getForEntity(
                baseUrl() + "/v1/professionals/" + profileId + "/reliability", Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) response.getBody().get("data");
        assertThat(data.get("profileStatus")).isEqualTo("NEW_PROFILE");
        assertThat(data.get("score")).isNull();
    }

    @Test
    void getScore_returnsScore_afterBookingCompleted() {
        String proToken = registerAndGetToken("pro@example.com");
        Long profileId = createProfile(proToken);
        Long serviceId = createService(proToken, profileId);
        String clientToken = registerAndGetToken("client@example.com");

        // Create + confirm + complete booking
        HttpHeaders clientH = headers(clientToken);
        String startAt = Instant.now().plus(1, ChronoUnit.DAYS).toString();
        String bookBody = "{\"serviceId\":" + serviceId + ",\"startAt\":\"" + startAt + "\"}";
        ResponseEntity<Map> createResp = restTemplate.exchange(
                baseUrl() + "/v1/bookings", HttpMethod.POST, new HttpEntity<>(bookBody, clientH), Map.class);
        @SuppressWarnings("unchecked")
        String ref = (String) ((Map<String, Object>) createResp.getBody().get("data")).get("reference");

        restTemplate.exchange(baseUrl() + "/v1/bookings/" + ref + "/confirm",
                HttpMethod.PATCH, new HttpEntity<>(headers(proToken)), Map.class);
        restTemplate.exchange(baseUrl() + "/v1/bookings/" + ref + "/complete",
                HttpMethod.PATCH, new HttpEntity<>(headers(proToken)), Map.class);

        ResponseEntity<Map> response = restTemplate.getForEntity(
                baseUrl() + "/v1/professionals/" + profileId + "/reliability", Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) response.getBody().get("data");
        assertThat(data.get("profileStatus")).isEqualTo("ACTIVE");
        // 2.5 (base) + 0.5 (BOOKING_COMPLETED) = 3.0
        double score = ((Number) data.get("score")).doubleValue();
        assertThat(score).isEqualTo(3.0);
    }

    @Test
    void recordEvent_idempotent() {
        String token = registerAndGetToken("pro@example.com");
        Long profileId = createProfile(token);

        // Record same event twice
        reliabilityService.recordEvent(profileId, ReliabilityEventType.BOOKING_COMPLETED,
                "booking-123", new BigDecimal("0.5"), null);
        reliabilityService.recordEvent(profileId, ReliabilityEventType.BOOKING_COMPLETED,
                "booking-123", new BigDecimal("0.5"), null);

        ResponseEntity<Map> response = restTemplate.getForEntity(
                baseUrl() + "/v1/professionals/" + profileId + "/reliability", Map.class);

        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) response.getBody().get("data");
        // Should be 2.5 + 0.5 = 3.0 (not 3.5 from double counting)
        double score = ((Number) data.get("score")).doubleValue();
        assertThat(score).isEqualTo(3.0);
    }

    @Test
    void getHistory_returns200_whenAuthenticated() {
        // I2 fix: /reliability/history requires authentication
        String token = registerAndGetToken("pro@example.com");
        Long profileId = createProfile(token);
        reliabilityService.recordEvent(profileId, ReliabilityEventType.BOOKING_COMPLETED,
                "b1", new BigDecimal("0.5"), null);

        HttpHeaders h = headers(token);
        ResponseEntity<Map> response = restTemplate.exchange(
                baseUrl() + "/v1/professionals/" + profileId + "/reliability/history",
                HttpMethod.GET, new HttpEntity<>(h), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void getHistory_returns401_withoutToken() {
        // I2 fix: unauthenticated access to history is refused
        String token = registerAndGetToken("pro@example.com");
        Long profileId = createProfile(token);

        ResponseEntity<Map> response = restTemplate.getForEntity(
                baseUrl() + "/v1/professionals/" + profileId + "/reliability/history", Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }
}
