package com.beautyplatform.availabilities.presentation;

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

class AvailabilityControllerIntegrationTest extends BaseIntegrationTest {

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

    private static final String SCHEDULE_BODY = """
            {"slots":[
                {"dayOfWeek":"MONDAY","startTime":"09:00","endTime":"17:00"},
                {"dayOfWeek":"TUESDAY","startTime":"09:00","endTime":"17:00"}
            ]}""";

    @Test
    void setSchedule_returns200() {
        String token = registerAndGetToken("pro@example.com");
        Long profileId = createProfile(token);

        ResponseEntity<Map> response = restTemplate.exchange(
                baseUrl() + "/v1/availability/PROFESSIONAL/" + profileId + "/schedule",
                HttpMethod.PUT, new HttpEntity<>(SCHEDULE_BODY, headers(token)), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) response.getBody().get("data");
        assertThat(data.get("active")).isEqualTo(true);
    }

    @Test
    void getSchedule_returns200() {
        String token = registerAndGetToken("pro@example.com");
        Long profileId = createProfile(token);
        restTemplate.exchange(baseUrl() + "/v1/availability/PROFESSIONAL/" + profileId + "/schedule",
                HttpMethod.PUT, new HttpEntity<>(SCHEDULE_BODY, headers(token)), Map.class);

        ResponseEntity<Map> response = restTemplate.getForEntity(
                baseUrl() + "/v1/availability/PROFESSIONAL/" + profileId + "/schedule", Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void addException_returns201() {
        String token = registerAndGetToken("pro@example.com");
        Long profileId = createProfile(token);

        String body = "{\"date\":\"2027-01-01\",\"isAvailable\":false,\"reason\":\"Jour ferie\"}";
        ResponseEntity<Map> response = restTemplate.exchange(
                baseUrl() + "/v1/availability/PROFESSIONAL/" + profileId + "/exceptions",
                HttpMethod.POST, new HttpEntity<>(body, headers(token)), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
    }

    @Test
    void getAvailableSlots_returns200() {
        String token = registerAndGetToken("pro@example.com");
        Long profileId = createProfile(token);
        restTemplate.exchange(baseUrl() + "/v1/availability/PROFESSIONAL/" + profileId + "/schedule",
                HttpMethod.PUT, new HttpEntity<>(SCHEDULE_BODY, headers(token)), Map.class);

        ResponseEntity<Map> response = restTemplate.getForEntity(
                baseUrl() + "/v1/availability/PROFESSIONAL/" + profileId
                        + "/slots?date=2026-12-28&duration=60", Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void setSchedule_returns403_whenNotOwner() {
        String aliceToken = registerAndGetToken("alice@example.com");
        Long profileId = createProfile(aliceToken);
        String bobToken = registerAndGetToken("bob@example.com");

        ResponseEntity<Map> response = restTemplate.exchange(
                baseUrl() + "/v1/availability/PROFESSIONAL/" + profileId + "/schedule",
                HttpMethod.PUT, new HttpEntity<>(SCHEDULE_BODY, headers(bobToken)), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }
}
