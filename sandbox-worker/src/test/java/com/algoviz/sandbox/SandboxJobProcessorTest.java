package com.algoviz.sandbox;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class SandboxJobProcessorTest {

    private static final SandboxWorkerProperties PROPS = SandboxWorkerProperties.fromEnv(Map.of(
            "SANDBOX_SECCOMP_PROFILE", "/app/seccomp-jvm21.json",
            "SANDBOX_MAX_OUTPUT_BYTES", "128"));

    private static class StubRunner implements ContainerRunner {
        final List<String> removedContainers = new ArrayList<>();
        List<String> lastCommand;
        String lastStdin;
        ExecutionOutcome nextOutcome;
        java.util.function.Function<String, ExecutionOutcome> responder;

        @Override
        public ExecutionOutcome execute(
                List<String> command, String containerName, String stdinData, long timeoutMs, int maxOutputBytes) {
            this.lastCommand = command;
            this.lastStdin = stdinData;
            return responder != null ? responder.apply(stdinData) : nextOutcome;
        }

        @Override
        public void forceRemoveContainer(String containerName) {
            removedContainers.add(containerName);
        }

        @Override
        public int sweepOrphanContainers() {
            return 0;
        }
    }

    @Test
    void processesFreeformSuccessAndCompileErrorsAndSeccompViolations() {
        StubRunner runner = new StubRunner();
        SandboxJobProcessor processor = new SandboxJobProcessor(PROPS, runner);
        UUID jobId = UUID.randomUUID();
        SandboxModels.SandboxJobPayload freeform = new SandboxModels.SandboxJobPayload(
                jobId,
                SandboxModels.ExecutionJobType.FREEFORM,
                null,
                null,
                3000,
                256,
                "public class Main { public static void main(String[] a){ System.out.println(42); } }",
                "hello\n",
                null);

        runner.nextOutcome = new ContainerRunner.ExecutionOutcome(0, "42\n", "", false, 45L);
        SandboxModels.SandboxResultMessage ok = processor.process(freeform);
        assertEquals(SandboxModels.ExecutionStatus.COMPLETED, ok.status());
        assertEquals("42\n", ok.stdout());
        assertTrue(runner.lastCommand.contains("--network=none"));
        assertTrue(runner.lastStdin.endsWith("hello\n"));

        runner.nextOutcome = new ContainerRunner.ExecutionOutcome(
                65, "", "__AV_COMPILE_ERR__\n/work/Main.java:1: error: ';' expected\n", false, 12L);
        SandboxModels.SandboxResultMessage compileErr = processor.process(freeform);
        assertEquals(SandboxModels.ExecutionStatus.COMPILE_ERROR, compileErr.status());
        assertTrue(compileErr.compileError().contains("Main.java:1: error: ';' expected"));

        runner.nextOutcome = new ContainerRunner.ExecutionOutcome(159, "", "SIGSYS", false, 9L);
        SandboxModels.SandboxResultMessage seccompErr = processor.process(freeform);
        assertEquals(SandboxModels.ExecutionStatus.SECURITY_VIOLATION, seccompErr.status());

        runner.nextOutcome = new ContainerRunner.ExecutionOutcome(137, "", "", false, 100L);
        SandboxModels.SandboxResultMessage oomErr = processor.process(freeform);
        assertEquals(SandboxModels.ExecutionStatus.RUNTIME_ERROR, oomErr.status());
        assertTrue(oomErr.stderr().contains("Memory limit exceeded"));

        runner.nextOutcome = new ContainerRunner.ExecutionOutcome(143, "", "", false, 3000L);
        SandboxModels.SandboxResultMessage timeoutErr = processor.process(freeform);
        assertEquals(SandboxModels.ExecutionStatus.TIMEOUT, timeoutErr.status());
    }

    @Test
    void processesChallengeWithNonceValidationAndStripsSecretsFromCommand() {
        StubRunner runner = new StubRunner();
        SandboxJobProcessor processor = new SandboxJobProcessor(PROPS, runner);
        UUID jobId = UUID.randomUUID();
        List<SandboxModels.SandboxTestSpec> specs = List.of(
                new SandboxModels.SandboxTestSpec(1, "2,7|9", "[0,1]", false),
                new SandboxModels.SandboxTestSpec(2, "3,3|6", "[0,1]", true));
        SandboxModels.SandboxJobPayload challenge = new SandboxModels.SandboxJobPayload(
                jobId,
                SandboxModels.ExecutionJobType.CHALLENGE,
                UUID.randomUUID(),
                "int[] twoSum(int[] nums, int target)",
                3000,
                256,
                "public class Solution { public int[] twoSum(int[] n, int t) { return new int[]{0,1}; } }",
                null,
                specs);

        // First simulate forged / missing nonce outcome -> SECURITY_VIOLATION
        runner.nextOutcome = new ContainerRunner.ExecutionOutcome(0, "ACCEPTED\n", "", false, 20L);
        SandboxModels.SandboxResultMessage forged = processor.process(challenge);
        assertEquals(SandboxModels.ExecutionStatus.SECURITY_VIOLATION, forged.status());

        // Expected outputs never appear in command or stdin passed to container
        String joinedCmd = String.join(" ", runner.lastCommand);
        assertTrue(!joinedCmd.contains("[0,1]") && !runner.lastStdin.contains("WzAsMV0="));

        // Stub dynamically extracts current invocation's fresh nonce from stdinData (nonces cannot be replayed)
        SandboxJobProcessorTestRunnerDynamic(runner, specs);
        SandboxModels.SandboxResultMessage accepted = processor.process(challenge);
        assertEquals(SandboxModels.ExecutionStatus.COMPLETED, accepted.status());
        assertEquals("ACCEPTED", accepted.verdictSummary().get("verdict"));
        assertEquals(2, accepted.verdictSummary().get("passedTests"));
    }

    @Test
    void freeformAndChallengeScriptsPreserveJavacTimeoutExitCodeInsteadOfNegating() {
        StubRunner runner = new StubRunner();
        runner.nextOutcome = new ContainerRunner.ExecutionOutcome(0, "", "", false, 10L);
        SandboxJobProcessor processor = new SandboxJobProcessor(PROPS, runner);

        processor.process(new SandboxModels.SandboxJobPayload(
                UUID.randomUUID(),
                SandboxModels.ExecutionJobType.FREEFORM,
                null,
                null,
                3000,
                256,
                "public class Main {}",
                "",
                null));
        String freeformScript = runner.lastCommand.getLast();
        assertFalse(freeformScript.contains("if ! timeout"), "if ! timeout zeroes $? before RC capture");
        assertTrue(freeformScript.contains("</dev/null 2>/work/compile.err; RC=$?;"));

        SandboxJobProcessorTestRunnerDynamic(runner, List.of());
        processor.process(new SandboxModels.SandboxJobPayload(
                UUID.randomUUID(),
                SandboxModels.ExecutionJobType.CHALLENGE,
                UUID.randomUUID(),
                "int solve(int x)",
                3000,
                256,
                "public class Solution { public int solve(int x) { return x; } }",
                "",
                List.of(new SandboxModels.SandboxTestSpec(1, "1", "1", false))));
        String challengeScript = runner.lastCommand.getLast();
        assertFalse(challengeScript.contains("if ! timeout"), "if ! timeout zeroes $? before RC capture");
        assertTrue(challengeScript.contains("</dev/null 2>/work/compile.err; RC=$?;"));
    }

    private void SandboxJobProcessorTestRunnerDynamic(
            StubRunner runner, List<SandboxModels.SandboxTestSpec> specs) {
        String b64Val = Base64.getEncoder().encodeToString("[0,1]".getBytes(StandardCharsets.UTF_8));
        runner.responder = stdin -> {
            String[] lines = stdin.split("\n");
            String sentNonce = lines[2];
            StringBuilder out = new StringBuilder();
            for (SandboxModels.SandboxTestSpec spec : specs) {
                out.append("__AV_CASE__:").append(sentNonce).append(':').append(spec.ordinal()).append(":OK:")
                        .append(b64Val).append('\n');
            }
            out.append("__AV_END__:").append(sentNonce).append('\n');
            return new ContainerRunner.ExecutionOutcome(0, out.toString(), "", false, 35L);
        };
    }
}
