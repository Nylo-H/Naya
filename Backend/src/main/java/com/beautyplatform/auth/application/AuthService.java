package com.beautyplatform.auth.application;

import com.beautyplatform.auth.domain.RefreshToken;
import com.beautyplatform.auth.domain.RefreshTokenRepository;
import com.beautyplatform.auth.presentation.dto.AuthResponse;
import com.beautyplatform.auth.presentation.dto.LoginRequest;
import com.beautyplatform.auth.presentation.dto.RefreshTokenRequest;
import com.beautyplatform.auth.presentation.dto.RegisterRequest;
import com.beautyplatform.common.exception.BusinessException;
import com.beautyplatform.common.exception.ErrorCode;
import com.beautyplatform.users.domain.Role;
import com.beautyplatform.users.domain.User;
import com.beautyplatform.users.domain.UserRepository;
import com.beautyplatform.users.presentation.dto.UserResponse;
import java.time.Instant;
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
}
