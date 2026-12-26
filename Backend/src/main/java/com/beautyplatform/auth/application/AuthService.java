package com.beautyplatform.auth.application;

import com.beautyplatform.auth.domain.RefreshToken;
import com.beautyplatform.auth.domain.RefreshTokenRepository;
import com.beautyplatform.auth.presentation.dto.AuthResponse;
import com.beautyplatform.auth.presentation.dto.ForgotPasswordRequest;
import com.beautyplatform.auth.presentation.dto.LoginRequest;
import com.beautyplatform.auth.presentation.dto.RefreshTokenRequest;
import com.beautyplatform.auth.presentation.dto.RegisterRequest;
import com.beautyplatform.auth.presentation.dto.ResetPasswordRequest;
import com.beautyplatform.auth.presentation.dto.VerifyEmailRequest;
import com.beautyplatform.common.exception.BusinessException;
import com.beautyplatform.common.exception.ErrorCode;
import com.beautyplatform.users.domain.Role;
import com.beautyplatform.users.domain.User;
import com.beautyplatform.users.domain.UserRepository;
import com.beautyplatform.users.presentation.dto.UserResponse;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RefreshTokenRepository refreshTokenRepository;

    @Value("${app.dev-mode:false}")
    private boolean devMode;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder,
                       JwtService jwtService, RefreshTokenRepository refreshTokenRepository) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.refreshTokenRepository = refreshTokenRepository;
    }

    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.email())) {
            throw new BusinessException("auth.email_already_exists", ErrorCode.CONFLICT);
        }

        User user = new User();
        user.setEmail(request.email());
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setFirstName(request.firstName());
        user.setLastName(request.lastName());
        user.setPhoneNumber(request.phoneNumber());
        user.setRole(Role.CLIENT);

        user = userRepository.save(user);

        return buildAuthResponse(user);
    }

    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByEmail(request.email())
                .orElseThrow(() -> new BusinessException("auth.invalid_credentials", ErrorCode.UNAUTHORIZED));

        if (!user.isActive()) {
            throw new BusinessException("auth.account_disabled", ErrorCode.UNAUTHORIZED);
        }

        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new BusinessException("auth.invalid_credentials", ErrorCode.UNAUTHORIZED);
        }

        return buildAuthResponse(user);
    }

    public AuthResponse refresh(RefreshTokenRequest request) {
        RefreshToken refreshToken = refreshTokenRepository.findByToken(request.refreshToken())
                .orElseThrow(() -> new BusinessException("auth.token_invalid", ErrorCode.UNAUTHORIZED));

        if (refreshToken.isRevoked()) {
            // Token family rotation: revoke all sessions — potential token theft
            refreshTokenRepository.revokeAllByUserId(refreshToken.getUserId());
            throw new BusinessException("auth.token_revoked", ErrorCode.UNAUTHORIZED);
        }

        if (refreshToken.isExpired()) {
            throw new BusinessException("auth.token_expired", ErrorCode.UNAUTHORIZED);
        }

        refreshToken.setRevoked(true);

        User user = userRepository.findById(refreshToken.getUserId())
                .orElseThrow(() -> new BusinessException("auth.token_invalid", ErrorCode.UNAUTHORIZED));

        return buildAuthResponse(user);
    }

    public void logout(String refreshTokenValue) {
        refreshTokenRepository.findByToken(refreshTokenValue)
                .ifPresent(token -> token.setRevoked(true));
    }

    private AuthResponse buildAuthResponse(User user) {
        String accessToken = jwtService.generateAccessToken(user);

        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setToken(jwtService.generateRefreshTokenValue());
        refreshToken.setUserId(user.getId());
        refreshToken.setExpiresAt(Instant.now().plusMillis(jwtService.getRefreshTokenExpiration()));
        refreshTokenRepository.save(refreshToken);

        return AuthResponse.of(accessToken, refreshToken.getToken(),
                jwtService.getAccessTokenExpiration(), UserResponse.from(user));
    }

    public Map<String, String> forgotPassword(ForgotPasswordRequest request) {
        String token = jwtService.generateRefreshTokenValue();
        userRepository.findByEmail(request.email()).ifPresent(user -> {
            user.setPasswordResetToken(token);
            user.setPasswordResetTokenExpiresAt(Instant.now().plus(1, ChronoUnit.HOURS));
            userRepository.save(user);
        });
        Map<String, String> response = new java.util.HashMap<>();
        response.put("message", "If an account exists, a reset link has been sent");
        // Return token only in dev mode — in production, send via email
        if (devMode) {
            response.put("resetToken", token);
        }
        return response;
    }

    public void resetPassword(ResetPasswordRequest request) {
        User user = userRepository.findByPasswordResetToken(request.token())
                .orElseThrow(() -> new BusinessException("auth.token_invalid", ErrorCode.BAD_REQUEST));

        if (user.getPasswordResetTokenExpiresAt() == null ||
                user.getPasswordResetTokenExpiresAt().isBefore(Instant.now())) {
            throw new BusinessException("auth.token_expired", ErrorCode.BAD_REQUEST);
        }

        user.setPassword(passwordEncoder.encode(request.newPassword()));
        user.setPasswordResetToken(null);
        user.setPasswordResetTokenExpiresAt(null);
        userRepository.save(user);
        refreshTokenRepository.revokeAllByUserId(user.getId());
    }

    public Map<String, String> sendEmailVerification(ForgotPasswordRequest request) {
        String token = jwtService.generateRefreshTokenValue();
        userRepository.findByEmail(request.email()).ifPresent(user -> {
            user.setEmailVerificationToken(token);
            user.setEmailVerificationTokenExpiresAt(Instant.now().plus(24, ChronoUnit.HOURS));
            userRepository.save(user);
        });
        Map<String, String> response = new java.util.HashMap<>();
        // Return token only in dev mode — in production, send via email
        if (devMode) {
            response.put("verificationToken", token);
        }
        return response;
    }

    public void verifyEmail(VerifyEmailRequest request) {
        User user = userRepository.findByEmailVerificationToken(request.token())
                .orElseThrow(() -> new BusinessException("auth.token_invalid", ErrorCode.BAD_REQUEST));

        if (user.getEmailVerificationTokenExpiresAt() == null ||
                user.getEmailVerificationTokenExpiresAt().isBefore(Instant.now())) {
            throw new BusinessException("auth.token_expired", ErrorCode.BAD_REQUEST);
        }

        user.setEmailVerified(true);
        user.setEmailVerificationToken(null);
        user.setEmailVerificationTokenExpiresAt(null);
        userRepository.save(user);
    }
}
