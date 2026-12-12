package com.algoviz.ai.api;

import com.algoviz.ai.domain.AiProviderUsed;
import com.algoviz.ai.domain.AiTutorMode;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface AiModuleService {

    record AiTutorAskRequest(
            @NotNull AiTutorMode mode,
            @NotBlank @Size(min = 3, max = 4000) String prompt,
            UUID lessonId,
            UUID challengeId,
            String algorithmSlug,
            @Size(max = 16384) String codeSnippet,
            @Size(max = 4096) String errorMessage) {}

    record AiTutorResponse(
            String answerMarkdown,
            AiProviderUsed providerUsed,
            boolean fallbackUsed,
            List<String> referencedSources,
            int remainingUserDailyQuota) {}

    record AiQuotaStatusResponse(
            int dailyLimit, int usedToday, int remainingToday, boolean aiEnabled, Instant resetsAt) {}

    record AiQuotaConfigDto(
            int dailyUserLimit,
            int dailyGlobalLimit,
            int maxPromptChars,
            int cacheTtlSeconds,
            boolean aiEnabled) {}

    record UpdateAiQuotaConfigRequest(
            @NotNull @Min(0) Integer dailyUserLimit,
            @NotNull @Min(0) Integer dailyGlobalLimit,
            @NotNull @Min(200) @Max(16000) Integer maxPromptChars,
            @NotNull @Min(60) Integer cacheTtlSeconds,
            @NotNull Boolean aiEnabled) {}

    record AiTelemetrySnapshot(long callsToday, long fallbackCountToday) {}

    AiTutorResponse askTutor(UUID userId, AiTutorAskRequest request);

    AiQuotaStatusResponse getQuotaStatus(UUID userId);

    AiQuotaConfigDto getQuotaConfig();

    AiQuotaConfigDto updateQuotaConfig(UUID actorAdminId, UpdateAiQuotaConfigRequest request);

    AiTelemetrySnapshot getTodayTelemetry();

    void evictResponseCache();
}
