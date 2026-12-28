package com.beautyplatform.notifications.presentation;

import static org.assertj.core.api.Assertions.assertThat;

import com.beautyplatform.auth.presentation.dto.RegisterRequest;
import com.beautyplatform.integration.BaseIntegrationTest;
import com.beautyplatform.notifications.application.NotificationService;
import com.beautyplatform.notifications.domain.NotificationType;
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

class NotificationControllerIntegrationTest extends BaseIntegrationTest {

    @Autowired private TestRestTemplate restTemplate;
    @Autowired private NotificationService notificationService;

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

    private HttpHeaders headers(String token) {
        HttpHeaders h = new HttpHeaders();
        h.setBearerAuth(token);
        h.setContentType(MediaType.APPLICATION_JSON);
        return h;
    }

    @Test
    void getNotifications_returns200_paginated() {
        String token = registerAndGetToken("alice@example.com");
        Long userId = getUserId(token);
        notificationService.notify(userId, NotificationType.BOOKING_CREATED,
                "Nouvelle réservation", "Vous avez une nouvelle réservation", "b1");

        HttpHeaders h = headers(token);
        ResponseEntity<Map> response = restTemplate.exchange(
                baseUrl() + "/v1/notifications", HttpMethod.GET, new HttpEntity<>(h), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) response.getBody().get("data");
        assertThat(data.get("totalElements")).isNotNull();
    }

    @Test
    void countUnread_returns200_withCount() {
        String token = registerAndGetToken("alice@example.com");
        Long userId = getUserId(token);
        notificationService.notify(userId, NotificationType.BOOKING_CONFIRMED,
                "Confirmée", "Votre réservation est confirmée", "b2");

        HttpHeaders h = headers(token);
        ResponseEntity<Map> response = restTemplate.exchange(
                baseUrl() + "/v1/notifications/unread-count", HttpMethod.GET, new HttpEntity<>(h), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) response.getBody().get("data");
        assertThat(((Number) data.get("count")).longValue()).isGreaterThanOrEqualTo(1L);
    }

    @Test
    @SuppressWarnings("unchecked")
    void markAsRead_returns200() {
        String token = registerAndGetToken("alice@example.com");
        Long userId = getUserId(token);
        notificationService.notify(userId, NotificationType.NEW_REVIEW,
                "Nouvel avis", "Vous avez reçu un avis", "r1");

        // Get notification id
        HttpHeaders h = headers(token);
        ResponseEntity<Map> listResp = restTemplate.exchange(
                baseUrl() + "/v1/notifications", HttpMethod.GET, new HttpEntity<>(h), Map.class);
        Map<String, Object> page = (Map<String, Object>) listResp.getBody().get("data");
        java.util.List<Map<String, Object>> content = (java.util.List<Map<String, Object>>) page.get("content");
        Long notifId = ((Number) content.get(0).get("id")).longValue();

        ResponseEntity<Map> response = restTemplate.exchange(
                baseUrl() + "/v1/notifications/" + notifId + "/read",
                HttpMethod.PATCH, new HttpEntity<>(h), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        Map<String, Object> data = (Map<String, Object>) response.getBody().get("data");
        assertThat(data.get("read")).isEqualTo(true);
    }

    @Test
    @SuppressWarnings("unchecked")
    void markAsRead_returns403_whenNotOwner() {
        String aliceToken = registerAndGetToken("alice@example.com");
        Long aliceId = getUserId(aliceToken);
        notificationService.notify(aliceId, NotificationType.BOOKING_CANCELLED,
                "Annulée", "Annulation", "b3");

        // Get Alice's notification id
        HttpHeaders aliceH = headers(aliceToken);
        ResponseEntity<Map> listResp = restTemplate.exchange(
                baseUrl() + "/v1/notifications", HttpMethod.GET, new HttpEntity<>(aliceH), Map.class);
        Map<String, Object> page = (Map<String, Object>) listResp.getBody().get("data");
        java.util.List<Map<String, Object>> content = (java.util.List<Map<String, Object>>) page.get("content");
        Long notifId = ((Number) content.get(0).get("id")).longValue();

        // Bob tries to mark it as read
        String bobToken = registerAndGetToken("bob@example.com");
        HttpHeaders bobH = headers(bobToken);
        ResponseEntity<Map> response = restTemplate.exchange(
                baseUrl() + "/v1/notifications/" + notifId + "/read",
                HttpMethod.PATCH, new HttpEntity<>(bobH), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void notifyOnBookingCreated_createsNotification() {
        // Create a professional + service, then book to trigger notification
        String proToken = registerAndGetToken("pro@example.com");
        Long proUserId = getUserId(proToken);

        HttpHeaders proH = headers(proToken);
        String profileBody = "{\"displayName\":\"Pro\",\"city\":\"Yaounde\",\"professionalStatus\":\"INDEPENDENT\"}";
        ResponseEntity<Map> profResp = restTemplate.exchange(
                baseUrl() + "/v1/professionals", HttpMethod.POST, new HttpEntity<>(profileBody, proH), Map.class);
        @SuppressWarnings("unchecked")
        Long profileId = ((Number) ((Map<String, Object>) profResp.getBody().get("data")).get("id")).longValue();

        String svcBody = "{\"name\":\"Tresses\",\"category\":\"TRESSES\",\"price\":5000,\"durationMinutes\":60,"
                + "\"providerType\":\"PROFESSIONAL\",\"providerId\":" + profileId + "}";
        ResponseEntity<Map> svcResp = restTemplate.exchange(
                baseUrl() + "/v1/services", HttpMethod.POST, new HttpEntity<>(svcBody, proH), Map.class);
        @SuppressWarnings("unchecked")
        Long serviceId = ((Number) ((Map<String, Object>) svcResp.getBody().get("data")).get("id")).longValue();

        // Client books
        String clientToken = registerAndGetToken("client@example.com");
        HttpHeaders clientH = headers(clientToken);
        String bookBody = "{\"serviceId\":" + serviceId + ",\"startAt\":\""
                + Instant.now().plus(1, ChronoUnit.DAYS) + "\"}";
        restTemplate.exchange(baseUrl() + "/v1/bookings", HttpMethod.POST,
                new HttpEntity<>(bookBody, clientH), Map.class);

        // Check professional has a notification
        ResponseEntity<Map> countResp = restTemplate.exchange(
                baseUrl() + "/v1/notifications/unread-count", HttpMethod.GET, new HttpEntity<>(proH), Map.class);

        assertThat(countResp.getStatusCode()).isEqualTo(HttpStatus.OK);
        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) countResp.getBody().get("data");
        assertThat(((Number) data.get("count")).longValue()).isGreaterThanOrEqualTo(1L);
    }
}
