package com.algoviz.auth.api;

import com.algoviz.user.api.UserProfileDto;

public record AuthTokenResponse(
        String accessToken,
        String refreshToken,
        String tokenType,
        long expiresInSeconds,
        UserProfileDto user) {}
