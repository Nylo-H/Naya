package com.beautyplatform.auth.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.beautyplatform.auth.domain.RefreshToken;
import com.beautyplatform.auth.domain.RefreshTokenRepository;
import com.beautyplatform.auth.presentation.dto.AuthResponse;
import com.beautyplatform.auth.presentation.dto.LoginRequest;
import com.beautyplatform.auth.presentation.dto.RegisterRequest;
import com.beautyplatform.common.exception.BusinessException;
import com.beautyplatform.users.domain.Role;
import com.beautyplatform.users.domain.User;
import com.beautyplatform.users.domain.UserRepository;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private JwtService jwtService;
    @Mock private RefreshTokenRepository refreshTokenRepository;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(userRepository, passwordEncoder, jwtService, refreshTokenRepository);
    }

    @Test
    void register_createsUser_andReturnsTokens() {
        RegisterRequest request = new RegisterRequest(
                "alice@example.com", "password123", "Alice", "Doe", null);
        when(userRepository.existsByEmail("alice@example.com")).thenReturn(false);
        when(passwordEncoder.encode("password123")).thenReturn("$2a$hashed");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(1L);
            return u;
        });
        when(jwtService.generateAccessToken(any(User.class))).thenReturn("access-token");
        when(jwtService.generateRefreshTokenValue()).thenReturn("refresh-token-uuid");
        when(jwtService.getAccessTokenExpiration()).thenReturn(900000L);
        when(jwtService.getRefreshTokenExpiration()).thenReturn(604800000L);
        when(refreshTokenRepository.save(any(RefreshToken.class))).thenAnswer(inv -> inv.getArgument(0));

        AuthResponse response = authService.register(request);

        assertThat(response.accessToken()).isEqualTo("access-token");
        assertThat(response.refreshToken()).isEqualTo("refresh-token-uuid");
        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.user().email()).isEqualTo("alice@example.com");
        assertThat(response.user().role()).isEqualTo("CLIENT");

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        assertThat(captor.getValue().getPassword()).isEqualTo("$2a$hashed");
        assertThat(captor.getValue().getRole()).isEqualTo(Role.CLIENT);
    }

    @Test
    void register_throwsConflict_whenEmailExists() {
        RegisterRequest request = new RegisterRequest(
                "taken@example.com", "password123", "Bob", "Smith", null);
        when(userRepository.existsByEmail("taken@example.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> {
                    BusinessException bex = (BusinessException) ex;
                    assertThat(bex.getMessageKey()).isEqualTo("auth.email_already_exists");
                });
    }

    @Test
    void login_returnsTokens_whenCredentialsValid() {
        LoginRequest request = new LoginRequest("alice@example.com", "password123");
        User user = new User();
        user.setId(1L);
        user.setEmail("alice@example.com");
        user.setPassword("$2a$hashed");
        user.setFirstName("Alice");
        user.setLastName("Doe");
        user.setRole(Role.CLIENT);
        user.setActive(true);

        when(userRepository.findByEmail("alice@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("password123", "$2a$hashed")).thenReturn(true);
        when(jwtService.generateAccessToken(user)).thenReturn("access-token");
        when(jwtService.generateRefreshTokenValue()).thenReturn("refresh-uuid");
        when(jwtService.getAccessTokenExpiration()).thenReturn(900000L);
        when(jwtService.getRefreshTokenExpiration()).thenReturn(604800000L);
        when(refreshTokenRepository.save(any(RefreshToken.class))).thenAnswer(inv -> inv.getArgument(0));

        AuthResponse response = authService.login(request);

        assertThat(response.accessToken()).isEqualTo("access-token");
        assertThat(response.user().email()).isEqualTo("alice@example.com");
    }

    @Test
    void login_throwsUnauthorized_whenPasswordWrong() {
        LoginRequest request = new LoginRequest("alice@example.com", "wrong");
        User user = new User();
        user.setId(1L);
        user.setEmail("alice@example.com");
        user.setPassword("$2a$hashed");
        user.setActive(true);

        when(userRepository.findByEmail("alice@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong", "$2a$hashed")).thenReturn(false);

        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> {
                    BusinessException bex = (BusinessException) ex;
                    assertThat(bex.getMessageKey()).isEqualTo("auth.invalid_credentials");
                });
    }

    @Test
    void login_throwsUnauthorized_whenAccountDisabled() {
        LoginRequest request = new LoginRequest("alice@example.com", "password123");
        User user = new User();
        user.setId(1L);
        user.setEmail("alice@example.com");
        user.setPassword("$2a$hashed");
        user.setActive(false);

        when(userRepository.findByEmail("alice@example.com")).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> {
                    BusinessException bex = (BusinessException) ex;
                    assertThat(bex.getMessageKey()).isEqualTo("auth.account_disabled");
                });
    }
}
