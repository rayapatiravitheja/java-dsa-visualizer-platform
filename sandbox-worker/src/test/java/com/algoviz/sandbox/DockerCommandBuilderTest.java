package com.algoviz.sandbox;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class DockerCommandBuilderTest {

    @Test
    void buildsHardenedDockerRunCommandWithAllNfr003Controls() {
        SandboxWorkerProperties props = SandboxWorkerProperties.fromEnv(Map.of(
                "SANDBOX_SECCOMP_PROFILE", "/app/seccomp-jvm21.json",
                "SANDBOX_RUNTIME_IMAGE", "algoviz-java-runtime:21",
                "SANDBOX_MEMORY_MB", "256",
                "SANDBOX_CPUS", "0.5",
                "SANDBOX_PIDS_LIMIT", "64"));

        List<String> cmd = DockerCommandBuilder.buildRunCommand(
                props, "algoviz-sbx-test123", 256, 3000, "sh", "-c", "echo hi");

        String joined = String.join(" ", cmd);
        assertTrue(cmd.contains("--rm"));
        assertTrue(joined.contains("--user 10001:10001"));
        assertTrue(cmd.contains("--network=none"));
        assertTrue(cmd.contains("--cap-drop=ALL"));
        assertTrue(cmd.contains("--security-opt=no-new-privileges:true"));
        assertTrue(cmd.contains("--security-opt=seccomp=/app/seccomp-jvm21.json"));
        assertTrue(cmd.contains("--read-only"));
        assertTrue(joined.contains("--tmpfs /work:rw,nosuid,nodev,size=32m,uid=10001,gid=10001"));
        assertTrue(joined.contains("--tmpfs /tmp:rw,noexec,nosuid,nodev,size=16m,uid=10001,gid=10001"));
        assertTrue(cmd.contains("--memory=256m"));
        assertTrue(cmd.contains("--memory-swap=256m"));
        assertTrue(cmd.contains("--cpus=0.5"));
        assertTrue(cmd.contains("--pids-limit=64"));
        assertTrue(cmd.contains("algoviz-java-runtime:21"));
    }

    @Test
    void clampsChallengeMemoryAndTimeoutToSafeCeilings() {
        SandboxWorkerProperties props = SandboxWorkerProperties.fromEnv(Map.of());
        List<String> cmd = DockerCommandBuilder.buildRunCommand(
                props, "algoviz-sbx-clamp", 4096, 60000, "sh", "-c", "echo ok");

        assertTrue(cmd.contains("--memory=512m"));
        assertTrue(cmd.contains("--memory-swap=512m"));
        assertFalse(cmd.contains("--memory=4096m"));
    }
}
