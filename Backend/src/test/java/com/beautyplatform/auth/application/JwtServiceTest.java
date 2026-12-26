package com.beautyplatform.auth.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.beautyplatform.users.domain.Role;
import com.beautyplatform.users.domain.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class JwtServiceTest {

    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService(
                "test-secret-key-must-be-at-least-32-characters-long",
                900000L,
                604800000L
        );
    }

    private User createTestUser() {
        User user = new User();
        user.setId(42L);
        user.setEmail("alice@example.com");
        user.setRole(Role.CLIENT);
        return user;
    }

    @Test
    void generateAccessToken_containsUserClaims() {
        User user = createTestUser();

        String token = jwtService.generateAccessToken(user);

        assertThat(token).isNotBlank();
        assertThat(jwtService.extractUserId(token)).isEqualTo(42L);
        assertThat(jwtService.extractEmail(token)).isEqualTo("alice@example.com");
        assertThat(jwtService.isTokenValid(token)).isTrue();
    }

    @Test
    void isTokenValid_returnsFalse_forExpiredToken() {
        JwtService shortLivedService = new JwtService(
                "test-secret-key-must-be-at-least-32-characters-long",
                -1000L,
                604800000L
        );
        User user = createTestUser();

        String token = shortLivedService.generateAccessToken(user);

        assertThat(shortLivedService.isTokenValid(token)).isFalse();
    }

    @Test
    void isTokenValid_returnsFalse_forTamperedToken() {
        User user = createTestUser();
        String token = jwtService.generateAccessToken(user);

        String tampered = token.substring(0, token.length() - 5) + "XXXXX";

        assertThat(jwtService.isTokenValid(tampered)).isFalse();
    }

    @Test
    void extractUserId_returnsCorrectId() {
        User user = createTestUser();
        user.setId(99L);

        String token = jwtService.generateAccessToken(user);

        assertThat(jwtService.extractUserId(token)).isEqualTo(99L);
    }
}
