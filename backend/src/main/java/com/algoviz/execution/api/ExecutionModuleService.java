package com.algoviz.execution.api;

import com.algoviz.execution.domain.DraftContextType;
import com.algoviz.execution.domain.ExecutionJobType;
import com.algoviz.execution.domain.ExecutionStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface ExecutionModuleService {

    record FreeformExecutionRequest(
            @NotBlank @Size(min = 1, max = 65536) String sourceCode,
            @Size(max = 32768) String stdinPayload) {}

    record ExecutionAcceptedResponse(
            UUID jobId, ExecutionStatus status, String sseUrl, String pollUrl) {}

    record ExecutionJobResponse(
            UUID jobId,
            ExecutionJobType jobType,
            ExecutionStatus status,
            String stdout,
            String stderr,
            String compileError,
            Integer exitCode,
            Integer executionTimeMs,
            Map<String, Object> verdictSummary,
            Instant createdAt,
            Instant completedAt) {}

    record CodeDraftResponse(
            DraftContextType contextType,
            UUID challengeId,
            String sourceCode,
            String stdinPayload,
            Instant updatedAt) {}

    record UpsertCodeDraftRequest(
            @NotNull DraftContextType contextType,
            UUID challengeId,
            @NotNull @Size(max = 65536) String sourceCode,
            @Size(max = 32768) String stdinPayload) {}

    record SandboxTestSpec(int ordinal, String inputPayload, String expectedOutput, boolean hidden) {}

    record ChallengeJobPayload(
            UUID challengeId,
            String methodSignature,
            int timeLimitMs,
            int memoryLimitMb,
            List<SandboxTestSpec> testCases) {}

    record SandboxResultMessage(
            UUID jobId,
            ExecutionStatus status,
            String stdout,
            String stderr,
            String compileError,
            Integer exitCode,
            Integer executionTimeMs,
            Integer memoryUsedKb,
            Map<String, Object> verdictSummary) {}

    record ExecutionCompletedEvent(
            UUID jobId,
            ExecutionJobType jobType,
            UUID userId,
            UUID challengeId,
            ExecutionStatus status,
            Integer executionTimeMs,
            Map<String, Object> verdictSummary) {}

    ExecutionAcceptedResponse enqueueFreeform(UUID userId, FreeformExecutionRequest request);

    ExecutionAcceptedResponse enqueueChallenge(UUID userId, String sourceCode, ChallengeJobPayload challengePayload);

    ExecutionJobResponse getJob(UUID actorUserId, String actorRole, UUID jobId);

    boolean applySandboxResult(SandboxResultMessage result);

    CodeDraftResponse getDraft(UUID userId, DraftContextType contextType, UUID challengeId);

    CodeDraftResponse upsertDraft(UUID userId, UpsertCodeDraftRequest request);

    long countQueuedJobs();
}
