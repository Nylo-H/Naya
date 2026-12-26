package com.beautyplatform.auth.presentation;

import static org.assertj.core.api.Assertions.assertThat;

import com.beautyplatform.auth.presentation.dto.LoginRequest;
import com.beautyplatform.auth.presentation.dto.RefreshTokenRequest;
import com.beautyplatform.auth.presentation.dto.RegisterRequest;
import com.beautyplatform.auth.domain.RefreshTokenRepository;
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
import org.springframework.http.ResponseEntity;

class AuthControllerIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @Autowired
    private ProfessionalProfileRepository profileRepository;

    @BeforeEach
    void setUp() {
        profileRepository.deleteAll();
        refreshTokenRepository.deleteAll();
        userRepository.deleteAll();
    }

    private RegisterRequest validRegister() {
        return new RegisterRequest("alice@example.com", "password123", "Alice", "Doe", null);
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> registerAndGetData() {
        ResponseEntity<Map> resp = restTemplate.postForEntity(
                baseUrl() + "/v1/auth/register", validRegister(), Map.class);
        return (Map<String, Object>) resp.getBody().get("data");
    }

    @Test
    void register_returns201_withTokens() {
        ResponseEntity<Map> response = restTemplate.postForEntity(
                baseUrl() + "/v1/auth/register", validRegister(), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody().get("success")).isEqualTo(true);

        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) response.getBody().get("data");
        assertThat(data.get("accessToken")).isNotNull();
        assertThat(data.get("refreshToken")).isNotNull();
        assertThat(data.get("tokenType")).isEqualTo("Bearer");
    }

    @Test
    void register_returns409_whenEmailExists() {
        restTemplate.postForEntity(baseUrl() + "/v1/auth/register", validRegister(), Map.class);

        ResponseEntity<Map> response = restTemplate.postForEntity(
                baseUrl() + "/v1/auth/register", validRegister(), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody().get("success")).isEqualTo(false);
    }

    @Test
    void login_returns200_withTokens() {
        restTemplate.postForEntity(baseUrl() + "/v1/auth/register", validRegister(), Map.class);

        LoginRequest loginRequest = new LoginRequest("alice@example.com", "password123");
        ResponseEntity<Map> response = restTemplate.postForEntity(
                baseUrl() + "/v1/auth/login", loginRequest, Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody().get("success")).isEqualTo(true);
    }

    @Test
    void login_returns401_whenBadPassword() {
        restTemplate.postForEntity(baseUrl() + "/v1/auth/register", validRegister(), Map.class);

        LoginRequest loginRequest = new LoginRequest("alice@example.com", "wrongpassword");
        ResponseEntity<Map> response = restTemplate.postForEntity(
                baseUrl() + "/v1/auth/login", loginRequest, Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void refresh_returns200_withNewTokens() {
        Map<String, Object> data = registerAndGetData();
        String refreshToken = (String) data.get("refreshToken");

        RefreshTokenRequest refreshRequest = new RefreshTokenRequest(refreshToken);
        ResponseEntity<Map> response = restTemplate.postForEntity(
                baseUrl() + "/v1/auth/refresh", refreshRequest, Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        @SuppressWarnings("unchecked")
        Map<String, Object> newData = (Map<String, Object>) response.getBody().get("data");
        assertThat(newData.get("accessToken")).isNotNull();
        assertThat(newData.get("refreshToken")).isNotNull();
        assertThat(newData.get("refreshToken")).isNotEqualTo(refreshToken);
    }

    @Test
    void logout_returns200() {
        Map<String, Object> data = registerAndGetData();
        String refreshToken = (String) data.get("refreshToken");

        RefreshTokenRequest logoutRequest = new RefreshTokenRequest(refreshToken);
        ResponseEntity<Map> response = restTemplate.postForEntity(
                baseUrl() + "/v1/auth/logout", logoutRequest, Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void protectedEndpoint_returns401_withoutToken() {
        ResponseEntity<Map> response = restTemplate.getForEntity(
                baseUrl() + "/v1/users/me", Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("success")).isEqualTo(false);
        assertThat(response.getBody().get("errorCode")).isEqualTo("UNAUTHORIZED");
    }

    @Test
    void protectedEndpoint_returns401_withExpiredToken() {
        String expiredToken = "eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiIxIiwiZXhwIjoxfQ.invalid";

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(expiredToken);
        HttpEntity<Void> entity = new HttpEntity<>(headers);

        ResponseEntity<Map> response = restTemplate.exchange(
                baseUrl() + "/v1/users/me", HttpMethod.GET, entity, Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }
}
