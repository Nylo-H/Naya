package com.beautyplatform.auth.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.beautyplatform.auth.domain.RefreshToken;
import com.beautyplatform.auth.domain.RefreshTokenRepository;
import com.beautyplatform.auth.presentation.dto.AuthResponse;
import com.beautyplatform.auth.presentation.dto.RefreshTokenRequest;
import com.beautyplatform.common.exception.BusinessException;
import com.beautyplatform.users.domain.Role;
import com.beautyplatform.users.domain.User;
import com.beautyplatform.users.domain.UserRepository;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceRefreshTest {

    @Mock private UserRepository userRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private JwtService jwtService;
    @Mock private RefreshTokenRepository refreshTokenRepository;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(userRepository, passwordEncoder, jwtService, refreshTokenRepository);
    }

    private User createTestUser() {
        User user = new User();
        user.setId(1L);
        user.setEmail("alice@example.com");
        user.setFirstName("Alice");
        user.setLastName("Doe");
        user.setRole(Role.CLIENT);
        user.setActive(true);
        return user;
    }

    private RefreshToken createValidToken() {
        RefreshToken token = new RefreshToken();
        token.setId(1L);
        token.setToken("valid-uuid");
        token.setUserId(1L);
        token.setExpiresAt(Instant.now().plus(7, ChronoUnit.DAYS));
        token.setRevoked(false);
        return token;
    }

    @Test
    void refresh_returnsNewTokens_whenValid() {
        RefreshToken existingToken = createValidToken();
        User user = createTestUser();

        when(refreshTokenRepository.findByToken("valid-uuid")).thenReturn(Optional.of(existingToken));
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(jwtService.generateAccessToken(user)).thenReturn("new-access-token");
        when(jwtService.generateRefreshTokenValue()).thenReturn("new-refresh-uuid");
        when(jwtService.getAccessTokenExpiration()).thenReturn(900000L);
        when(jwtService.getRefreshTokenExpiration()).thenReturn(604800000L);
        when(refreshTokenRepository.save(any(RefreshToken.class))).thenAnswer(inv -> inv.getArgument(0));

        AuthResponse response = authService.refresh(new RefreshTokenRequest("valid-uuid"));

        assertThat(response.accessToken()).isEqualTo("new-access-token");
        assertThat(response.refreshToken()).isEqualTo("new-refresh-uuid");
        assertThat(existingToken.isRevoked()).isTrue();
    }

    @Test
    void refresh_throwsUnauthorized_whenTokenRevoked() {
        RefreshToken revokedToken = createValidToken();
        revokedToken.setRevoked(true);

        when(refreshTokenRepository.findByToken("valid-uuid")).thenReturn(Optional.of(revokedToken));

        assertThatThrownBy(() -> authService.refresh(new RefreshTokenRequest("valid-uuid")))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getMessageKey()).isEqualTo("auth.token_revoked"));
    }

    @Test
    void refresh_throwsUnauthorized_whenTokenExpired() {
        RefreshToken expiredToken = createValidToken();
        expiredToken.setExpiresAt(Instant.now().minus(1, ChronoUnit.DAYS));

        when(refreshTokenRepository.findByToken("valid-uuid")).thenReturn(Optional.of(expiredToken));

        assertThatThrownBy(() -> authService.refresh(new RefreshTokenRequest("valid-uuid")))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getMessageKey()).isEqualTo("auth.token_expired"));
    }

    @Test
    void logout_revokesToken() {
        RefreshToken token = createValidToken();
        when(refreshTokenRepository.findByToken("valid-uuid")).thenReturn(Optional.of(token));

        authService.logout("valid-uuid");

        assertThat(token.isRevoked()).isTrue();
    }
}
