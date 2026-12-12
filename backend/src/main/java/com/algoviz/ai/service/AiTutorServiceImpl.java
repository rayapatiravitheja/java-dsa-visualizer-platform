package com.algoviz.ai.service;

import com.algoviz.ai.api.AiModuleService;
import com.algoviz.ai.domain.AiLogStatus;
import com.algoviz.ai.domain.AiProviderUsed;
import com.algoviz.ai.domain.AiQuotaConfigEntity;
import com.algoviz.ai.domain.AiTutorMode;
import com.algoviz.ai.domain.AiUsageLogEntity;
import com.algoviz.ai.repository.AiQuotaConfigRepository;
import com.algoviz.ai.repository.AiUsageLogRepository;
import com.algoviz.core.config.AppProperties;
import com.algoviz.core.exception.ApiException;
import com.algoviz.learning.api.LearningModuleService;
import com.algoviz.practice.api.PracticeModuleService;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class AiTutorServiceImpl implements AiModuleService {

    private static final String DEFAULT_KEY = "DEFAULT";
    private static final Duration QUOTA_TTL = Duration.ofHours(25);
    private static final int MAX_CODE_CHARS = 8000;
    private static final int MAX_ERROR_CHARS = 2000;
    private static final Pattern CONTROL_CHARS = Pattern.compile("[\\x00-\\x08\\x0B\\x0C\\x0E-\\x1F\\x7F]");
    private static final Pattern INJECTION_TAGS =
            Pattern.compile("</?(?i)(untrusted_[^\\s>]*|system|assistant|developer|instruction[^\\s>]*)>");
    private static final Pattern ROLE_HIJACK_PREFIX = Pattern.compile("(?im)^[ \\t]*(system|developer|assistant)[ \\t]*:");
    private static final Pattern MULTI_BLANK_LINES = Pattern.compile("\\n{3,}");
    private static final Pattern FENCED_CODE_BLOCK = Pattern.compile("(?s)```(?:[a-zA-Z0-9_+-]*)?\\R(.*?)```");
    private static final Pattern SOLUTION_CLASS_PATTERN =
            Pattern.compile("(?s)\\b(?:public\\s+)?class\\s+Solution\\b.*?\\{[\\s\\S]*\\}");
    private static final Pattern JAVA_METHOD_IMPL =
            Pattern.compile("(?s)\\b(?:public|private|protected|static)\\s+[\\w<>\\[\\],\\s]+\\s+\\w+\\s*\\([^)]*\\)\\s*\\{");

    private final AiQuotaConfigRepository quotaConfigRepository;
    private final AiUsageLogRepository usageLogRepository;
    private final LearningModuleService learningService;
    private final PracticeModuleService practiceService;
    private final GeminiAiTutorProvider geminiProvider;
    private final FallbackAiTutorProvider fallbackProvider;
    private final StringRedisTemplate redisTemplate;
    private final AppProperties appProperties;

    public AiTutorServiceImpl(
            AiQuotaConfigRepository quotaConfigRepository,
            AiUsageLogRepository usageLogRepository,
            LearningModuleService learningService,
            PracticeModuleService practiceService,
            GeminiAiTutorProvider geminiProvider,
            FallbackAiTutorProvider fallbackProvider,
            StringRedisTemplate redisTemplate,
            AppProperties appProperties) {
        this.quotaConfigRepository = quotaConfigRepository;
        this.usageLogRepository = usageLogRepository;
        this.learningService = learningService;
        this.practiceService = practiceService;
        this.geminiProvider = geminiProvider;
        this.fallbackProvider = fallbackProvider;
        this.redisTemplate = redisTemplate;
        this.appProperties = appProperties;
    }

    @Override
    @Transactional
    public AiTutorResponse askTutor(UUID userId, AiTutorAskRequest request) {
        long startNanos = System.nanoTime();
        AiQuotaConfigDto cfg = getQuotaConfig();
        String sanitizedPrompt = sanitizePrompt(request.prompt(), cfg.maxPromptChars());

        String lessonContext = "";
        if (request.lessonId() != null) {
            lessonContext = learningService
                    .findPublishedLessonById(request.lessonId())
                    .map(l -> l.title() + " (" + l.timeComplexity() + ")")
                    .orElseThrow(() -> ApiException.notFound("LESSON_NOT_FOUND", "Referenced lesson not found"));
        }
        String challengeContext = "";
        if (request.challengeId() != null) {
            challengeContext = practiceService
                    .findPublishedChallengeContext(request.challengeId())
                    .map(c -> c.title() + ": " + c.descriptionMarkdown())
                    .orElseThrow(() -> ApiException.notFound("CHALLENGE_NOT_FOUND", "Referenced challenge not found"));
        }

        List<LearningModuleService.RagChunkDto> ragChunks = learningService.searchRagContext(
                request.lessonId(), request.algorithmSlug(), sanitizedPrompt, 3);
        List<String> ragExcerpts =
                ragChunks.stream().map(LearningModuleService.RagChunkDto::contentMarkdown).toList();
        List<String> sourceTitles = new ArrayList<>();
        ragChunks.stream()
                .map(LearningModuleService.RagChunkDto::title)
                .distinct()
                .forEach(sourceTitles::add);

        AiTutorProvider.PromptContext promptContext = new AiTutorProvider.PromptContext(
                request.mode(),
                sanitizedPrompt,
                lessonContext,
                challengeContext,
                sanitizeUntrusted(request.codeSnippet(), MAX_CODE_CHARS, false),
                sanitizeUntrusted(request.errorMessage(), MAX_ERROR_CHARS, false),
                ragExcerpts,
                sourceTitles);

        boolean cacheable = isCacheable(request);
        String cacheKey = cacheable ? buildCacheKey(request, sanitizedPrompt) : null;
        if (cacheKey != null) {
            String cachedAnswer = readCache(cacheKey);
            if (cachedAnswer != null) {
                logUsage(userId, request, AiProviderUsed.CACHE, 0, startNanos, AiLogStatus.SUCCESS);
                return new AiTutorResponse(
                        cachedAnswer, AiProviderUsed.CACHE, false, sourceTitles, getRemainingUserQuota(userId, cfg));
            }
        }

        if (!isExternalAiEnabled(cfg) || isQuotaExhausted(userId, cfg)) {
            String reason = isExternalAiEnabled(cfg)
                    ? "Daily AI quota reached"
                    : "AI Tutor currently in fallback mode";
            AiTutorProvider.ProviderResult fb = fallbackProvider.generateFallback(promptContext, reason);
            logUsage(userId, request, AiProviderUsed.FALLBACK, 0, startNanos, AiLogStatus.FALLBACK_QUOTA);
            return new AiTutorResponse(
                    fb.answerMarkdown(), AiProviderUsed.FALLBACK, true, sourceTitles, getRemainingUserQuota(userId, cfg));
        }

        try {
            AiTutorProvider.ProviderResult live = geminiProvider.generate(promptContext);
            String guardedAnswer = enforceHintNonSpoiler(request.mode(), live.answerMarkdown());
            int remaining = incrementQuotas(userId, cfg);
            if (cacheKey != null) {
                writeCache(cacheKey, guardedAnswer, cfg.cacheTtlSeconds());
            }
            logUsage(userId, request, AiProviderUsed.GEMINI, live.estimatedTokens(), startNanos, AiLogStatus.SUCCESS);
            return new AiTutorResponse(guardedAnswer, AiProviderUsed.GEMINI, false, sourceTitles, remaining);
        } catch (AiTutorProvider.ProviderUnavailableException ex) {
            AiTutorProvider.ProviderResult fb =
                    fallbackProvider.generateFallback(promptContext, "External AI temporarily unavailable");
            logUsage(userId, request, AiProviderUsed.FALLBACK, 0, startNanos, AiLogStatus.FALLBACK_ERROR);
            return new AiTutorResponse(
                    fb.answerMarkdown(), AiProviderUsed.FALLBACK, true, sourceTitles, getRemainingUserQuota(userId, cfg));
        }
    }

    @Override
    public AiQuotaStatusResponse getQuotaStatus(UUID userId) {
        AiQuotaConfigDto cfg = getQuotaConfig();
        int used = readQuotaCounter(userQuotaKey(userId));
        int remaining = Math.max(0, cfg.dailyUserLimit() - used);
        Instant resetsAt = LocalDate.now(ZoneOffset.UTC).plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant();
        return new AiQuotaStatusResponse(cfg.dailyUserLimit(), used, remaining, isExternalAiEnabled(cfg), resetsAt);
    }

    @Override
    public AiQuotaConfigDto getQuotaConfig() {
        return quotaConfigRepository
                .findByConfigKey(DEFAULT_KEY)
                .map(c -> new AiQuotaConfigDto(
                        c.getDailyUserLimit(),
                        c.getDailyGlobalLimit(),
                        c.getMaxPromptChars(),
                        c.getCacheTtlSeconds(),
                        c.isAiEnabled()))
                .orElseGet(() -> new AiQuotaConfigDto(
                        appProperties.ai() != null ? appProperties.ai().dailyUserLimit() : 25,
                        appProperties.ai() != null ? appProperties.ai().dailyGlobalLimit() : 500,
                        4000,
                        86400,
                        appProperties.ai() == null || appProperties.ai().enabled()));
    }

    @Override
    @Transactional
    public AiQuotaConfigDto updateQuotaConfig(UUID actorAdminId, UpdateAiQuotaConfigRequest request) {
        AiQuotaConfigEntity entity = quotaConfigRepository
                .findByConfigKey(DEFAULT_KEY)
                .orElseGet(AiQuotaConfigEntity::new);
        entity.setConfigKey(DEFAULT_KEY);
        entity.setDailyUserLimit(request.dailyUserLimit());
        entity.setDailyGlobalLimit(request.dailyGlobalLimit());
        entity.setMaxPromptChars(request.maxPromptChars());
        entity.setCacheTtlSeconds(request.cacheTtlSeconds());
        entity.setAiEnabled(request.aiEnabled());
        entity.setUpdatedBy(actorAdminId);
        AiQuotaConfigEntity saved = quotaConfigRepository.save(entity);
        return new AiQuotaConfigDto(
                saved.getDailyUserLimit(),
                saved.getDailyGlobalLimit(),
                saved.getMaxPromptChars(),
                saved.getCacheTtlSeconds(),
                saved.isAiEnabled());
    }

    @Override
    public AiTelemetrySnapshot getTodayTelemetry() {
        Instant startOfDay = LocalDate.now(ZoneOffset.UTC).atStartOfDay(ZoneOffset.UTC).toInstant();
        long total = usageLogRepository.countByCreatedAtAfter(startOfDay);
        long fallbacks = usageLogRepository.countByProviderUsedAndCreatedAtAfter(AiProviderUsed.FALLBACK, startOfDay);
        return new AiTelemetrySnapshot(total, fallbacks);
    }

    @Override
    public void evictResponseCache() {
        try {
            Set<String> keys = redisTemplate.keys("ai:cache:*");
            if (keys != null && !keys.isEmpty()) {
                redisTemplate.delete(keys);
            }
        } catch (RuntimeException ignored) {
            // Non-fatal cache eviction
        }
    }

    private String sanitizePrompt(String raw, int maxChars) {
        return sanitizeUntrusted(raw, maxChars, true);
    }

    private String sanitizeUntrusted(String raw, int maxChars, boolean breakBackticks) {
        if (raw == null || raw.isBlank()) {
            return "";
        }
        String normalized = raw.replace("\r\n", "\n").replace('\r', '\n');
        normalized = CONTROL_CHARS.matcher(normalized).replaceAll("");
        normalized = INJECTION_TAGS.matcher(normalized).replaceAll("[redacted-tag]");
        normalized = ROLE_HIJACK_PREFIX.matcher(normalized).replaceAll("[quoted-role]:");
        normalized = MULTI_BLANK_LINES.matcher(normalized).replaceAll("\n\n").trim();
        if (breakBackticks) {
            normalized = normalized.replace("```", "` ` `");
        }
        if (normalized.length() > maxChars) {
            normalized = normalized.substring(0, maxChars);
        }
        return normalized;
    }

    private String enforceHintNonSpoiler(AiTutorMode mode, String answerMarkdown) {
        if (mode != AiTutorMode.HINT || answerMarkdown == null || answerMarkdown.isBlank()) {
            return answerMarkdown;
        }
        Matcher fenceMatcher = FENCED_CODE_BLOCK.matcher(answerMarkdown);
        StringBuffer rewritten = new StringBuffer();
        boolean redacted = false;
        while (fenceMatcher.find()) {
            String blockBody = fenceMatcher.group(1);
            if (isSpoilerSolutionBlock(blockBody)) {
                redacted = true;
                fenceMatcher.appendReplacement(
                        rewritten,
                        Matcher.quoteReplacement(
                                "> _[Full Java implementation redacted in Socratic hint mode.]_"));
            } else {
                fenceMatcher.appendReplacement(rewritten, Matcher.quoteReplacement(fenceMatcher.group(0)));
            }
        }
        fenceMatcher.appendTail(rewritten);
        String output = rewritten.toString();
        if (SOLUTION_CLASS_PATTERN.matcher(output).find()) {
            redacted = true;
            output = SOLUTION_CLASS_PATTERN
                    .matcher(output)
                    .replaceAll("> _[Full Java implementation redacted in Socratic hint mode.]_");
        }
        if (redacted && !output.contains("Socratic hint mode")) {
            output = output
                    + "\n\n*(Complete Java implementations are withheld in Socratic hint mode so you build algorithmic reasoning step by step.)*";
        }
        return output;
    }

    private boolean isSpoilerSolutionBlock(String blockBody) {
        if (blockBody == null || blockBody.isBlank()) {
            return false;
        }
        if (blockBody.contains("class Solution")) {
            return true;
        }
        long lineCount = blockBody.lines().filter(l -> !l.isBlank()).count();
        boolean hasMethodAndReturn =
                JAVA_METHOD_IMPL.matcher(blockBody).find() && blockBody.contains("return");
        return (hasMethodAndReturn && lineCount >= 4) || lineCount >= 8;
    }

    private boolean isExternalAiEnabled(AiQuotaConfigDto cfg) {
        return cfg.aiEnabled() && (appProperties.ai() == null || appProperties.ai().enabled());
    }

    private boolean isCacheable(AiTutorAskRequest request) {
        return (request.mode() == AiTutorMode.EXPLAIN_ALGORITHM || request.mode() == AiTutorMode.EXPLAIN_CODE)
                && (request.errorMessage() == null || request.errorMessage().isBlank());
    }

    private String buildCacheKey(AiTutorAskRequest request, String sanitizedPrompt) {
        try {
            String normalizedPrompt = normalizeWhitespace(sanitizedPrompt).toLowerCase(Locale.ROOT);
            String normalizedCode = normalizeWhitespace(sanitizeUntrusted(request.codeSnippet(), MAX_CODE_CHARS, false));
            String raw = request.mode()
                    + "|"
                    + Objects.toString(request.lessonId(), "")
                    + "|"
                    + Objects.toString(request.challengeId(), "")
                    + "|"
                    + Objects.toString(request.algorithmSlug(), "")
                    + "|"
                    + normalizedCode
                    + "|"
                    + normalizedPrompt;
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(raw.getBytes(StandardCharsets.UTF_8));
            return "ai:cache:" + HexFormat.of().formatHex(digest);
        } catch (Exception ex) {
            return null;
        }
    }

    private String normalizeWhitespace(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }
        return value.trim().replaceAll("\\s+", " ");
    }

    private String readCache(String key) {
        try {
            return redisTemplate.opsForValue().get(key);
        } catch (Exception ignored) {
            return null;
        }
    }

    private void writeCache(String key, String value, int ttlSeconds) {
        try {
            redisTemplate.opsForValue().set(key, value, Duration.ofSeconds(ttlSeconds));
        } catch (Exception ignored) {
            // Non-fatal
        }
    }

    private boolean isQuotaExhausted(UUID userId, AiQuotaConfigDto cfg) {
        int userUsed = readQuotaCounter(userQuotaKey(userId));
        int globalUsed = readQuotaCounter(globalQuotaKey());
        return userUsed >= cfg.dailyUserLimit() || globalUsed >= cfg.dailyGlobalLimit();
    }

    private int incrementQuotas(UUID userId, AiQuotaConfigDto cfg) {
        try {
            Long userCount = redisTemplate.opsForValue().increment(userQuotaKey(userId));
            if (userCount != null && userCount == 1L) {
                redisTemplate.expire(userQuotaKey(userId), QUOTA_TTL);
            }
            Long globalCount = redisTemplate.opsForValue().increment(globalQuotaKey());
            if (globalCount != null && globalCount == 1L) {
                redisTemplate.expire(globalQuotaKey(), QUOTA_TTL);
            }
            int used = userCount != null ? userCount.intValue() : 0;
            return Math.max(0, cfg.dailyUserLimit() - used);
        } catch (Exception ignored) {
            return 0;
        }
    }

    private int getRemainingUserQuota(UUID userId, AiQuotaConfigDto cfg) {
        return Math.max(0, cfg.dailyUserLimit() - readQuotaCounter(userQuotaKey(userId)));
    }

    private int readQuotaCounter(String key) {
        try {
            String val = redisTemplate.opsForValue().get(key);
            return val == null ? 0 : Integer.parseInt(val);
        } catch (Exception ignored) {
            return 0;
        }
    }

    private String userQuotaKey(UUID userId) {
        return "ai:quota:user:" + userId + ":" + LocalDate.now(ZoneOffset.UTC);
    }

    private String globalQuotaKey() {
        return "ai:quota:global:" + LocalDate.now(ZoneOffset.UTC);
    }

    private void logUsage(
            UUID userId,
            AiTutorAskRequest request,
            AiProviderUsed provider,
            int tokens,
            long startNanos,
            AiLogStatus status) {
        AiUsageLogEntity log = new AiUsageLogEntity();
        log.setUserId(userId);
        log.setMode(request.mode());
        log.setLessonId(request.lessonId());
        log.setChallengeId(request.challengeId());
        log.setProviderUsed(provider);
        log.setTokensEstimated(tokens);
        log.setLatencyMs((int) Math.max(1L, (System.nanoTime() - startNanos) / 1_000_000L));
        log.setStatus(status);
        usageLogRepository.save(log);
    }
}
