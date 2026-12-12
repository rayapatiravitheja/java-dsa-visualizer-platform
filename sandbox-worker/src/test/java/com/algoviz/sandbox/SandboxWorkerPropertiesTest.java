package com.algoviz.sandbox;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import org.junit.jupiter.api.Test;

class SandboxWorkerPropertiesTest {

    @Test
    void loadsSecureDefaultsWhenEnvMissing() {
        SandboxWorkerProperties props = SandboxWorkerProperties.fromEnv(Map.of());
        assertEquals("algoviz-java-runtime:21", props.runtimeImage());
        assertEquals(10000, props.compileTimeoutMs());
        assertEquals(256, props.memoryMb());
        assertEquals(64, props.pidsLimit());
        assertEquals("10001:10001", props.nonRootUser());
        assertEquals("queue:sandbox:jobs", props.queueKey());
        assertEquals("queue:sandbox:results", props.resultQueueKey());
        assertEquals(65536, props.maxOutputBytes());
        assertEquals("", props.redisPassword());
    }

    @Test
    void buildsAuthenticatedRedisUriWhenPasswordProvided() {
        SandboxWorkerProperties props = SandboxWorkerProperties.fromEnv(Map.of(
                "REDIS_HOST", "redis",
                "REDIS_PORT", "6380",
                "REDIS_PASSWORD", "prod-secret"));
        var uri = RedisSandboxWorkerLoop.buildRedisUri(props);
        assertEquals("redis", uri.getHost());
        assertEquals(6380, uri.getPort());
        assertEquals("prod-secret", new String(uri.getPassword()));
    }
}
