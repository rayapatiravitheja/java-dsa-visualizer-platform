package com.algoviz.user.api;

import com.algoviz.user.domain.ThemePreference;
import com.algoviz.user.domain.UserEntity;
import com.algoviz.user.domain.UserRole;
import java.time.Instant;
import java.util.UUID;

public record UserProfileDto(
        UUID id,
        String email,
        String username,
        String displayName,
        String bio,
        UserRole role,
        boolean active,
        ThemePreference themePreference,
        int dailyGoalMinutes,
        boolean leaderboardOptIn,
        Instant createdAt) {

    public static UserProfileDto from(UserEntity entity) {
        return new UserProfileDto(
                entity.getId(),
                entity.getEmail(),
                entity.getUsername(),
                entity.getDisplayName(),
                entity.getBio(),
                entity.getRole(),
                entity.isActive(),
                entity.getThemePreference(),
                entity.getDailyGoalMinutes(),
                entity.isLeaderboardOptIn(),
                entity.getCreatedAt());
    }
}
