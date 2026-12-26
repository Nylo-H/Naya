package com.beautyplatform.users.presentation;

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

class UserControllerIntegrationTest extends BaseIntegrationTest {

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
    private String registerAndGetToken() {
        RegisterRequest req = new RegisterRequest("alice@example.com", "password123", "Alice", "Doe", null);
        ResponseEntity<Map> resp = restTemplate.postForEntity(baseUrl() + "/v1/auth/register", req, Map.class);
        Map<String, Object> data = (Map<String, Object>) resp.getBody().get("data");
        return (String) data.get("accessToken");
    }

    @Test
    void getMe_returns200_withUserProfile() {
        String token = registerAndGetToken();

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        ResponseEntity<Map> response = restTemplate.exchange(
                baseUrl() + "/v1/users/me", HttpMethod.GET, new HttpEntity<>(headers), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) response.getBody().get("data");
        assertThat(data.get("email")).isEqualTo("alice@example.com");
        assertThat(data.get("firstName")).isEqualTo("Alice");
        assertThat(data.get("role")).isEqualTo("CLIENT");
    }

    @Test
    void getMe_returns401_withoutToken() {
        ResponseEntity<Map> response = restTemplate.getForEntity(baseUrl() + "/v1/users/me", Map.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void updateMe_returns200_withUpdatedProfile() {
        String token = registerAndGetToken();

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        headers.setContentType(MediaType.APPLICATION_JSON);
        String body = "{\"firstName\":\"Alicia\",\"lastName\":\"Doe\"}";
        ResponseEntity<Map> response = restTemplate.exchange(
                baseUrl() + "/v1/users/me", HttpMethod.PUT, new HttpEntity<>(body, headers), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) response.getBody().get("data");
        assertThat(data.get("firstName")).isEqualTo("Alicia");
    }

    @Test
    void updateMe_returns400_withInvalidData() {
        String token = registerAndGetToken();

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        headers.setContentType(MediaType.APPLICATION_JSON);
        String body = "{\"firstName\":\"\",\"lastName\":\"Doe\"}";
        ResponseEntity<Map> response = restTemplate.exchange(
                baseUrl() + "/v1/users/me", HttpMethod.PUT, new HttpEntity<>(body, headers), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody().get("success")).isEqualTo(false);
        assertThat(response.getBody().get("errorCode")).isEqualTo("VALIDATION_ERROR");
    }
}
