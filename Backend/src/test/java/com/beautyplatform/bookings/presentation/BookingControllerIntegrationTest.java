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

class BookingControllerIntegrationTest extends BaseIntegrationTest {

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

    private HttpHeaders headers(String token) {
        HttpHeaders h = new HttpHeaders();
        h.setBearerAuth(token);
        h.setContentType(MediaType.APPLICATION_JSON);
        return h;
    }

    private String bookingBody(Long serviceId, String startAt) {
        return "{\"serviceId\":" + serviceId + ",\"startAt\":\"" + startAt + "\"}";
    }

    @Test
    void createBooking_returns201() {
        String proToken = registerAndGetToken("pro@example.com");
        Long profileId = createProfile(proToken);
        Long serviceId = createService(proToken, profileId);

        String clientToken = registerAndGetToken("client@example.com");
        String futureStart = Instant.now().plus(1, ChronoUnit.DAYS).toString();
        HttpHeaders h = headers(clientToken);

        ResponseEntity<Map> response = restTemplate.exchange(
                baseUrl() + "/v1/bookings", HttpMethod.POST,
                new HttpEntity<>(bookingBody(serviceId, futureStart), h), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) response.getBody().get("data");
        assertThat(data.get("reference")).isNotNull();
        assertThat(data.get("bookingStatus")).isEqualTo("PENDING");
        assertThat(((Number) data.get("totalPrice")).longValue()).isEqualTo(5000L);
    }

    @Test
    void createBooking_returns400_whenStartInPast() {
        String proToken = registerAndGetToken("pro@example.com");
        Long profileId = createProfile(proToken);
        Long serviceId = createService(proToken, profileId);

        String clientToken = registerAndGetToken("client@example.com");
        String pastStart = Instant.now().minus(1, ChronoUnit.HOURS).toString();
        HttpHeaders h = headers(clientToken);

        ResponseEntity<Map> response = restTemplate.exchange(
                baseUrl() + "/v1/bookings", HttpMethod.POST,
                new HttpEntity<>(bookingBody(serviceId, pastStart), h), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void createBooking_returns409_whenConflict() {
        String proToken = registerAndGetToken("pro@example.com");
        Long profileId = createProfile(proToken);
        Long serviceId = createService(proToken, profileId);

        String clientToken = registerAndGetToken("client@example.com");
        String futureStart = Instant.now().plus(2, ChronoUnit.DAYS).toString();
        HttpHeaders h = headers(clientToken);

        // First booking
        restTemplate.exchange(baseUrl() + "/v1/bookings", HttpMethod.POST,
                new HttpEntity<>(bookingBody(serviceId, futureStart), h), Map.class);

        // Second booking at same time
        ResponseEntity<Map> response = restTemplate.exchange(
                baseUrl() + "/v1/bookings", HttpMethod.POST,
                new HttpEntity<>(bookingBody(serviceId, futureStart), h), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void getMyBookings_returns200() {
        String proToken = registerAndGetToken("pro@example.com");
        Long profileId = createProfile(proToken);
        Long serviceId = createService(proToken, profileId);

        String clientToken = registerAndGetToken("client@example.com");
        String futureStart = Instant.now().plus(3, ChronoUnit.DAYS).toString();
        restTemplate.exchange(baseUrl() + "/v1/bookings", HttpMethod.POST,
                new HttpEntity<>(bookingBody(serviceId, futureStart), headers(clientToken)), Map.class);

        HttpHeaders h = headers(clientToken);
        ResponseEntity<Map> response = restTemplate.exchange(
                baseUrl() + "/v1/bookings/me", HttpMethod.GET, new HttpEntity<>(h), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    @SuppressWarnings("unchecked")
    void getBookingByReference_returns200_whenClient() {
        String proToken = registerAndGetToken("pro@example.com");
        Long profileId = createProfile(proToken);
        Long serviceId = createService(proToken, profileId);

        String clientToken = registerAndGetToken("client@example.com");
        String futureStart = Instant.now().plus(4, ChronoUnit.DAYS).toString();
        ResponseEntity<Map> createResp = restTemplate.exchange(
                baseUrl() + "/v1/bookings", HttpMethod.POST,
                new HttpEntity<>(bookingBody(serviceId, futureStart), headers(clientToken)), Map.class);
        String reference = (String) ((Map<String, Object>) createResp.getBody().get("data")).get("reference");

        HttpHeaders h = headers(clientToken);
        ResponseEntity<Map> response = restTemplate.exchange(
                baseUrl() + "/v1/bookings/" + reference, HttpMethod.GET, new HttpEntity<>(h), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    @SuppressWarnings("unchecked")
    void getBookingByReference_returns403_whenOtherUser() {
        String proToken = registerAndGetToken("pro@example.com");
        Long profileId = createProfile(proToken);
        Long serviceId = createService(proToken, profileId);

        String clientToken = registerAndGetToken("client@example.com");
        String futureStart = Instant.now().plus(5, ChronoUnit.DAYS).toString();
        ResponseEntity<Map> createResp = restTemplate.exchange(
                baseUrl() + "/v1/bookings", HttpMethod.POST,
                new HttpEntity<>(bookingBody(serviceId, futureStart), headers(clientToken)), Map.class);
        String reference = (String) ((Map<String, Object>) createResp.getBody().get("data")).get("reference");

        String otherToken = registerAndGetToken("other@example.com");
        HttpHeaders h = headers(otherToken);
        ResponseEntity<Map> response = restTemplate.exchange(
                baseUrl() + "/v1/bookings/" + reference, HttpMethod.GET, new HttpEntity<>(h), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void createBooking_returns409_whenOutsideAvailability() {
        // C1 fix: booking on a day/time with no schedule should return 409
        String proToken = registerAndGetToken("pro@example.com");
        Long profileId = createProfile(proToken);
        Long serviceId = createService(proToken, profileId);

        // Set a schedule: only Monday 09:00-17:00
        HttpHeaders proH = headers(proToken);
        String scheduleBody = "{\"slots\":[{\"dayOfWeek\":\"MONDAY\",\"startTime\":\"09:00\",\"endTime\":\"17:00\"}]}";
        restTemplate.exchange(baseUrl() + "/v1/availability/PROFESSIONAL/" + profileId + "/schedule",
                HttpMethod.PUT, new HttpEntity<>(scheduleBody, proH), Map.class);

        // Try to book on a Sunday (2027-01-03 is a Sunday)
        String sundayAt10 = "2027-01-03T10:00:00Z";
        String clientToken = registerAndGetToken("client@example.com");
        HttpHeaders h = headers(clientToken);
        ResponseEntity<Map> response = restTemplate.exchange(
                baseUrl() + "/v1/bookings", HttpMethod.POST,
                new HttpEntity<>(bookingBody(serviceId, sundayAt10), h), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }
}
