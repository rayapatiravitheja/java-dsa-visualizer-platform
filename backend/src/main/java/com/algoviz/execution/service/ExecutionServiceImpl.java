package com.algoviz.execution.service;

import com.algoviz.core.exception.ApiException;
import com.algoviz.execution.api.ExecutionModuleService;
import com.algoviz.execution.domain.CodeDraftEntity;
import com.algoviz.execution.domain.DraftContextType;
import com.algoviz.execution.domain.ExecutionJobEntity;
import com.algoviz.execution.domain.ExecutionJobType;
import com.algoviz.execution.domain.ExecutionStatus;
import com.algoviz.execution.repository.CodeDraftRepository;
import com.algoviz.execution.repository.ExecutionJobRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ExecutionServiceImpl implements ExecutionModuleService {

    public static final String SANDBOX_QUEUE_KEY = "queue:sandbox:jobs";
    public static final String SANDBOX_RESULTS_KEY = "queue:sandbox:results";
    private static final int MAX_PER_MINUTE = 10;
    private static final Duration MINUTE_WINDOW = Duration.ofMinutes(1);
    private static final Duration STATUS_HASH_TTL = Duration.ofMinutes(30);

    private final ExecutionJobRepository jobRepository;
    private final CodeDraftRepository draftRepository;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final ApplicationEventPublisher eventPublisher;

    public ExecutionServiceImpl(
            ExecutionJobRepository jobRepository,
            CodeDraftRepository draftRepository,
            StringRedisTemplate redisTemplate,
            ObjectMapper objectMapper) {
        this(jobRepository, draftRepository, redisTemplate, objectMapper, ignored -> {});
    }

    @Autowired
    public ExecutionServiceImpl(
            ExecutionJobRepository jobRepository,
            CodeDraftRepository draftRepository,
            StringRedisTemplate redisTemplate,
            ObjectMapper objectMapper,
            ApplicationEventPublisher eventPublisher) {
        this.jobRepository = jobRepository;
        this.draftRepository = draftRepository;
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
        this.eventPublisher = eventPublisher;
    }

    @Override
    @Transactional
    public ExecutionAcceptedResponse enqueueFreeform(UUID userId, FreeformExecutionRequest request) {
        enforceExecutionRateLimit(userId);

        ExecutionJobEntity job = new ExecutionJobEntity();
        job.setUserId(userId);
        job.setJobType(ExecutionJobType.FREEFORM);
        job.setSourceCode(request.sourceCode());
        job.setStdinPayload(request.stdinPayload());
        job.setStatus(ExecutionStatus.QUEUED);
        ExecutionJobEntity saved = jobRepository.save(job);

        Map<String, Object> queuePayload = new LinkedHashMap<>();
        queuePayload.put("jobId", saved.getId().toString());
        queuePayload.put("jobType", ExecutionJobType.FREEFORM.name());
        queuePayload.put("sourceCode", saved.getSourceCode());
        queuePayload.put("stdinPayload", saved.getStdinPayload() != null ? saved.getStdinPayload() : "");
        pushJobToRedis(saved.getId(), queuePayload);

        return new ExecutionAcceptedResponse(
                saved.getId(),
                saved.getStatus(),
                "/api/v1/executions/" + saved.getId() + "/events",
                "/api/v1/executions/" + saved.getId());
    }

    @Override
    @Transactional
    public ExecutionAcceptedResponse enqueueChallenge(
            UUID userId, String sourceCode, ChallengeJobPayload challengePayload) {
        enforceExecutionRateLimit(userId);

        ExecutionJobEntity job = new ExecutionJobEntity();
        job.setUserId(userId);
        job.setJobType(ExecutionJobType.CHALLENGE);
        job.setChallengeId(challengePayload.challengeId());
        job.setSourceCode(sourceCode);
        job.setStatus(ExecutionStatus.QUEUED);
        ExecutionJobEntity saved = jobRepository.save(job);

        Map<String, Object> queuePayload = new LinkedHashMap<>();
        queuePayload.put("jobId", saved.getId().toString());
        queuePayload.put("jobType", ExecutionJobType.CHALLENGE.name());
        queuePayload.put("challengeId", challengePayload.challengeId().toString());
        queuePayload.put("methodSignature", challengePayload.methodSignature());
        queuePayload.put("timeLimitMs", challengePayload.timeLimitMs());
        queuePayload.put("memoryLimitMb", challengePayload.memoryLimitMb());
        queuePayload.put("sourceCode", saved.getSourceCode());
        queuePayload.put("testCases", challengePayload.testCases());
        pushJobToRedis(saved.getId(), queuePayload);

        return new ExecutionAcceptedResponse(
                saved.getId(),
                saved.getStatus(),
                "/api/v1/executions/" + saved.getId() + "/events",
                "/api/v1/executions/" + saved.getId());
    }

    @Override
    public ExecutionJobResponse getJob(UUID actorUserId, String actorRole, UUID jobId) {
        ExecutionJobEntity job = jobRepository
                .findById(jobId)
                .orElseThrow(() -> ApiException.notFound("EXECUTION_JOB_NOT_FOUND", "Execution job not found"));
        if (!job.getUserId().equals(actorUserId) && !"ADMIN".equals(actorRole)) {
            throw ApiException.forbidden("FORBIDDEN", "You do not have permission to view this execution job");
        }
        Map<String, Object> summary = parseSummary(job.getVerdictSummaryJson());
        return new ExecutionJobResponse(
                job.getId(),
                job.getJobType(),
                job.getStatus(),
                job.getStdoutText(),
                job.getStderrText(),
                job.getCompileErrorText(),
                job.getExitCode(),
                job.getExecutionTimeMs(),
                summary,
                job.getCreatedAt(),
                job.getCompletedAt());
    }

    @Override
    @Transactional
    public boolean applySandboxResult(SandboxResultMessage result) {
        if (result == null || result.jobId() == null) {
            return false;
        }
        ExecutionJobEntity job = jobRepository.findById(result.jobId()).orElse(null);
        if (job == null || job.getStatus().isTerminal()) {
            return false;
        }
        if (result.status() != null) {
            job.setStatus(result.status());
        }
        if (result.stdout() != null) {
            job.setStdoutText(result.stdout());
        }
        if (result.stderr() != null) {
            job.setStderrText(result.stderr());
        }
        if (result.compileError() != null) {
            job.setCompileErrorText(result.compileError());
        }
        if (result.exitCode() != null) {
            job.setExitCode(result.exitCode());
        }
        if (result.executionTimeMs() != null) {
            job.setExecutionTimeMs(result.executionTimeMs());
        }
        if (result.memoryUsedKb() != null) {
            job.setMemoryUsedKb(result.memoryUsedKb());
        }
        if (result.verdictSummary() != null) {
            try {
                job.setVerdictSummaryJson(objectMapper.writeValueAsString(result.verdictSummary()));
            } catch (Exception ignored) {
                job.setVerdictSummaryJson("{}");
            }
        }
        if (job.getStatus().isTerminal()) {
            job.setCompletedAt(Instant.now());
        }
        ExecutionJobEntity saved = jobRepository.save(job);
        try {
            redisTemplate.opsForHash().put("exec:job:" + saved.getId(), "status", saved.getStatus().name());
            redisTemplate.expire("exec:job:" + saved.getId(), STATUS_HASH_TTL);
        } catch (Exception ignored) {
            // Non-fatal Redis cache sync
        }
        if (saved.getStatus().isTerminal()) {
            eventPublisher.publishEvent(new ExecutionCompletedEvent(
                    saved.getId(),
                    saved.getJobType(),
                    saved.getUserId(),
                    saved.getChallengeId(),
                    saved.getStatus(),
                    saved.getExecutionTimeMs(),
                    result.verdictSummary()));
        }
        return true;
    }

    @Override
    public CodeDraftResponse getDraft(UUID userId, DraftContextType contextType, UUID challengeId) {
        if (contextType == DraftContextType.CHALLENGE && challengeId == null) {
            throw ApiException.badRequest("MISSING_CHALLENGE_ID", "challengeId is required for CHALLENGE drafts");
        }
        var existing = contextType == DraftContextType.SANDBOX
                ? draftRepository.findByUserIdAndContextTypeAndChallengeIdIsNull(userId, DraftContextType.SANDBOX)
                : draftRepository.findByUserIdAndContextTypeAndChallengeId(
                        userId, DraftContextType.CHALLENGE, challengeId);
        return existing.map(d -> new CodeDraftResponse(
                        d.getContextType(), d.getChallengeId(), d.getSourceCode(), d.getStdinPayload(), d.getUpdatedAt()))
                .orElseGet(() -> new CodeDraftResponse(contextType, challengeId, "", "", null));
    }

    @Override
    @Transactional
    public CodeDraftResponse upsertDraft(UUID userId, UpsertCodeDraftRequest request) {
        if (request.contextType() == DraftContextType.CHALLENGE && request.challengeId() == null) {
            throw ApiException.badRequest("MISSING_CHALLENGE_ID", "challengeId is required for CHALLENGE drafts");
        }
        CodeDraftEntity draft = (request.contextType() == DraftContextType.SANDBOX
                        ? draftRepository.findByUserIdAndContextTypeAndChallengeIdIsNull(
                                userId, DraftContextType.SANDBOX)
                        : draftRepository.findByUserIdAndContextTypeAndChallengeId(
                                userId, DraftContextType.CHALLENGE, request.challengeId()))
                .orElseGet(CodeDraftEntity::new);
        draft.setUserId(userId);
        draft.setContextType(request.contextType());
        draft.setChallengeId(request.contextType() == DraftContextType.CHALLENGE ? request.challengeId() : null);
        draft.setSourceCode(request.sourceCode());
        draft.setStdinPayload(request.stdinPayload());
        CodeDraftEntity saved = draftRepository.save(draft);
        return new CodeDraftResponse(
                saved.getContextType(),
                saved.getChallengeId(),
                saved.getSourceCode(),
                saved.getStdinPayload(),
                saved.getUpdatedAt());
    }

    @Override
    public long countQueuedJobs() {
        return jobRepository.countByStatus(ExecutionStatus.QUEUED);
    }

    private void enforceExecutionRateLimit(UUID userId) {
        String key = "rl:exec:" + userId;
        Long count = redisTemplate.opsForValue().increment(key);
        if (count != null && count == 1L) {
            redisTemplate.expire(key, MINUTE_WINDOW);
        }
        if (count != null && count > MAX_PER_MINUTE) {
            throw ApiException.rateLimited(
                    "EXECUTION_RATE_LIMITED", "Too many code executions submitted. Please wait a moment.");
        }
    }

    private void pushJobToRedis(UUID jobId, Map<String, Object> queuePayload) {
        try {
            String json = objectMapper.writeValueAsString(queuePayload);
            redisTemplate.opsForHash().put("exec:job:" + jobId, "status", ExecutionStatus.QUEUED.name());
            redisTemplate.expire("exec:job:" + jobId, STATUS_HASH_TTL);
            redisTemplate.opsForList().leftPush(SANDBOX_QUEUE_KEY, json);
        } catch (Exception ex) {
            throw ApiException.serviceUnavailable(
                    "SANDBOX_QUEUE_UNAVAILABLE", "Unable to enqueue sandbox execution job");
        }
    }

    private Map<String, Object> parseSummary(String json) {
        if (json == null || json.isBlank()) {
            return null;
        }
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception ex) {
            return null;
        }
    }
}
