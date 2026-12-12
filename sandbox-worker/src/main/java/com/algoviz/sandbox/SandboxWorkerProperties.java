package com.algoviz.sandbox;

import java.util.Map;

public record SandboxWorkerProperties(
        String redisHost,
        int redisPort,
        String redisPassword,
        String runtimeImage,
        int maxConcurrent,
        int compileTimeoutMs,
        int runTimeoutMs,
        int memoryMb,
        String cpus,
        int pidsLimit,
        String nonRootUser,
        String seccompProfilePath,
        String queueKey,
        String resultQueueKey,
        int maxOutputBytes) {

    public SandboxWorkerProperties(
            String redisHost,
            int redisPort,
            String runtimeImage,
            int maxConcurrent,
            int compileTimeoutMs,
            int runTimeoutMs,
            int memoryMb,
            String cpus,
            int pidsLimit,
            String nonRootUser,
            String seccompProfilePath,
            String queueKey,
            String resultQueueKey,
            int maxOutputBytes) {
        this(
                redisHost,
                redisPort,
                "",
                runtimeImage,
                maxConcurrent,
                compileTimeoutMs,
                runTimeoutMs,
                memoryMb,
                cpus,
                pidsLimit,
                nonRootUser,
                seccompProfilePath,
                queueKey,
                resultQueueKey,
                maxOutputBytes);
    }

    public static SandboxWorkerProperties fromEnv(Map<String, String> env) {
        return new SandboxWorkerProperties(
                env.getOrDefault("REDIS_HOST", "localhost"),
                Integer.parseInt(env.getOrDefault("REDIS_PORT", "6379")),
                env.getOrDefault("REDIS_PASSWORD", ""),
                env.getOrDefault("SANDBOX_RUNTIME_IMAGE", "algoviz-java-runtime:21"),
                Integer.parseInt(env.getOrDefault("SANDBOX_MAX_CONCURRENT", "2")),
                Integer.parseInt(env.getOrDefault("SANDBOX_COMPILE_TIMEOUT_MS", "10000")),
                Integer.parseInt(env.getOrDefault("SANDBOX_RUN_TIMEOUT_MS", "3000")),
                Integer.parseInt(env.getOrDefault("SANDBOX_MEMORY_MB", "256")),
                env.getOrDefault("SANDBOX_CPUS", "0.5"),
                Integer.parseInt(env.getOrDefault("SANDBOX_PIDS_LIMIT", "64")),
                "10001:10001",
                env.getOrDefault("SANDBOX_SECCOMP_PROFILE", ""),
                env.getOrDefault("SANDBOX_QUEUE_KEY", "queue:sandbox:jobs"),
                env.getOrDefault("SANDBOX_RESULT_QUEUE_KEY", "queue:sandbox:results"),
                Integer.parseInt(env.getOrDefault("SANDBOX_MAX_OUTPUT_BYTES", "65536")));
    }
}
