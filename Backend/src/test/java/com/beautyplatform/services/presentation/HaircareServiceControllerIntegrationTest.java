package com.beautyplatform.services.presentation;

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

class HaircareServiceControllerIntegrationTest extends BaseIntegrationTest {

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
    private Long createSalon(String token) {
        HttpHeaders h = headers(token);
        String body = "{\"name\":\"Salon\",\"city\":\"Yaounde\"}";
        ResponseEntity<Map> resp = restTemplate.exchange(
                baseUrl() + "/v1/salons", HttpMethod.POST, new HttpEntity<>(body, h), Map.class);
        return ((Number) ((Map<String, Object>) resp.getBody().get("data")).get("id")).longValue();
    }

    private HttpHeaders headers(String token) {
        HttpHeaders h = new HttpHeaders();
        h.setBearerAuth(token);
        h.setContentType(MediaType.APPLICATION_JSON);
        return h;
    }

    private String serviceBody(String providerType, Long providerId) {
        return "{\"name\":\"Tresses Box\",\"category\":\"TRESSES\",\"price\":5000,\"durationMinutes\":120,"
                + "\"providerType\":\"" + providerType + "\",\"providerId\":" + providerId + "}";
    }

    @Test
    void createService_returns201_forProfessional() {
        String token = registerAndGetToken("pro@example.com");
        Long profileId = createProfile(token);

        HttpHeaders h = headers(token);
        ResponseEntity<Map> response = restTemplate.exchange(
                baseUrl() + "/v1/services", HttpMethod.POST,
                new HttpEntity<>(serviceBody("PROFESSIONAL", profileId), h), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) response.getBody().get("data");
        assertThat(data.get("name")).isEqualTo("Tresses Box");
        assertThat(((Number) data.get("price")).longValue()).isEqualTo(5000L);
    }

    @Test
    void createService_returns201_forSalon() {
        String ownerToken = registerAndGetToken("owner@example.com");
        Long ownerProfileId = createProfile(ownerToken);
        Long salonId = createSalon(ownerToken);

        // Add owner as OWNER member, then accept invitation to become ACTIVE
        HttpHeaders h = headers(ownerToken);
        String addMemberBody = "{\"professionalProfileId\":" + ownerProfileId + ",\"role\":\"OWNER\"}";
        restTemplate.exchange(baseUrl() + "/v1/salons/" + salonId + "/members",
                HttpMethod.POST, new HttpEntity<>(addMemberBody, h), Map.class);
        // Accept invitation to activate membership
        restTemplate.exchange(baseUrl() + "/v1/salons/" + salonId + "/members/accept",
                HttpMethod.POST, new HttpEntity<>(h), Map.class);

        ResponseEntity<Map> response = restTemplate.exchange(
                baseUrl() + "/v1/services", HttpMethod.POST,
                new HttpEntity<>(serviceBody("SALON", salonId), h), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
    }

    @Test
    void createService_returns400_withNegativePrice() {
        String token = registerAndGetToken("pro@example.com");
        Long profileId = createProfile(token);

        HttpHeaders h = headers(token);
        String body = "{\"name\":\"Tresses\",\"category\":\"TRESSES\",\"price\":-100,\"durationMinutes\":60,"
                + "\"providerType\":\"PROFESSIONAL\",\"providerId\":" + profileId + "}";
        ResponseEntity<Map> response = restTemplate.exchange(
                baseUrl() + "/v1/services", HttpMethod.POST, new HttpEntity<>(body, h), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void createService_returns403_whenNotOwnerOfProfile() {
        String aliceToken = registerAndGetToken("alice@example.com");
        Long aliceProfileId = createProfile(aliceToken);
        String bobToken = registerAndGetToken("bob@example.com");

        HttpHeaders h = headers(bobToken);
        ResponseEntity<Map> response = restTemplate.exchange(
                baseUrl() + "/v1/services", HttpMethod.POST,
                new HttpEntity<>(serviceBody("PROFESSIONAL", aliceProfileId), h), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void listServices_byProvider_returns200() {
        String token = registerAndGetToken("pro@example.com");
        Long profileId = createProfile(token);
        HttpHeaders h = headers(token);
        restTemplate.exchange(baseUrl() + "/v1/services", HttpMethod.POST,
                new HttpEntity<>(serviceBody("PROFESSIONAL", profileId), h), Map.class);

        ResponseEntity<Map> response = restTemplate.getForEntity(
                baseUrl() + "/v1/services?providerType=PROFESSIONAL&providerId=" + profileId, Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void listServices_byCategory_returns200() {
        String token = registerAndGetToken("pro@example.com");
        Long profileId = createProfile(token);
        HttpHeaders h = headers(token);
        restTemplate.exchange(baseUrl() + "/v1/services", HttpMethod.POST,
                new HttpEntity<>(serviceBody("PROFESSIONAL", profileId), h), Map.class);

        ResponseEntity<Map> response = restTemplate.getForEntity(
                baseUrl() + "/v1/services?category=TRESSES", Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    @SuppressWarnings("unchecked")
    void updateService_returns403_whenNotOwner() {
        String aliceToken = registerAndGetToken("alice@example.com");
        Long aliceProfileId = createProfile(aliceToken);
        HttpHeaders aliceH = headers(aliceToken);
        ResponseEntity<Map> createResp = restTemplate.exchange(
                baseUrl() + "/v1/services", HttpMethod.POST,
                new HttpEntity<>(serviceBody("PROFESSIONAL", aliceProfileId), aliceH), Map.class);
        Long serviceId = ((Number) ((Map<String, Object>) createResp.getBody().get("data")).get("id")).longValue();

        String bobToken = registerAndGetToken("bob@example.com");
        HttpHeaders bobH = headers(bobToken);
        String updateBody = "{\"name\":\"Hacked\",\"category\":\"TRESSES\",\"price\":1000,\"durationMinutes\":30}";
        ResponseEntity<Map> response = restTemplate.exchange(
                baseUrl() + "/v1/services/" + serviceId, HttpMethod.PUT,
                new HttpEntity<>(updateBody, bobH), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @SuppressWarnings("unchecked")
    void deleteService_returns200_whenOwner() {
        String token = registerAndGetToken("pro@example.com");
        Long profileId = createProfile(token);
        HttpHeaders h = headers(token);
        ResponseEntity<Map> createResp = restTemplate.exchange(
                baseUrl() + "/v1/services", HttpMethod.POST,
                new HttpEntity<>(serviceBody("PROFESSIONAL", profileId), h), Map.class);
        Long serviceId = ((Number) ((Map<String, Object>) createResp.getBody().get("data")).get("id")).longValue();

        ResponseEntity<Map> response = restTemplate.exchange(
                baseUrl() + "/v1/services/" + serviceId, HttpMethod.DELETE,
                new HttpEntity<>(h), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    }
}
