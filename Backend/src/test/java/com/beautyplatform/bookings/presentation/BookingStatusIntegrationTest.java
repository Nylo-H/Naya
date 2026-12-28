package com.beautyplatform.bookings.presentation;

import static org.assertj.core.api.Assertions.assertThat;

import com.beautyplatform.auth.presentation.dto.RegisterRequest;
import com.beautyplatform.integration.BaseIntegrationTest;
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

class BookingStatusIntegrationTest extends BaseIntegrationTest {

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

    @SuppressWarnings("unchecked")
    private Long createService(String token, Long profileId) {
        HttpHeaders h = headers(token);
        String body = "{\"name\":\"Tresses\",\"category\":\"TRESSES\",\"price\":5000,\"durationMinutes\":60,"
                + "\"providerType\":\"PROFESSIONAL\",\"providerId\":" + profileId + "}";
        ResponseEntity<Map> resp = restTemplate.exchange(
                baseUrl() + "/v1/services", HttpMethod.POST, new HttpEntity<>(body, h), Map.class);
        return ((Number) ((Map<String, Object>) resp.getBody().get("data")).get("id")).longValue();
    }

    @SuppressWarnings("unchecked")
    private String createBooking(String clientToken, Long serviceId, Instant startAt) {
        HttpHeaders h = headers(clientToken);
        String body = "{\"serviceId\":" + serviceId + ",\"startAt\":\"" + startAt + "\"}";
        ResponseEntity<Map> resp = restTemplate.exchange(
                baseUrl() + "/v1/bookings", HttpMethod.POST, new HttpEntity<>(body, h), Map.class);
        return (String) ((Map<String, Object>) resp.getBody().get("data")).get("reference");
    }

    private HttpHeaders headers(String token) {
        HttpHeaders h = new HttpHeaders();
        h.setBearerAuth(token);
        h.setContentType(MediaType.APPLICATION_JSON);
        return h;
    }

    @Test
    void confirmBooking_returns200_byProfessional() {
        String proToken = registerAndGetToken("pro@example.com");
        Long profileId = createProfile(proToken);
        Long serviceId = createService(proToken, profileId);
        String clientToken = registerAndGetToken("client@example.com");
        String ref = createBooking(clientToken, serviceId, Instant.now().plus(1, ChronoUnit.DAYS));

        ResponseEntity<Map> response = restTemplate.exchange(
                baseUrl() + "/v1/bookings/" + ref + "/confirm",
                HttpMethod.PATCH, new HttpEntity<>(headers(proToken)), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) response.getBody().get("data");
        assertThat(data.get("bookingStatus")).isEqualTo("CONFIRMED");
    }

    @Test
    void confirmBooking_returns403_byClient() {
        String proToken = registerAndGetToken("pro@example.com");
        Long profileId = createProfile(proToken);
        Long serviceId = createService(proToken, profileId);
        String clientToken = registerAndGetToken("client@example.com");
        String ref = createBooking(clientToken, serviceId, Instant.now().plus(2, ChronoUnit.DAYS));

        ResponseEntity<Map> response = restTemplate.exchange(
                baseUrl() + "/v1/bookings/" + ref + "/confirm",
                HttpMethod.PATCH, new HttpEntity<>(headers(clientToken)), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void cancelBooking_returns200_byClient() {
        String proToken = registerAndGetToken("pro@example.com");
        Long profileId = createProfile(proToken);
        Long serviceId = createService(proToken, profileId);
        String clientToken = registerAndGetToken("client@example.com");
        String ref = createBooking(clientToken, serviceId, Instant.now().plus(3, ChronoUnit.DAYS));

        ResponseEntity<Map> response = restTemplate.exchange(
                baseUrl() + "/v1/bookings/" + ref + "/cancel",
                HttpMethod.POST, new HttpEntity<>("{\"reason\":\"Changed mind\"}", headers(clientToken)), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) response.getBody().get("data");
        assertThat(data.get("bookingStatus")).isEqualTo("CANCELLED_BY_CLIENT");
    }

    @Test
    void completeBooking_returns200_byProfessional() {
        String proToken = registerAndGetToken("pro@example.com");
        Long profileId = createProfile(proToken);
        Long serviceId = createService(proToken, profileId);
        String clientToken = registerAndGetToken("client@example.com");
        String ref = createBooking(clientToken, serviceId, Instant.now().plus(4, ChronoUnit.DAYS));

        // First confirm
        restTemplate.exchange(baseUrl() + "/v1/bookings/" + ref + "/confirm",
                HttpMethod.PATCH, new HttpEntity<>(headers(proToken)), Map.class);

        // Then complete
        ResponseEntity<Map> response = restTemplate.exchange(
                baseUrl() + "/v1/bookings/" + ref + "/complete",
                HttpMethod.PATCH, new HttpEntity<>(headers(proToken)), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) response.getBody().get("data");
        assertThat(data.get("bookingStatus")).isEqualTo("COMPLETED");
    }

    @Test
    void cancelBooking_returns400_whenCompleted() {
        String proToken = registerAndGetToken("pro@example.com");
        Long profileId = createProfile(proToken);
        Long serviceId = createService(proToken, profileId);
        String clientToken = registerAndGetToken("client@example.com");
        String ref = createBooking(clientToken, serviceId, Instant.now().plus(5, ChronoUnit.DAYS));

        // Confirm then complete
        restTemplate.exchange(baseUrl() + "/v1/bookings/" + ref + "/confirm",
                HttpMethod.PATCH, new HttpEntity<>(headers(proToken)), Map.class);
        restTemplate.exchange(baseUrl() + "/v1/bookings/" + ref + "/complete",
                HttpMethod.PATCH, new HttpEntity<>(headers(proToken)), Map.class);

        // Try to cancel a completed booking
        ResponseEntity<Map> response = restTemplate.exchange(
                baseUrl() + "/v1/bookings/" + ref + "/cancel",
                HttpMethod.POST, new HttpEntity<>("{}", headers(clientToken)), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }
}
