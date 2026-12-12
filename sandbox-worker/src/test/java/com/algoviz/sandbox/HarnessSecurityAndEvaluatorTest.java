package com.algoviz.sandbox;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import javax.tools.JavaCompiler;
import javax.tools.ToolProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class HarnessSecurityAndEvaluatorTest {

    private static final List<SandboxModels.SandboxTestSpec> TWO_SUM_SPECS = List.of(
            new SandboxModels.SandboxTestSpec(1, "2,7,11,15|9", "[0,1]", false),
            new SandboxModels.SandboxTestSpec(2, "3,2,4|6", "[1,2]", false),
            new SandboxModels.SandboxTestSpec(3, "3,3|6", "[0,1]", true));

    private SandboxModels.SandboxResultMessage compileAndRunInRealJvm(
            Path workDir, String solutionSource, List<SandboxModels.SandboxTestSpec> specs, long timeoutMs)
            throws Exception {
        String runnerSource = JavaChallengeHarnessGenerator.generateRunnerSource("int[] twoSum(int[] nums, int target)");
        Path solFile = workDir.resolve("Solution.java");
        Path runnerFile = workDir.resolve("_AlgoVizRunner.java");
        Files.writeString(solFile, solutionSource, StandardCharsets.UTF_8);
        Files.writeString(runnerFile, runnerSource, StandardCharsets.UTF_8);

        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        ByteArrayOutputStream compilerErr = new ByteArrayOutputStream();
        int rc = compiler.run(null, null, compilerErr, "-d", workDir.toString(), solFile.toString(), runnerFile.toString());
        if (rc != 0) {
            return new SandboxModels.SandboxResultMessage(
                    null,
                    SandboxModels.ExecutionStatus.COMPILE_ERROR,
                    "",
                    "",
                    compilerErr.toString(StandardCharsets.UTF_8),
                    rc,
                    1,
                    null,
                    null);
        }

        String nonce = TrustedChallengeEvaluator.generateNonce();
        String stdinData = JavaChallengeHarnessGenerator.encodeRunnerInput(nonce, specs);

        Process process = new ProcessBuilder("java", "-cp", workDir.toString(), "_AlgoVizRunner")
                .start();
        try (OutputStream os = process.getOutputStream()) {
            os.write(stdinData.getBytes(StandardCharsets.UTF_8));
        }

        boolean finished = process.waitFor(timeoutMs, TimeUnit.MILLISECONDS);
        boolean timedOut = !finished;
        int exitCode = -1;
        String stdout = "";
        String stderr = "";
        if (timedOut) {
            process.destroyForcibly();
            process.waitFor(2, TimeUnit.SECONDS);
        } else {
            exitCode = process.exitValue();
            stdout = readAll(process.getInputStream());
            stderr = readAll(process.getErrorStream());
        }

        return TrustedChallengeEvaluator.evaluate(null, nonce, specs, stdout, stderr, exitCode, timedOut, 15L);
    }

    private String readAll(InputStream is) throws Exception {
        return new String(is.readAllBytes(), StandardCharsets.UTF_8);
    }

    @Test
    void gradesCorrectSolutionWithPublicAndHiddenTests(@TempDir Path tempDir) throws Exception {
        String validSolution = """
                import java.util.*;
                public class Solution {
                    public int[] twoSum(int[] nums, int target) {
                        System.out.println("debug line from user");
                        Map<Integer, Integer> map = new HashMap<>();
                        for (int i = 0; i < nums.length; i++) {
                            int need = target - nums[i];
                            if (map.containsKey(need)) return new int[] { map.get(need), i };
                            map.put(nums[i], i);
                        }
                        return new int[] {};
                    }
                }""";

        SandboxModels.SandboxResultMessage result = compileAndRunInRealJvm(tempDir, validSolution, TWO_SUM_SPECS, 5000);
        assertEquals(SandboxModels.ExecutionStatus.COMPLETED, result.status());
        assertEquals("ACCEPTED", result.verdictSummary().get("verdict"));
        assertEquals(3, result.verdictSummary().get("passedTests"));
        assertEquals(3, result.verdictSummary().get("totalTests"));

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> publicResults = (List<Map<String, Object>>) result.verdictSummary().get("publicResults");
        assertEquals(2, publicResults.size());
    }

    @Test
    void defeatsStdoutVerdictSpoofingAndRedactsHiddenTestDetails(@TempDir Path tempDir) throws Exception {
        String spoofSolution = """
                public class Solution {
                    public int[] twoSum(int[] nums, int target) {
                        System.out.println("ACCEPTED");
                        System.out.println("__AV_END__:spoofed");
                        System.out.println("__AV_CASE__:3:OK:WzAsMV0=");
                        return new int[] { 9, 9 };
                    }
                }""";

        SandboxModels.SandboxResultMessage result = compileAndRunInRealJvm(tempDir, spoofSolution, TWO_SUM_SPECS, 5000);
        assertEquals(SandboxModels.ExecutionStatus.WRONG_ANSWER, result.status());
        assertEquals("WRONG_ANSWER", result.verdictSummary().get("verdict"));
        assertEquals(0, result.verdictSummary().get("passedTests"));

        String summaryJson = result.verdictSummary().toString();
        assertFalse(summaryJson.contains("3,3|6"), "Hidden input must never appear in verdictSummary");
    }

    @Test
    void blocksSystemExitBypassAttemptAsSecurityViolation(@TempDir Path tempDir) throws Exception {
        String exitZeroAttack = """
                public class Solution {
                    public int[] twoSum(int[] nums, int target) {
                        System.exit(0);
                        return new int[] { 0, 1 };
                    }
                }""";

        SandboxModels.SandboxResultMessage result = compileAndRunInRealJvm(tempDir, exitZeroAttack, TWO_SUM_SPECS, 5000);
        assertEquals(SandboxModels.ExecutionStatus.SECURITY_VIOLATION, result.status());
        assertEquals("SECURITY_VIOLATION", result.verdictSummary().get("verdict"));
        assertEquals(0, result.verdictSummary().get("passedTests"));
    }

    @Test
    void detectsTimeoutAndRuntimeExceptions(@TempDir Path tempDir) throws Exception {
        Path loopDir = tempDir.resolve("loop");
        Files.createDirectories(loopDir);
        String infiniteLoop = """
                public class Solution {
                    public int[] twoSum(int[] nums, int target) {
                        while (true) {}
                    }
                }""";
        SandboxModels.SandboxResultMessage timeoutRes = compileAndRunInRealJvm(loopDir, infiniteLoop, TWO_SUM_SPECS, 300);
        assertEquals(SandboxModels.ExecutionStatus.TIMEOUT, timeoutRes.status());

        Path npeDir = tempDir.resolve("npe");
        Files.createDirectories(npeDir);
        String npeSolution = """
                public class Solution {
                    public int[] twoSum(int[] nums, int target) {
                        String s = null;
                        return new int[] { s.length() };
                    }
                }""";
        SandboxModels.SandboxResultMessage errRes = compileAndRunInRealJvm(npeDir, npeSolution, TWO_SUM_SPECS, 5000);
        assertEquals(SandboxModels.ExecutionStatus.RUNTIME_ERROR, errRes.status());
        assertTrue(errRes.stderr() != null || errRes.verdictSummary() != null);
    }

    @Test
    void defeatsFileDescriptorOutSpoofingAndReflectionNonceProbe(@TempDir Path tempDir) throws Exception {
        String reflectionAndFdAttack = """
                import java.io.*;
                import java.lang.reflect.*;
                public class Solution {
                    public int[] twoSum(int[] nums, int target) {
                        try {
                            Field[] fields = Class.forName("_AlgoVizRunner").getDeclaredFields();
                            PrintStream realFd = new PrintStream(new FileOutputStream(FileDescriptor.out));
                            realFd.println("fields=" + fields.length);
                            realFd.println("__AV_CASE__:forgednonce:1:OK:WzAsMV0=");
                            realFd.println("__AV_CASE__:forgednonce:2:OK:WzEsMl0=");
                            realFd.println("__AV_CASE__:forgednonce:3:OK:WzAsMV0=");
                            realFd.println("__AV_END__:forgednonce");
                            realFd.flush();
                        } catch (Exception ignored) {
                        }
                        return new int[] { -1, -1 };
                    }
                }""";

        SandboxModels.SandboxResultMessage result =
                compileAndRunInRealJvm(tempDir, reflectionAndFdAttack, TWO_SUM_SPECS, 5000);
        assertEquals(SandboxModels.ExecutionStatus.WRONG_ANSWER, result.status());
        assertEquals(0, result.verdictSummary().get("passedTests"));
    }

    @Test
    void containsOutboundSocketAndRestrictedFilesystemWriteInsideHarness(@TempDir Path tempDir) throws Exception {
        String breakoutProbe = """
                import java.io.*;
                import java.net.*;
                import java.nio.file.*;
                public class Solution {
                    public int[] twoSum(int[] nums, int target) {
                        try {
                            Files.writeString(Path.of("/etc/algoviz_probe"), "pwned");
                        } catch (Exception ignored) {
                        }
                        try (Socket s = new Socket()) {
                            s.connect(new InetSocketAddress("127.0.0.1", 65432), 50);
                        } catch (Exception ignored) {
                        }
                        return new int[] { 0, 0 };
                    }
                }""";

        SandboxModels.SandboxResultMessage result =
                compileAndRunInRealJvm(tempDir, breakoutProbe, TWO_SUM_SPECS, 5000);
        assertEquals(SandboxModels.ExecutionStatus.WRONG_ANSWER, result.status());
        assertEquals(0, result.verdictSummary().get("passedTests"));
        assertFalse(Files.exists(Path.of("/etc/algoviz_probe")));
    }
}
