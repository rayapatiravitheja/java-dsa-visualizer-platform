package com.algoviz.sandbox;

import java.util.List;

public interface ContainerRunner {

    record ExecutionOutcome(int exitCode, String stdout, String stderr, boolean timedOut, long elapsedMs) {}

    ExecutionOutcome execute(
            List<String> command, String containerName, String stdinData, long timeoutMs, int maxOutputBytes);

    void forceRemoveContainer(String containerName);

    int sweepOrphanContainers();
}
