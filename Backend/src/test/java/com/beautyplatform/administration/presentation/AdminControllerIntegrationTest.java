package com.beautyplatform.administration.presentation;

import static org.assertj.core.api.Assertions.assertThat;

import com.beautyplatform.auth.presentation.dto.RegisterRequest;
import com.beautyplatform.integration.BaseIntegrationTest;
import com.beautyplatform.users.domain.Role;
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

class AdminControllerIntegrationTest extends BaseIntegrationTest {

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
    private Long getUserId(String token) {
        HttpHeaders h = headers(token);
        ResponseEntity<Map> resp = restTemplate.exchange(
                baseUrl() + "/v1/users/me", HttpMethod.GET, new HttpEntity<>(h), Map.class);
        return ((Number) ((Map<String, Object>) resp.getBody().get("data")).get("id")).longValue();
    }

    private String makeAdminToken() {
        String token = registerAndGetToken("admin@example.com");
        userRepository.findByEmail("admin@example.com").ifPresent(u -> {
            u.setRole(Role.ADMIN);
            userRepository.save(u);
        });
        // Re-login
        HttpHeaders h = new HttpHeaders(); h.setContentType(MediaType.APPLICATION_JSON);
        ResponseEntity<Map> resp = restTemplate.postForEntity(baseUrl() + "/v1/auth/login",
                new HttpEntity<>("{\"email\":\"admin@example.com\",\"password\":\"password123\"}", h), Map.class);
        return (String) ((Map<String, Object>) resp.getBody().get("data")).get("accessToken");
    }

    private HttpHeaders headers(String token) {
        HttpHeaders h = new HttpHeaders();
        h.setBearerAuth(token);
        h.setContentType(MediaType.APPLICATION_JSON);
        return h;
    }

    @Test
    void listUsers_returns200_byAdmin() {
        String adminToken = makeAdminToken();
        HttpHeaders h = headers(adminToken);

        ResponseEntity<Map> response = restTemplate.exchange(
                baseUrl() + "/v1/admin/users", HttpMethod.GET, new HttpEntity<>(h), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void listUsers_returns403_byNonAdmin() {
        String userToken = registerAndGetToken("user@example.com");
        HttpHeaders h = headers(userToken);

        ResponseEntity<Map> response = restTemplate.exchange(
                baseUrl() + "/v1/admin/users", HttpMethod.GET, new HttpEntity<>(h), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void suspendUser_returns200_byAdmin() {
        String adminToken = makeAdminToken();
        String userToken = registerAndGetToken("victim@example.com");
        Long userId = getUserId(userToken);

        HttpHeaders h = headers(adminToken);
        String body = "{\"action\":\"SUSPEND\"}";
        ResponseEntity<Map> response = restTemplate.exchange(
                baseUrl() + "/v1/admin/users/" + userId + "/status",
                HttpMethod.PATCH, new HttpEntity<>(body, h), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        // Verify user is now inactive
        assertThat(userRepository.findById(userId).get().isActive()).isFalse();
    }

    @Test
    void suspendedUser_returns401_onNextRequest() {
        String adminToken = makeAdminToken();
        String userToken = registerAndGetToken("victim2@example.com");
        Long userId = getUserId(userToken);

        // Suspend
        HttpHeaders adminH = headers(adminToken);
        String body = "{\"action\":\"SUSPEND\"}";
        restTemplate.exchange(baseUrl() + "/v1/admin/users/" + userId + "/status",
                HttpMethod.PATCH, new HttpEntity<>(body, adminH), Map.class);

        // Try to access protected endpoint with old token
        HttpHeaders userH = headers(userToken);
        ResponseEntity<Map> response = restTemplate.exchange(
                baseUrl() + "/v1/users/me", HttpMethod.GET, new HttpEntity<>(userH), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void suspendAdmin_returns400_byAdmin() {
        String adminToken = makeAdminToken();
        String anotherAdminToken = registerAndGetToken("admin2@example.com");
        Long adminId = getUserId(anotherAdminToken);
        userRepository.findByEmail("admin2@example.com").ifPresent(u -> {
            u.setRole(Role.ADMIN);
            userRepository.save(u);
        });

        HttpHeaders h = headers(adminToken);
        String body = "{\"action\":\"SUSPEND\"}";
        ResponseEntity<Map> response = restTemplate.exchange(
                baseUrl() + "/v1/admin/users/" + adminId + "/status",
                HttpMethod.PATCH, new HttpEntity<>(body, h), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void verifyProfessional_returns200() {
        String adminToken = makeAdminToken();
        String proToken = registerAndGetToken("pro@example.com");
        HttpHeaders proH = headers(proToken);
        String profileBody = "{\"displayName\":\"Pro\",\"city\":\"Yaounde\",\"professionalStatus\":\"INDEPENDENT\"}";
        ResponseEntity<Map> profResp = restTemplate.exchange(
                baseUrl() + "/v1/professionals", HttpMethod.POST, new HttpEntity<>(profileBody, proH), Map.class);
        @SuppressWarnings("unchecked")
        Long profileId = ((Number) ((Map<String, Object>) profResp.getBody().get("data")).get("id")).longValue();

        HttpHeaders adminH = headers(adminToken);
        String body = "{\"status\":\"VERIFIED\",\"reason\":\"Documents verified\"}";
        ResponseEntity<Map> response = restTemplate.exchange(
                baseUrl() + "/v1/admin/professionals/" + profileId + "/verification",
                HttpMethod.PATCH, new HttpEntity<>(body, adminH), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void updateStatus_returns400_withInvalidAction() {
        // C1 fix: invalid action must return 400, not silently reactivate
        String adminToken = makeAdminToken();
        String userToken = registerAndGetToken("victim3@example.com");
        Long userId = getUserId(userToken);

        HttpHeaders h = headers(adminToken);
        String body = "{\"action\":\"BAN\"}";  // invalid action
        ResponseEntity<Map> response = restTemplate.exchange(
                baseUrl() + "/v1/admin/users/" + userId + "/status",
                HttpMethod.PATCH, new HttpEntity<>(body, h), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void moderateReview_returns200() {
        // Create a completed booking + review first
        String proToken = registerAndGetToken("pro2@example.com");
        HttpHeaders proH = headers(proToken);
        ResponseEntity<Map> profResp = restTemplate.exchange(
                baseUrl() + "/v1/professionals", HttpMethod.POST,
                new HttpEntity<>("{\"displayName\":\"Pro\",\"city\":\"Yaounde\",\"professionalStatus\":\"INDEPENDENT\"}", proH), Map.class);
        @SuppressWarnings("unchecked")
        Long profileId = ((Number) ((Map<String, Object>) profResp.getBody().get("data")).get("id")).longValue();

        ResponseEntity<Map> svcResp = restTemplate.exchange(
                baseUrl() + "/v1/services", HttpMethod.POST,
                new HttpEntity<>("{\"name\":\"Tresses\",\"category\":\"TRESSES\",\"price\":5000,\"durationMinutes\":60,"
                        + "\"providerType\":\"PROFESSIONAL\",\"providerId\":" + profileId + "}", proH), Map.class);
        @SuppressWarnings("unchecked")
        Long svcId = ((Number) ((Map<String, Object>) svcResp.getBody().get("data")).get("id")).longValue();

        String clientToken = registerAndGetToken("client2@example.com");
        HttpHeaders clientH = headers(clientToken);
        ResponseEntity<Map> bookResp = restTemplate.exchange(
                baseUrl() + "/v1/bookings", HttpMethod.POST,
                new HttpEntity<>("{\"serviceId\":" + svcId + ",\"startAt\":\"2027-02-01T10:00:00Z\"}", clientH), Map.class);
        @SuppressWarnings("unchecked")
        String ref = (String) ((Map<String, Object>) bookResp.getBody().get("data")).get("reference");
        restTemplate.exchange(baseUrl() + "/v1/bookings/" + ref + "/confirm",
                HttpMethod.PATCH, new HttpEntity<>(proH), Map.class);
        restTemplate.exchange(baseUrl() + "/v1/bookings/" + ref + "/complete",
                HttpMethod.PATCH, new HttpEntity<>(proH), Map.class);

        ResponseEntity<Map> bookingResp = restTemplate.exchange(
                baseUrl() + "/v1/bookings/" + ref, HttpMethod.GET, new HttpEntity<>(clientH), Map.class);
        @SuppressWarnings("unchecked")
        Long bookingId = ((Number) ((Map<String, Object>) bookingResp.getBody().get("data")).get("id")).longValue();

        ResponseEntity<Map> reviewResp = restTemplate.exchange(
                baseUrl() + "/v1/reviews", HttpMethod.POST,
                new HttpEntity<>("{\"bookingId\":" + bookingId + ",\"rating\":3,\"comment\":\"Pas terrible\"}", clientH), Map.class);
        @SuppressWarnings("unchecked")
        Long reviewId = ((Number) ((Map<String, Object>) reviewResp.getBody().get("data")).get("id")).longValue();

        String adminToken = makeAdminToken();
        HttpHeaders adminH = headers(adminToken);
        ResponseEntity<Map> response = restTemplate.exchange(
                baseUrl() + "/v1/admin/reviews/" + reviewId + "/status",
                HttpMethod.PATCH, new HttpEntity<>("{\"status\":\"MODERATED\"}", adminH), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    }
}
