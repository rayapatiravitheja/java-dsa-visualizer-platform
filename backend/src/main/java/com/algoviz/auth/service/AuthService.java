package com.algoviz.auth.service;

import com.algoviz.auth.api.AuthModuleService;
import com.algoviz.auth.api.AuthTokenResponse;
import com.algoviz.auth.api.ChangePasswordRequest;
import com.algoviz.auth.api.LoginRequest;
import com.algoviz.auth.api.RefreshTokenRequest;
import com.algoviz.auth.api.RegisterRequest;
import com.algoviz.core.exception.ApiException;
import com.algoviz.core.security.JwtService;
import com.algoviz.user.api.UserModuleService;
import com.algoviz.user.api.UserProfileDto;
import com.algoviz.user.domain.UserRole;
import java.util.UUID;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService implements AuthModuleService {

    private final UserModuleService userService;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RefreshTokenStore refreshTokenStore;
    private final AuthRateLimiter rateLimiter;

    public AuthService(
            UserModuleService userService,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            RefreshTokenStore refreshTokenStore,
            AuthRateLimiter rateLimiter) {
        this.userService = userService;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.refreshTokenStore = refreshTokenStore;
        this.rateLimiter = rateLimiter;
    }

    public UserProfileDto registerStudent(RegisterRequest request, String clientIp) {
        rateLimiter.checkLimit("register", clientIp, 10);
        String hash = passwordEncoder.encode(request.password());
        return userService.createUser(
                request.email(), request.username(), request.displayName(), hash, UserRole.STUDENT);
    }

    public AuthTokenResponse login(LoginRequest request, String clientIp) {
        rateLimiter.checkLimit("login", clientIp, 15);
        UserModuleService.AuthUserRecord user = userService
                .findAuthByIdentifier(request.identifier())
                .orElseThrow(() -> ApiException.unauthorized("INVALID_CREDENTIALS", "Invalid credentials"));
        if (!passwordEncoder.matches(request.password(), user.passwordHash())) {
            throw ApiException.unauthorized("INVALID_CREDENTIALS", "Invalid credentials");
        }
        if (!user.active()) {
            throw ApiException.forbidden("ACCOUNT_SUSPENDED", "This account has been suspended");
        }
        UserProfileDto profile = userService.getProfile(user.id());
        return issueTokenPair(profile);
    }

    public AuthTokenResponse refresh(RefreshTokenRequest request) {
        UUID userId = refreshTokenStore
                .consumeToken(request.refreshToken())
                .orElseThrow(() -> ApiException.unauthorized("INVALID_REFRESH_TOKEN", "Invalid or expired refresh token"));
        UserProfileDto profile = userService.getProfile(userId);
        if (!profile.active()) {
            refreshTokenStore.revokeAllForUser(userId);
            throw ApiException.forbidden("ACCOUNT_SUSPENDED", "This account has been suspended");
        }
        return issueTokenPair(profile);
    }

    public void logout(RefreshTokenRequest request) {
        refreshTokenStore.revokeToken(request.refreshToken());
    }

    public void changePassword(UUID userId, ChangePasswordRequest request) {
        String currentHash = userService.getPasswordHash(userId);
        if (!passwordEncoder.matches(request.currentPassword(), currentHash)) {
            throw ApiException.unauthorized("INVALID_PASSWORD", "Current password is incorrect");
        }
        userService.updatePasswordHash(userId, passwordEncoder.encode(request.newPassword()));
        refreshTokenStore.revokeAllForUser(userId);
    }

    @Override
    public UserProfileDto provisionInstructor(RegisterRequest request) {
        String hash = passwordEncoder.encode(request.password());
        return userService.createUser(
                request.email(), request.username(), request.displayName(), hash, UserRole.INSTRUCTOR);
    }

    @Override
    public void revokeAllSessionsForUser(UUID userId) {
        refreshTokenStore.revokeAllForUser(userId);
    }

    private AuthTokenResponse issueTokenPair(UserProfileDto profile) {
        String accessToken =
                jwtService.generateAccessToken(profile.id(), profile.username(), profile.role().name());
        String refreshToken = refreshTokenStore.issueToken(profile.id());
        return new AuthTokenResponse(
                accessToken, refreshToken, "Bearer", jwtService.getAccessExpirationSeconds(), profile);
    }
}
