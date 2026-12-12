package com.algoviz.sandbox;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class SandboxModels {

    private SandboxModels() {}

    public enum ExecutionJobType {
        FREEFORM,
        CHALLENGE
    }

    public enum ExecutionStatus {
        QUEUED,
        COMPILING,
        RUNNING,
        COMPLETED,
        COMPILE_ERROR,
        WRONG_ANSWER,
        RUNTIME_ERROR,
        TIMEOUT,
        SECURITY_VIOLATION
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record SandboxTestSpec(int ordinal, String inputPayload, String expectedOutput, boolean hidden) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record SandboxJobPayload(
            UUID jobId,
            ExecutionJobType jobType,
            UUID challengeId,
            String methodSignature,
            Integer timeLimitMs,
            Integer memoryLimitMb,
            String sourceCode,
            String stdinPayload,
            List<SandboxTestSpec> testCases) {}

    public record SandboxResultMessage(
            UUID jobId,
            ExecutionStatus status,
            String stdout,
            String stderr,
            String compileError,
            Integer exitCode,
            Integer executionTimeMs,
            Integer memoryUsedKb,
            Map<String, Object> verdictSummary) {}
}
