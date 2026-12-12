package com.algoviz.sandbox;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class DockerCommandBuilder {

    public static final String CONTAINER_PREFIX = "algoviz-sbx-";
    private static final int MIN_MEMORY_MB = 64;
    private static final int MAX_MEMORY_MB = 512;
    private static final int MIN_TIMEOUT_MS = 500;
    private static final int MAX_TIMEOUT_MS = 10000;

    private DockerCommandBuilder() {}

    public static int clampMemoryMb(Integer requestedMb, int fallbackMb) {
        int val = requestedMb != null ? requestedMb : fallbackMb;
        return Math.max(MIN_MEMORY_MB, Math.min(MAX_MEMORY_MB, val));
    }

    public static int clampTimeoutMs(Integer requestedMs, int fallbackMs) {
        int val = requestedMs != null ? requestedMs : fallbackMs;
        return Math.max(MIN_TIMEOUT_MS, Math.min(MAX_TIMEOUT_MS, val));
    }

    public static List<String> buildRunCommand(
            SandboxWorkerProperties props,
            String containerName,
            Integer requestedMemoryMb,
            Integer requestedTimeoutMs,
            String... containerArgs) {
        int memoryMb = clampMemoryMb(requestedMemoryMb, props.memoryMb());
        // Clamp requested timeout cleanly even when command wraps execution timing internally
        clampTimeoutMs(requestedTimeoutMs, props.runTimeoutMs());

        List<String> cmd = new ArrayList<>();
        cmd.add("docker");
        cmd.add("run");
        cmd.add("-i");
        cmd.add("--rm");
        cmd.add("--name");
        cmd.add(containerName);
        cmd.add("--user");
        cmd.add(props.nonRootUser());
        cmd.add("--network=none");
        cmd.add("--cap-drop=ALL");
        cmd.add("--security-opt=no-new-privileges:true");
        if (props.seccompProfilePath() != null && !props.seccompProfilePath().isBlank()) {
            cmd.add("--security-opt=seccomp=" + props.seccompProfilePath());
        }
        cmd.add("--read-only");
        cmd.add("--tmpfs");
        cmd.add("/work:rw,nosuid,nodev,size=32m,uid=10001,gid=10001");
        cmd.add("--tmpfs");
        cmd.add("/tmp:rw,noexec,nosuid,nodev,size=16m,uid=10001,gid=10001");
        cmd.add("--memory=" + memoryMb + "m");
        cmd.add("--memory-swap=" + memoryMb + "m");
        cmd.add("--cpus=" + props.cpus());
        cmd.add("--pids-limit=" + props.pidsLimit());
        cmd.add("-w");
        cmd.add("/work");
        cmd.add(props.runtimeImage());
        Collections.addAll(cmd, containerArgs);
        return List.copyOf(cmd);
    }

    public static List<String> buildForceRemoveCommand(String containerName) {
        return List.of("docker", "rm", "-f", containerName);
    }

    public static List<String> buildListOrphansCommand() {
        return List.of("docker", "ps", "-a", "--filter", "name=" + CONTAINER_PREFIX, "--format", "{{.ID}}");
    }
}
