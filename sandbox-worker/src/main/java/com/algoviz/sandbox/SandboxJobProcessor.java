package com.algoviz.sandbox;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

public class SandboxJobProcessor {

    private static final String COMPILE_ERR_MARKER = "__AV_COMPILE_ERR__";
    private static final int COMPILE_ERROR_EXIT_CODE = 65;
    private static final int TIMEOUT_EXIT_124 = 124;
    private static final int SIGTERM_EXIT_143 = 143;
    private static final int SIGKILL_OOM_EXIT_137 = 137;
    private static final int SIGSYS_SECCOMP_EXIT_159 = 159;

    private final SandboxWorkerProperties props;
    private final ContainerRunner containerRunner;

    public SandboxJobProcessor(SandboxWorkerProperties props, ContainerRunner containerRunner) {
        this.props = props;
        this.containerRunner = containerRunner;
    }

    public SandboxModels.SandboxResultMessage process(SandboxModels.SandboxJobPayload job) {
        return process(job, ignored -> {});
    }

    public SandboxModels.SandboxResultMessage process(
            SandboxModels.SandboxJobPayload job, Consumer<SandboxModels.ExecutionStatus> statusListener) {
        if (job == null || job.jobId() == null || job.sourceCode() == null) {
            return new SandboxModels.SandboxResultMessage(
                    job != null ? job.jobId() : null,
                    SandboxModels.ExecutionStatus.RUNTIME_ERROR,
                    "",
                    "Invalid execution job payload.",
                    null,
                    -1,
                    0,
                    null,
                    null);
        }

        statusListener.accept(SandboxModels.ExecutionStatus.COMPILING);
        if (job.jobType() == SandboxModels.ExecutionJobType.CHALLENGE) {
            return processChallenge(job, statusListener);
        }
        return processFreeform(job, statusListener);
    }

    private SandboxModels.SandboxResultMessage processFreeform(
            SandboxModels.SandboxJobPayload job, Consumer<SandboxModels.ExecutionStatus> statusListener) {
        int runTimeoutMs = DockerCommandBuilder.clampTimeoutMs(job.timeLimitMs(), props.runTimeoutMs());
        int compileSec = Math.max(1, (int) Math.ceil(props.compileTimeoutMs() / 1000.0));
        int runSec = Math.max(1, (int) Math.ceil(runTimeoutMs / 1000.0));
        int memoryMb = DockerCommandBuilder.clampMemoryMb(job.memoryLimitMb(), props.memoryMb());

        String containerName = buildContainerName(job.jobId());
        String script = buildFreeformScript(compileSec, runSec, memoryMb);
        List<String> command = DockerCommandBuilder.buildRunCommand(
                props, containerName, memoryMb, runTimeoutMs, "sh", "-c", script);

        String srcB64 = Base64.getEncoder().encodeToString(job.sourceCode().getBytes(StandardCharsets.UTF_8));
        String userStdin = job.stdinPayload() != null ? job.stdinPayload() : "";
        String containerStdin = srcB64 + "\n" + userStdin;

        statusListener.accept(SandboxModels.ExecutionStatus.RUNNING);
        long totalDeadlineMs = (long) props.compileTimeoutMs() + runTimeoutMs + 3000L;
        ContainerRunner.ExecutionOutcome outcome = containerRunner.execute(
                command, containerName, containerStdin, totalDeadlineMs, props.maxOutputBytes());

        if (isCompileError(outcome)) {
            return new SandboxModels.SandboxResultMessage(
                    job.jobId(),
                    SandboxModels.ExecutionStatus.COMPILE_ERROR,
                    outcome.stdout(),
                    "",
                    cleanCompileError(outcome.stderr()),
                    outcome.exitCode(),
                    (int) outcome.elapsedMs(),
                    null,
                    null);
        }
        if (isTimedOut(outcome)) {
            return new SandboxModels.SandboxResultMessage(
                    job.jobId(),
                    SandboxModels.ExecutionStatus.TIMEOUT,
                    outcome.stdout(),
                    "Execution exceeded time limit (" + runTimeoutMs + " ms).",
                    null,
                    outcome.exitCode(),
                    (int) outcome.elapsedMs(),
                    null,
                    null);
        }
        if (outcome.exitCode() == SIGSYS_SECCOMP_EXIT_159) {
            return new SandboxModels.SandboxResultMessage(
                    job.jobId(),
                    SandboxModels.ExecutionStatus.SECURITY_VIOLATION,
                    outcome.stdout(),
                    "Process terminated by sandbox seccomp policy (SIGSYS).",
                    null,
                    outcome.exitCode(),
                    (int) outcome.elapsedMs(),
                    null,
                    null);
        }
        if (outcome.exitCode() == SIGKILL_OOM_EXIT_137) {
            return new SandboxModels.SandboxResultMessage(
                    job.jobId(),
                    SandboxModels.ExecutionStatus.RUNTIME_ERROR,
                    outcome.stdout(),
                    "Memory limit exceeded (" + memoryMb + " MB cgroup OOM killed).",
                    null,
                    outcome.exitCode(),
                    (int) outcome.elapsedMs(),
                    null,
                    null);
        }

        SandboxModels.ExecutionStatus status = outcome.exitCode() == 0
                ? SandboxModels.ExecutionStatus.COMPLETED
                : SandboxModels.ExecutionStatus.RUNTIME_ERROR;
        return new SandboxModels.SandboxResultMessage(
                job.jobId(),
                status,
                outcome.stdout(),
                outcome.stderr(),
                null,
                outcome.exitCode(),
                (int) outcome.elapsedMs(),
                null,
                null);
    }

    private SandboxModels.SandboxResultMessage processChallenge(
            SandboxModels.SandboxJobPayload job, Consumer<SandboxModels.ExecutionStatus> statusListener) {
        List<SandboxModels.SandboxTestSpec> specs = job.testCases() != null ? job.testCases() : List.of();
        String runnerSource;
        try {
            runnerSource = JavaChallengeHarnessGenerator.generateRunnerSource(job.methodSignature());
        } catch (IllegalArgumentException ex) {
            return new SandboxModels.SandboxResultMessage(
                    job.jobId(),
                    SandboxModels.ExecutionStatus.RUNTIME_ERROR,
                    "",
                    "Harness generation error: " + ex.getMessage(),
                    null,
                    -1,
                    0,
                    null,
                    null);
        }

        int runTimeoutMs = DockerCommandBuilder.clampTimeoutMs(job.timeLimitMs(), props.runTimeoutMs());
        int compileSec = Math.max(1, (int) Math.ceil(props.compileTimeoutMs() / 1000.0));
        int runSec = Math.max(1, (int) Math.ceil(runTimeoutMs / 1000.0));
        int memoryMb = DockerCommandBuilder.clampMemoryMb(job.memoryLimitMb(), props.memoryMb());

        String containerName = buildContainerName(job.jobId());
        String script = buildChallengeScript(compileSec, runSec, memoryMb);
        List<String> command = DockerCommandBuilder.buildRunCommand(
                props, containerName, memoryMb, runTimeoutMs, "sh", "-c", script);

        String srcB64 = Base64.getEncoder().encodeToString(job.sourceCode().getBytes(StandardCharsets.UTF_8));
        String harnessB64 = Base64.getEncoder().encodeToString(runnerSource.getBytes(StandardCharsets.UTF_8));
        String nonce = TrustedChallengeEvaluator.generateNonce();
        String runnerInput = JavaChallengeHarnessGenerator.encodeRunnerInput(nonce, specs);
        String containerStdin = srcB64 + "\n" + harnessB64 + "\n" + runnerInput;

        statusListener.accept(SandboxModels.ExecutionStatus.RUNNING);
        long totalDeadlineMs = (long) props.compileTimeoutMs() + runTimeoutMs + 3000L;
        ContainerRunner.ExecutionOutcome outcome = containerRunner.execute(
                command, containerName, containerStdin, totalDeadlineMs, props.maxOutputBytes());

        if (isCompileError(outcome)) {
            return new SandboxModels.SandboxResultMessage(
                    job.jobId(),
                    SandboxModels.ExecutionStatus.COMPILE_ERROR,
                    "",
                    "",
                    cleanCompileError(outcome.stderr()),
                    outcome.exitCode(),
                    (int) outcome.elapsedMs(),
                    null,
                    null);
        }
        if (outcome.exitCode() == SIGKILL_OOM_EXIT_137 && !outcome.timedOut()) {
            return new SandboxModels.SandboxResultMessage(
                    job.jobId(),
                    SandboxModels.ExecutionStatus.RUNTIME_ERROR,
                    "",
                    "Memory limit exceeded (" + memoryMb + " MB cgroup OOM killed).",
                    null,
                    outcome.exitCode(),
                    (int) outcome.elapsedMs(),
                    null,
                    null);
        }

        return TrustedChallengeEvaluator.evaluate(
                job.jobId(),
                nonce,
                specs,
                outcome.stdout(),
                outcome.stderr(),
                outcome.exitCode(),
                isTimedOut(outcome),
                outcome.elapsedMs());
    }

    private String buildFreeformScript(int compileSec, int runSec, int memoryMb) {
        return "IFS= read -r SRC_B64 && "
                + "printf '%s' \"$SRC_B64\" | base64 -d > /work/Main.java && "
                + "timeout " + compileSec + " javac -J-Xmx128m -encoding UTF-8 -d /work /work/Main.java </dev/null 2>/work/compile.err; RC=$?; "
                + "if [ \"$RC\" -ne 0 ]; then "
                + "if [ \"$RC\" -eq 143 ] || [ \"$RC\" -eq 124 ]; then exit 124; fi; "
                + "echo '" + COMPILE_ERR_MARKER + "' >&2; cat /work/compile.err >&2; exit 65; fi && "
                + "rm -f /work/Main.java /work/compile.err && "
                + "exec timeout " + runSec + " java -Xmx" + memoryMb + "m -cp /work Main";
    }

    private String buildChallengeScript(int compileSec, int runSec, int memoryMb) {
        return "IFS= read -r SRC_B64 && IFS= read -r HARNESS_B64 && "
                + "printf '%s' \"$SRC_B64\" | base64 -d > /work/Solution.java && "
                + "printf '%s' \"$HARNESS_B64\" | base64 -d > /work/_AlgoVizRunner.java && "
                + "timeout " + compileSec + " javac -J-Xmx128m -encoding UTF-8 -d /work /work/Solution.java /work/_AlgoVizRunner.java </dev/null 2>/work/compile.err; RC=$?; "
                + "if [ \"$RC\" -ne 0 ]; then "
                + "if [ \"$RC\" -eq 143 ] || [ \"$RC\" -eq 124 ]; then exit 124; fi; "
                + "echo '" + COMPILE_ERR_MARKER + "' >&2; cat /work/compile.err >&2; exit 65; fi && "
                + "rm -f /work/Solution.java /work/_AlgoVizRunner.java /work/compile.err && "
                + "exec timeout " + runSec + " java -Xmx" + memoryMb + "m -cp /work _AlgoVizRunner";
    }

    private String buildContainerName(UUID jobId) {
        String shortId = jobId.toString().substring(0, 8);
        String suffix = UUID.randomUUID().toString().substring(0, 6);
        return DockerCommandBuilder.CONTAINER_PREFIX + shortId + "-" + suffix;
    }

    private boolean isCompileError(ContainerRunner.ExecutionOutcome outcome) {
        return outcome.exitCode() == COMPILE_ERROR_EXIT_CODE
                || (outcome.stderr() != null && outcome.stderr().contains(COMPILE_ERR_MARKER));
    }

    private boolean isTimedOut(ContainerRunner.ExecutionOutcome outcome) {
        return outcome.timedOut()
                || outcome.exitCode() == TIMEOUT_EXIT_124
                || outcome.exitCode() == SIGTERM_EXIT_143;
    }

    private String cleanCompileError(String rawStderr) {
        if (rawStderr == null) {
            return "";
        }
        return rawStderr.replace(COMPILE_ERR_MARKER, "")
                .replace("/work/", "")
                .trim();
    }
}
