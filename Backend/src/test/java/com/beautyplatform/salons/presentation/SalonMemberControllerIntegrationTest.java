package com.beautyplatform.salons.presentation;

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

class SalonMemberControllerIntegrationTest extends BaseIntegrationTest {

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

    @Test
    void addMember_returns201_byOwner() {
        String ownerToken = registerAndGetToken("owner@example.com");
        Long salonId = createSalon(ownerToken);
        String proToken = registerAndGetToken("pro@example.com");
        Long profileId = createProfile(proToken);

        HttpHeaders h = headers(ownerToken);
        String body = "{\"professionalProfileId\":" + profileId + ",\"role\":\"STYLIST\"}";
        ResponseEntity<Map> response = restTemplate.exchange(
                baseUrl() + "/v1/salons/" + salonId + "/members",
                HttpMethod.POST, new HttpEntity<>(body, h), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) response.getBody().get("data");
        assertThat(data.get("status")).isEqualTo("INVITED");
        assertThat(data.get("role")).isEqualTo("STYLIST");
    }

    @Test
    void addMember_returns403_byNonOwner() {
        String ownerToken = registerAndGetToken("owner@example.com");
        Long salonId = createSalon(ownerToken);
        String otherToken = registerAndGetToken("other@example.com");
        String proToken = registerAndGetToken("pro@example.com");
        Long profileId = createProfile(proToken);

        HttpHeaders h = headers(otherToken);
        String body = "{\"professionalProfileId\":" + profileId + ",\"role\":\"STYLIST\"}";
        ResponseEntity<Map> response = restTemplate.exchange(
                baseUrl() + "/v1/salons/" + salonId + "/members",
                HttpMethod.POST, new HttpEntity<>(body, h), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void getMembers_returns200() {
        String ownerToken = registerAndGetToken("owner@example.com");
        Long salonId = createSalon(ownerToken);

        ResponseEntity<Map> response = restTemplate.getForEntity(
                baseUrl() + "/v1/salons/" + salonId + "/members", Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void updateMemberRole_returns200() {
        String ownerToken = registerAndGetToken("owner@example.com");
        Long salonId = createSalon(ownerToken);
        String proToken = registerAndGetToken("pro@example.com");
        Long profileId = createProfile(proToken);

        // Add member first
        HttpHeaders h = headers(ownerToken);
        String addBody = "{\"professionalProfileId\":" + profileId + ",\"role\":\"STYLIST\"}";
        ResponseEntity<Map> addResp = restTemplate.exchange(
                baseUrl() + "/v1/salons/" + salonId + "/members",
                HttpMethod.POST, new HttpEntity<>(addBody, h), Map.class);
        @SuppressWarnings("unchecked")
        Long memberId = ((Number) ((Map<String, Object>) addResp.getBody().get("data")).get("id")).longValue();

        // Update role
        String updateBody = "{\"role\":\"MANAGER\"}";
        ResponseEntity<Map> response = restTemplate.exchange(
                baseUrl() + "/v1/salons/" + salonId + "/members/" + memberId + "/role",
                HttpMethod.PATCH, new HttpEntity<>(updateBody, h), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) response.getBody().get("data");
        assertThat(data.get("role")).isEqualTo("MANAGER");
    }

    @Test
    void removeMember_returns200() {
        String ownerToken = registerAndGetToken("owner@example.com");
        Long salonId = createSalon(ownerToken);
        String proToken = registerAndGetToken("pro@example.com");
        Long profileId = createProfile(proToken);

        HttpHeaders h = headers(ownerToken);
        String addBody = "{\"professionalProfileId\":" + profileId + ",\"role\":\"STYLIST\"}";
        ResponseEntity<Map> addResp = restTemplate.exchange(
                baseUrl() + "/v1/salons/" + salonId + "/members",
                HttpMethod.POST, new HttpEntity<>(addBody, h), Map.class);
        @SuppressWarnings("unchecked")
        Long memberId = ((Number) ((Map<String, Object>) addResp.getBody().get("data")).get("id")).longValue();

        ResponseEntity<Map> response = restTemplate.exchange(
                baseUrl() + "/v1/salons/" + salonId + "/members/" + memberId,
                HttpMethod.DELETE, new HttpEntity<>(h), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void removeMember_returns400_whenOwner() {
        // Add owner as a member with OWNER role, then try to remove
        String ownerToken = registerAndGetToken("owner@example.com");
        Long salonId = createSalon(ownerToken);

        // Add own profile as OWNER member
        String proToken = registerAndGetToken("pro@example.com");
        Long profileId = createProfile(proToken);
        HttpHeaders h = headers(ownerToken);
        String addBody = "{\"professionalProfileId\":" + profileId + ",\"role\":\"OWNER\"}";
        ResponseEntity<Map> addResp = restTemplate.exchange(
                baseUrl() + "/v1/salons/" + salonId + "/members",
                HttpMethod.POST, new HttpEntity<>(addBody, h), Map.class);
        @SuppressWarnings("unchecked")
        Long memberId = ((Number) ((Map<String, Object>) addResp.getBody().get("data")).get("id")).longValue();

        ResponseEntity<Map> response = restTemplate.exchange(
                baseUrl() + "/v1/salons/" + salonId + "/members/" + memberId,
                HttpMethod.DELETE, new HttpEntity<>(h), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void acceptInvitation_returns200() {
        String ownerToken = registerAndGetToken("owner@example.com");
        Long salonId = createSalon(ownerToken);
        String proToken = registerAndGetToken("pro@example.com");
        Long profileId = createProfile(proToken);

        // Owner invites the professional
        HttpHeaders ownerH = headers(ownerToken);
        String addBody = "{\"professionalProfileId\":" + profileId + ",\"role\":\"STYLIST\"}";
        restTemplate.exchange(baseUrl() + "/v1/salons/" + salonId + "/members",
                HttpMethod.POST, new HttpEntity<>(addBody, ownerH), Map.class);

        // Professional accepts
        HttpHeaders proH = headers(proToken);
        ResponseEntity<Map> response = restTemplate.exchange(
                baseUrl() + "/v1/salons/" + salonId + "/members/accept",
                HttpMethod.POST, new HttpEntity<>(proH), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) response.getBody().get("data");
        assertThat(data.get("status")).isEqualTo("ACTIVE");
    }

    @Test
    void acceptInvitation_returns400_whenAlreadyActive() {
        // C2 fix: a SUSPENDED or ACTIVE member cannot re-accept an invitation
        String ownerToken = registerAndGetToken("owner@example.com");
        Long salonId = createSalon(ownerToken);
        String proToken = registerAndGetToken("pro@example.com");
        Long profileId = createProfile(proToken);

        HttpHeaders ownerH = headers(ownerToken);
        String addBody = "{\"professionalProfileId\":" + profileId + ",\"role\":\"STYLIST\"}";
        restTemplate.exchange(baseUrl() + "/v1/salons/" + salonId + "/members",
                HttpMethod.POST, new HttpEntity<>(addBody, ownerH), Map.class);

        HttpHeaders proH = headers(proToken);
        // Accept once - OK
        restTemplate.exchange(baseUrl() + "/v1/salons/" + salonId + "/members/accept",
                HttpMethod.POST, new HttpEntity<>(proH), Map.class);

        // Accept again - must fail (already ACTIVE)
        ResponseEntity<Map> response = restTemplate.exchange(
                baseUrl() + "/v1/salons/" + salonId + "/members/accept",
                HttpMethod.POST, new HttpEntity<>(proH), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }
}
