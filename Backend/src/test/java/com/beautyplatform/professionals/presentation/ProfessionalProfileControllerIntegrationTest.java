package com.beautyplatform.professionals.presentation;

import static org.assertj.core.api.Assertions.assertThat;

import com.beautyplatform.auth.domain.RefreshTokenRepository;
import com.beautyplatform.auth.presentation.dto.RegisterRequest;
import com.beautyplatform.integration.BaseIntegrationTest;
import com.beautyplatform.professionals.domain.ProfessionalProfileRepository;
import com.beautyplatform.users.domain.UserRepository;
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

class ProfessionalProfileControllerIntegrationTest extends BaseIntegrationTest {

    @Autowired private TestRestTemplate restTemplate;
    @Autowired private UserRepository userRepository;
    @Autowired private RefreshTokenRepository refreshTokenRepository;
    @Autowired private ProfessionalProfileRepository profileRepository;

    @BeforeEach
    void setUp() {
        profileRepository.deleteAll();
        refreshTokenRepository.deleteAll();
        userRepository.deleteAll();
    }

    @SuppressWarnings("unchecked")
    private String registerAndGetToken(String email) {
        RegisterRequest req = new RegisterRequest(email, "password123", "Alice", "Doe", null);
        ResponseEntity<Map> resp = restTemplate.postForEntity(baseUrl() + "/v1/auth/register", req, Map.class);
        Map<String, Object> data = (Map<String, Object>) resp.getBody().get("data");
        return (String) data.get("accessToken");
    }

    @SuppressWarnings("unchecked")
    private Long createProfile(String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        headers.setContentType(MediaType.APPLICATION_JSON);
        String body = "{\"displayName\":\"Alice Pro\",\"city\":\"Yaoundé\",\"professionalStatus\":\"STUDENT\"}";
        ResponseEntity<Map> resp = restTemplate.exchange(
                baseUrl() + "/v1/professionals", HttpMethod.POST, new HttpEntity<>(body, headers), Map.class);
        Map<String, Object> data = (Map<String, Object>) resp.getBody().get("data");
        return ((Number) data.get("id")).longValue();
    }

    @Test
    void createProfile_returns201() {
        String token = registerAndGetToken("alice@example.com");
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        headers.setContentType(MediaType.APPLICATION_JSON);
        String body = "{\"displayName\":\"Alice Pro\",\"city\":\"Yaoundé\",\"professionalStatus\":\"STUDENT\"}";

        ResponseEntity<Map> response = restTemplate.exchange(
                baseUrl() + "/v1/professionals", HttpMethod.POST, new HttpEntity<>(body, headers), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) response.getBody().get("data");
        assertThat(data.get("displayName")).isEqualTo("Alice Pro");
        assertThat(data.get("professionalStatus")).isEqualTo("STUDENT");
    }

    @Test
    void getProfile_returns200() {
        String token = registerAndGetToken("alice@example.com");
        Long id = createProfile(token);

        ResponseEntity<Map> response = restTemplate.getForEntity(
                baseUrl() + "/v1/professionals/" + id, Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void listProfiles_returns200_withPagination() {
        String token = registerAndGetToken("alice@example.com");
        createProfile(token);

        ResponseEntity<Map> response = restTemplate.getForEntity(
                baseUrl() + "/v1/professionals?page=0&size=10", Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void updateProfile_returns200_whenOwner() {
        String token = registerAndGetToken("alice@example.com");
        Long id = createProfile(token);

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        headers.setContentType(MediaType.APPLICATION_JSON);
        String body = "{\"displayName\":\"Alice Updated\",\"city\":\"Douala\"}";

        ResponseEntity<Map> response = restTemplate.exchange(
                baseUrl() + "/v1/professionals/" + id, HttpMethod.PUT, new HttpEntity<>(body, headers), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) response.getBody().get("data");
        assertThat(data.get("displayName")).isEqualTo("Alice Updated");
    }

    @Test
    void updateProfile_returns403_whenNotOwner() {
        String aliceToken = registerAndGetToken("alice@example.com");
        Long id = createProfile(aliceToken);
        String bobToken = registerAndGetToken("bob@example.com");

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(bobToken);
        headers.setContentType(MediaType.APPLICATION_JSON);
        String body = "{\"displayName\":\"Hacked\",\"city\":\"Douala\"}";

        ResponseEntity<Map> response = restTemplate.exchange(
                baseUrl() + "/v1/professionals/" + id, HttpMethod.PUT, new HttpEntity<>(body, headers), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void updateStatus_returns200_forValidTransition() {
        String token = registerAndGetToken("alice@example.com");
        createProfile(token);

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);

        ResponseEntity<Map> response = restTemplate.exchange(
                baseUrl() + "/v1/professionals/me/status?newStatus=INDEPENDENT",
                HttpMethod.PATCH, new HttpEntity<>(headers), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void updateStatus_returns400_forInvalidTransition() {
        String token = registerAndGetToken("alice@example.com");
        createProfile(token);

        // First go to INDEPENDENT
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        restTemplate.exchange(
                baseUrl() + "/v1/professionals/me/status?newStatus=INDEPENDENT",
                HttpMethod.PATCH, new HttpEntity<>(headers), Map.class);

        // Try INDEPENDENT -> STUDENT (invalid)
        ResponseEntity<Map> response = restTemplate.exchange(
                baseUrl() + "/v1/professionals/me/status?newStatus=STUDENT",
                HttpMethod.PATCH, new HttpEntity<>(headers), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }
}
