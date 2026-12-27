package com.beautyplatform.reviews.presentation;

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

class ReviewControllerIntegrationTest extends BaseIntegrationTest {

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
    private String createAndCompleteBooking(String clientToken, String proToken, Long serviceId) {
        // Create booking
        HttpHeaders h = headers(clientToken);
        String startAt = Instant.now().plus(1, ChronoUnit.DAYS).toString();
        String body = "{\"serviceId\":" + serviceId + ",\"startAt\":\"" + startAt + "\"}";
        ResponseEntity<Map> createResp = restTemplate.exchange(
                baseUrl() + "/v1/bookings", HttpMethod.POST, new HttpEntity<>(body, h), Map.class);
        String ref = (String) ((Map<String, Object>) createResp.getBody().get("data")).get("reference");

        // Confirm
        restTemplate.exchange(baseUrl() + "/v1/bookings/" + ref + "/confirm",
                HttpMethod.PATCH, new HttpEntity<>(headers(proToken)), Map.class);

        // Complete
        restTemplate.exchange(baseUrl() + "/v1/bookings/" + ref + "/complete",
                HttpMethod.PATCH, new HttpEntity<>(headers(proToken)), Map.class);

        return ref;
    }

    private HttpHeaders headers(String token) {
        HttpHeaders h = new HttpHeaders();
        h.setBearerAuth(token);
        h.setContentType(MediaType.APPLICATION_JSON);
        return h;
    }

    @SuppressWarnings("unchecked")
    private Long getBookingId(String ref, String token) {
        ResponseEntity<Map> resp = restTemplate.exchange(
                baseUrl() + "/v1/bookings/" + ref, HttpMethod.GET, new HttpEntity<>(headers(token)), Map.class);
        return ((Number) ((Map<String, Object>) resp.getBody().get("data")).get("id")).longValue();
    }

    @Test
    void createReview_returns201_forCompletedBooking() {
        String proToken = registerAndGetToken("pro@example.com");
        Long profileId = createProfile(proToken);
        Long serviceId = createService(proToken, profileId);
        String clientToken = registerAndGetToken("client@example.com");
        String ref = createAndCompleteBooking(clientToken, proToken, serviceId);
        Long bookingId = getBookingId(ref, clientToken);

        HttpHeaders h = headers(clientToken);
        String body = "{\"bookingId\":" + bookingId + ",\"rating\":5,\"comment\":\"Excellent!\"}";
        ResponseEntity<Map> response = restTemplate.exchange(
                baseUrl() + "/v1/reviews", HttpMethod.POST, new HttpEntity<>(body, h), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) response.getBody().get("data");
        assertThat(((Number) data.get("rating")).intValue()).isEqualTo(5);
        assertThat(data.get("status")).isEqualTo("PUBLISHED");
    }

    @Test
    void createReview_returns400_whenNotCompleted() {
        String proToken = registerAndGetToken("pro@example.com");
        Long profileId = createProfile(proToken);
        Long serviceId = createService(proToken, profileId);
        String clientToken = registerAndGetToken("client@example.com");

        // Create booking but don't complete it
        HttpHeaders h = headers(clientToken);
        String startAt = Instant.now().plus(2, ChronoUnit.DAYS).toString();
        String bookBody = "{\"serviceId\":" + serviceId + ",\"startAt\":\"" + startAt + "\"}";
        ResponseEntity<Map> createResp = restTemplate.exchange(
                baseUrl() + "/v1/bookings", HttpMethod.POST, new HttpEntity<>(bookBody, h), Map.class);
        @SuppressWarnings("unchecked")
        Long bookingId = ((Number) ((Map<String, Object>) createResp.getBody().get("data")).get("id")).longValue();

        String body = "{\"bookingId\":" + bookingId + ",\"rating\":5}";
        ResponseEntity<Map> response = restTemplate.exchange(
                baseUrl() + "/v1/reviews", HttpMethod.POST, new HttpEntity<>(body, h), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void createReview_returns409_whenDuplicate() {
        String proToken = registerAndGetToken("pro@example.com");
        Long profileId = createProfile(proToken);
        Long serviceId = createService(proToken, profileId);
        String clientToken = registerAndGetToken("client@example.com");
        String ref = createAndCompleteBooking(clientToken, proToken, serviceId);
        Long bookingId = getBookingId(ref, clientToken);

        HttpHeaders h = headers(clientToken);
        String body = "{\"bookingId\":" + bookingId + ",\"rating\":4}";
        // First review
        restTemplate.exchange(baseUrl() + "/v1/reviews", HttpMethod.POST, new HttpEntity<>(body, h), Map.class);

        // Second review — should fail
        ResponseEntity<Map> response = restTemplate.exchange(
                baseUrl() + "/v1/reviews", HttpMethod.POST, new HttpEntity<>(body, h), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void createReview_returns403_whenNotClient() {
        String proToken = registerAndGetToken("pro@example.com");
        Long profileId = createProfile(proToken);
        Long serviceId = createService(proToken, profileId);
        String clientToken = registerAndGetToken("client@example.com");
        String ref = createAndCompleteBooking(clientToken, proToken, serviceId);
        Long bookingId = getBookingId(ref, clientToken);

        String otherToken = registerAndGetToken("other@example.com");
        HttpHeaders h = headers(otherToken);
        String body = "{\"bookingId\":" + bookingId + ",\"rating\":3}";
        ResponseEntity<Map> response = restTemplate.exchange(
                baseUrl() + "/v1/reviews", HttpMethod.POST, new HttpEntity<>(body, h), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void listReviews_returns200_paginated() {
        String proToken = registerAndGetToken("pro@example.com");
        Long profileId = createProfile(proToken);
        Long serviceId = createService(proToken, profileId);
        String clientToken = registerAndGetToken("client@example.com");
        String ref = createAndCompleteBooking(clientToken, proToken, serviceId);
        Long bookingId = getBookingId(ref, clientToken);

        HttpHeaders h = headers(clientToken);
        String body = "{\"bookingId\":" + bookingId + ",\"rating\":5}";
        restTemplate.exchange(baseUrl() + "/v1/reviews", HttpMethod.POST, new HttpEntity<>(body, h), Map.class);

        ResponseEntity<Map> response = restTemplate.getForEntity(
                baseUrl() + "/v1/professionals/" + profileId + "/reviews", Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    }
}
