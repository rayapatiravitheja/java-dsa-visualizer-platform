package com.algoviz.user.api;

import com.algoviz.user.domain.ThemePreference;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

public record UpdateProfileRequest(
        @Size(min = 2, max = 100) String displayName,
        @Size(max = 1000) String bio,
        ThemePreference themePreference,
        @Min(5) @Max(480) Integer dailyGoalMinutes,
        Boolean leaderboardOptIn) {}
