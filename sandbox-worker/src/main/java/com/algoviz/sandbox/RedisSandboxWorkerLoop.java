package com.algoviz.sandbox;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.lettuce.core.KeyValue;
import io.lettuce.core.RedisClient;
import io.lettuce.core.RedisURI;
import io.lettuce.core.api.StatefulRedisConnection;
import io.lettuce.core.api.sync.RedisCommands;
import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class RedisSandboxWorkerLoop implements AutoCloseable {

    private static final Logger log = LoggerFactory.getLogger(RedisSandboxWorkerLoop.class);
    private static final long JOB_HASH_TTL_SECONDS = 1800L;

    private final SandboxWorkerProperties props;
    private final SandboxJobProcessor processor;
    private final ContainerRunner containerRunner;
    private final ObjectMapper objectMapper;
    private final AtomicBoolean running = new AtomicBoolean(true);

    public RedisSandboxWorkerLoop(
            SandboxWorkerProperties props, ContainerRunner containerRunner, ObjectMapper objectMapper) {
        this.props = props;
        this.containerRunner = containerRunner;
        this.processor = new SandboxJobProcessor(props, containerRunner);
        this.objectMapper = objectMapper;
    }

    public void run() {
        int swept = containerRunner.sweepOrphanContainers();
        if (swept > 0) {
            log.info("Swept {} leftover sandbox containers on startup", swept);
        }

        RedisURI uri = buildRedisUri(props);

        try (RedisClient client = RedisClient.create(uri);
                StatefulRedisConnection<String, String> consumerConn = client.connect();
                StatefulRedisConnection<String, String> publisherConn = client.connect()) {
            RedisCommands<String, String> consumerCmds = consumerConn.sync();
            RedisCommands<String, String> pubCmds = publisherConn.sync();
            Semaphore slots = new Semaphore(Math.max(1, props.maxConcurrent()));
            try (ExecutorService pool = Executors.newFixedThreadPool(Math.max(1, props.maxConcurrent()))) {
                while (running.get() && !Thread.currentThread().isInterrupted()) {
                    try {
                        slots.acquire();
                    } catch (InterruptedException ex) {
                        Thread.currentThread().interrupt();
                        break;
                    }

                    KeyValue<String, String> popped = null;
                    try {
                        popped = consumerCmds.brpop(1, props.queueKey());
                    } catch (Exception ex) {
                        log.warn("Redis queue poll failed: {}", ex.getMessage());
                        sleepQuietly(1000);
                    }

                    if (popped == null || popped.isEmpty() || popped.getValue() == null) {
                        slots.release();
                        continue;
                    }

                    final String json = popped.getValue();
                    pool.submit(() -> {
                        try {
                            handleJob(json, pubCmds);
                        } finally {
                            slots.release();
                        }
                    });
                }
            }
        }
    }

    private void handleJob(String payloadJson, RedisCommands<String, String> pubCmds) {
        SandboxModels.SandboxJobPayload job;
        try {
            job = objectMapper.readValue(payloadJson, SandboxModels.SandboxJobPayload.class);
        } catch (Exception ex) {
            log.error("Failed to deserialize sandbox job payload: {}", ex.getMessage());
            return;
        }

        UUID jobId = job.jobId();
        SandboxModels.SandboxResultMessage result = processor.process(
                job, status -> updateRedisStatus(pubCmds, jobId, status));
        try {
            String resultJson = objectMapper.writeValueAsString(result);
            synchronized (pubCmds) {
                updateRedisStatus(pubCmds, jobId, result.status());
                pubCmds.lpush(props.resultQueueKey(), resultJson);
            }
        } catch (Exception ex) {
            log.error("Failed to publish sandbox result for job {}: {}", jobId, ex.getMessage());
        }
    }

    private void updateRedisStatus(
            RedisCommands<String, String> pubCmds, UUID jobId, SandboxModels.ExecutionStatus status) {
        if (jobId == null || status == null) {
            return;
        }
        String key = "exec:job:" + jobId;
        synchronized (pubCmds) {
            pubCmds.hset(key, "status", status.name());
            pubCmds.expire(key, JOB_HASH_TTL_SECONDS);
        }
    }

    static RedisURI buildRedisUri(SandboxWorkerProperties props) {
        RedisURI.Builder builder = RedisURI.builder()
                .withHost(props.redisHost())
                .withPort(props.redisPort())
                .withTimeout(Duration.ofSeconds(5));
        if (props.redisPassword() != null && !props.redisPassword().isBlank()) {
            builder.withPassword(props.redisPassword().toCharArray());
        }
        return builder.build();
    }

    private void sleepQuietly(long millis) {
        try {
            TimeUnit.MILLISECONDS.sleep(millis);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
    }

    @Override
    public void close() {
        running.set(false);
    }
}
