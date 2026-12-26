package com.beautyplatform.auth.presentation;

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

class AuthPasswordResetIntegrationTest extends BaseIntegrationTest {

    @Autowired private TestRestTemplate restTemplate;

    @BeforeEach
    void setUp() {
        cleanDatabase();
    }

    private void registerUser() {
        RegisterRequest req = new RegisterRequest("alice@example.com", "password123", "Alice", "Doe", null);
        restTemplate.postForEntity(baseUrl() + "/v1/auth/register", req, Map.class);
    }

    @Test
    void forgotPassword_returns200_always() {
        registerUser();

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        String body = "{\"email\":\"alice@example.com\"}";
        ResponseEntity<Map> response = restTemplate.exchange(
                baseUrl() + "/v1/auth/forgot-password",
                HttpMethod.POST, new HttpEntity<>(body, headers), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody().get("success")).isEqualTo(true);
    }

    @Test
    void forgotPassword_returns200_forNonExistentEmail() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        String body = "{\"email\":\"nobody@example.com\"}";
        ResponseEntity<Map> response = restTemplate.exchange(
                baseUrl() + "/v1/auth/forgot-password",
                HttpMethod.POST, new HttpEntity<>(body, headers), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void resetPassword_returns200_withValidToken() {
        registerUser();

        // Get the reset token from the forgot-password response (dev mode returns token)
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        ResponseEntity<Map> forgotResp = restTemplate.exchange(
                baseUrl() + "/v1/auth/forgot-password",
                HttpMethod.POST, new HttpEntity<>("{\"email\":\"alice@example.com\"}", headers), Map.class);
        @SuppressWarnings("unchecked")
        String token = (String) ((Map<String, Object>) forgotResp.getBody().get("data")).get("resetToken");

        String resetBody = "{\"token\":\"" + token + "\",\"newPassword\":\"newpassword123\"}";
        ResponseEntity<Map> response = restTemplate.exchange(
                baseUrl() + "/v1/auth/reset-password",
                HttpMethod.POST, new HttpEntity<>(resetBody, headers), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void verifyEmail_returns200_withValidToken() {
        registerUser();

        // Get the verification token from forgot-password endpoint (dev mode)
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        ResponseEntity<Map> verifyResp = restTemplate.exchange(
                baseUrl() + "/v1/auth/send-verification",
                HttpMethod.POST, new HttpEntity<>("{\"email\":\"alice@example.com\"}", headers), Map.class);
        @SuppressWarnings("unchecked")
        String token = (String) ((Map<String, Object>) verifyResp.getBody().get("data")).get("verificationToken");

        String verifyBody = "{\"token\":\"" + token + "\"}";
        ResponseEntity<Map> response = restTemplate.exchange(
                baseUrl() + "/v1/auth/verify-email",
                HttpMethod.POST, new HttpEntity<>(verifyBody, headers), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    }
}
