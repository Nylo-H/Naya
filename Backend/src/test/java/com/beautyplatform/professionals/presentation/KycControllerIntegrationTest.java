package com.beautyplatform.professionals.presentation;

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

class KycControllerIntegrationTest extends BaseIntegrationTest {

    @Autowired private TestRestTemplate restTemplate;

    @BeforeEach
    void setUp() {
        cleanDatabase();
    }

    @SuppressWarnings("unchecked")
    private String registerAndGetToken(String email) {
        RegisterRequest req = new RegisterRequest(email, "password123", "Alice", "Doe", null);
        ResponseEntity<Map> resp = restTemplate.postForEntity(baseUrl() + "/v1/auth/register", req, Map.class);
        return (String) ((Map<String, Object>) resp.getBody().get("data")).get("accessToken");
    }

    private void createProfile(String token) {
        HttpHeaders h = new HttpHeaders();
        h.setBearerAuth(token);
        h.setContentType(MediaType.APPLICATION_JSON);
        String body = "{\"displayName\":\"Alice Pro\",\"city\":\"Yaoundé\",\"professionalStatus\":\"STUDENT\"}";
        restTemplate.exchange(baseUrl() + "/v1/professionals", HttpMethod.POST, new HttpEntity<>(body, h), Map.class);
    }

    private String makeAdminToken() {
        String adminToken = registerAndGetToken("admin@example.com");
        // Directly promote to admin via repository
        userRepository.findByEmail("admin@example.com").ifPresent(u -> {
            u.setRole(Role.ADMIN);
            userRepository.save(u);
        });
        // Re-login to get a new token with ADMIN role
        String loginBody = "{\"email\":\"admin@example.com\",\"password\":\"password123\"}";
        HttpHeaders h = new HttpHeaders();
        h.setContentType(MediaType.APPLICATION_JSON);
        ResponseEntity<Map> resp = restTemplate.postForEntity(
                baseUrl() + "/v1/auth/login", new HttpEntity<>(loginBody, h), Map.class);
        return (String) ((Map<String, Object>) resp.getBody().get("data")).get("accessToken");
    }

    private static final String VALID_KYC_BODY = """
            {"documents":[
                {"documentType":"NATIONAL_ID","documentUrl":"https://cdn/id.jpg","originalFileName":"id.jpg"},
                {"documentType":"PROFESSIONAL_CERTIFICATE","documentUrl":"https://cdn/cert.jpg","originalFileName":"cert.jpg"},
                {"documentType":"SELFIE_PHOTO","documentUrl":"https://cdn/selfie.jpg","originalFileName":"selfie.jpg"}
            ]}""";

    @Test
    void submitKyc_returns201_withAllDocuments() {
        String token = registerAndGetToken("alice@example.com");
        createProfile(token);

        HttpHeaders h = new HttpHeaders();
        h.setBearerAuth(token);
        h.setContentType(MediaType.APPLICATION_JSON);

        ResponseEntity<Map> response = restTemplate.exchange(
                baseUrl() + "/v1/professionals/me/kyc", HttpMethod.POST, new HttpEntity<>(VALID_KYC_BODY, h), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) response.getBody().get("data");
        assertThat(data.get("status")).isEqualTo("PENDING");
    }

    @Test
    void submitKyc_returns400_withMissingDocuments() {
        String token = registerAndGetToken("alice@example.com");
        createProfile(token);

        HttpHeaders h = new HttpHeaders();
        h.setBearerAuth(token);
        h.setContentType(MediaType.APPLICATION_JSON);
        String body = """
                {"documents":[
                    {"documentType":"NATIONAL_ID","documentUrl":"https://cdn/id.jpg","originalFileName":"id.jpg"},
                    {"documentType":"NATIONAL_ID","documentUrl":"https://cdn/id2.jpg","originalFileName":"id2.jpg"},
                    {"documentType":"SELFIE_PHOTO","documentUrl":"https://cdn/selfie.jpg","originalFileName":"selfie.jpg"}
                ]}""";

        ResponseEntity<Map> response = restTemplate.exchange(
                baseUrl() + "/v1/professionals/me/kyc", HttpMethod.POST, new HttpEntity<>(body, h), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void getMyKyc_returns200() {
        String token = registerAndGetToken("alice@example.com");
        createProfile(token);

        HttpHeaders h = new HttpHeaders();
        h.setBearerAuth(token);
        h.setContentType(MediaType.APPLICATION_JSON);
        restTemplate.exchange(baseUrl() + "/v1/professionals/me/kyc", HttpMethod.POST, new HttpEntity<>(VALID_KYC_BODY, h), Map.class);

        ResponseEntity<Map> response = restTemplate.exchange(
                baseUrl() + "/v1/professionals/me/kyc", HttpMethod.GET, new HttpEntity<>(h), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void adminListPending_returns200() {
        String professionalToken = registerAndGetToken("alice@example.com");
        createProfile(professionalToken);

        HttpHeaders ph = new HttpHeaders();
        ph.setBearerAuth(professionalToken);
        ph.setContentType(MediaType.APPLICATION_JSON);
        restTemplate.exchange(baseUrl() + "/v1/professionals/me/kyc", HttpMethod.POST, new HttpEntity<>(VALID_KYC_BODY, ph), Map.class);

        String adminToken = makeAdminToken();
        HttpHeaders ah = new HttpHeaders();
        ah.setBearerAuth(adminToken);

        ResponseEntity<Map> response = restTemplate.exchange(
                baseUrl() + "/v1/admin/kyc", HttpMethod.GET, new HttpEntity<>(ah), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void adminReview_approve_returns200() {
        String professionalToken = registerAndGetToken("alice@example.com");
        createProfile(professionalToken);

        HttpHeaders ph = new HttpHeaders();
        ph.setBearerAuth(professionalToken);
        ph.setContentType(MediaType.APPLICATION_JSON);
        ResponseEntity<Map> submitResp = restTemplate.exchange(
                baseUrl() + "/v1/professionals/me/kyc", HttpMethod.POST, new HttpEntity<>(VALID_KYC_BODY, ph), Map.class);
        @SuppressWarnings("unchecked")
        Long submissionId = ((Number) ((Map<String, Object>) submitResp.getBody().get("data")).get("id")).longValue();

        String adminToken = makeAdminToken();
        HttpHeaders ah = new HttpHeaders();
        ah.setBearerAuth(adminToken);
        ah.setContentType(MediaType.APPLICATION_JSON);
        String reviewBody = "{\"decision\":\"APPROVED\",\"reviewNote\":\"All good\"}";

        ResponseEntity<Map> response = restTemplate.exchange(
                baseUrl() + "/v1/admin/kyc/" + submissionId + "/review",
                HttpMethod.PATCH, new HttpEntity<>(reviewBody, ah), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) response.getBody().get("data");
        assertThat(data.get("status")).isEqualTo("APPROVED");
    }

    @Test
    void adminReview_returns403_whenNotAdmin() {
        String token = registerAndGetToken("alice@example.com");
        HttpHeaders h = new HttpHeaders();
        h.setBearerAuth(token);
        h.setContentType(MediaType.APPLICATION_JSON);
        String reviewBody = "{\"decision\":\"APPROVED\"}";

        ResponseEntity<Map> response = restTemplate.exchange(
                baseUrl() + "/v1/admin/kyc/1/review",
                HttpMethod.PATCH, new HttpEntity<>(reviewBody, h), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void adminListKyc_returns403_whenNotAdmin() {
        // C1 fix: list endpoint must be restricted to admins
        String token = registerAndGetToken("alice@example.com");
        HttpHeaders h = new HttpHeaders();
        h.setBearerAuth(token);

        ResponseEntity<Map> response = restTemplate.exchange(
                baseUrl() + "/v1/admin/kyc", HttpMethod.GET, new HttpEntity<>(h), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }
}
