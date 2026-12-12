package com.algoviz.sandbox;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class TrustedChallengeEvaluator {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final int SECCOMP_SIGSYS_EXIT_CODE = 159;
    private static final String CASE_PREFIX = "__AV_CASE__:";
    private static final String END_PREFIX = "__AV_END__:";

    private record ParsedCase(boolean ok, String payload) {}

    private TrustedChallengeEvaluator() {}

    public static String generateNonce() {
        byte[] bytes = new byte[32];
        SECURE_RANDOM.nextBytes(bytes);
        return HexFormat.of().formatHex(bytes);
    }

    public static SandboxModels.SandboxResultMessage evaluate(
            UUID jobId,
            String expectedNonce,
            List<SandboxModels.SandboxTestSpec> specs,
            String containerStdout,
            String containerStderr,
            int exitCode,
            boolean timedOut,
            long elapsedMs) {
        int totalTests = specs != null ? specs.size() : 0;
        if (timedOut) {
            Map<String, Object> summary = summaryMap("TIMEOUT", 0, totalTests, List.of(), 0, countHidden(specs));
            return new SandboxModels.SandboxResultMessage(
                    jobId,
                    SandboxModels.ExecutionStatus.TIMEOUT,
                    "",
                    "Execution exceeded configured time limit.",
                    null,
                    -1,
                    (int) elapsedMs,
                    null,
                    summary);
        }
        if (exitCode == SECCOMP_SIGSYS_EXIT_CODE) {
            Map<String, Object> summary =
                    summaryMap("SECURITY_VIOLATION", 0, totalTests, List.of(), 0, countHidden(specs));
            return new SandboxModels.SandboxResultMessage(
                    jobId,
                    SandboxModels.ExecutionStatus.SECURITY_VIOLATION,
                    "",
                    "Process terminated by sandbox seccomp policy (SIGSYS).",
                    null,
                    exitCode,
                    (int) elapsedMs,
                    null,
                    summary);
        }

        Map<Integer, ParsedCase> parsedByOrdinal = new LinkedHashMap<>();
        boolean validEndFooter = false;
        String[] lines = (containerStdout != null ? containerStdout : "").split("\\R");
        byte[] expectedBytes = expectedNonce.getBytes(StandardCharsets.UTF_8);

        for (String line : lines) {
            if (line.startsWith(END_PREFIX)) {
                String token = line.substring(END_PREFIX.length()).trim();
                if (MessageDigest.isEqual(expectedBytes, token.getBytes(StandardCharsets.UTF_8))) {
                    validEndFooter = true;
                    break;
                }
            } else if (line.startsWith(CASE_PREFIX)) {
                String remainder = line.substring(CASE_PREFIX.length());
                String[] parts = remainder.split(":", 4);
                if (parts.length == 4
                        && MessageDigest.isEqual(expectedBytes, parts[0].getBytes(StandardCharsets.UTF_8))) {
                    try {
                        int ordinal = Integer.parseInt(parts[1]);
                        boolean ok = "OK".equals(parts[2]);
                        String decoded = new String(
                                Base64.getDecoder().decode(parts[3]), StandardCharsets.UTF_8);
                        parsedByOrdinal.putIfAbsent(ordinal, new ParsedCase(ok, decoded));
                    } catch (IllegalArgumentException ignored) {
                        // Ignore malformed untrusted lines
                    }
                }
            }
        }

        if (!validEndFooter || parsedByOrdinal.size() < totalTests) {
            String errText = containerStderr != null && !containerStderr.isBlank()
                    ? containerStderr
                    : "Security/harness violation: Solution exited prematurely or altered runner output channel.";
            boolean isOomOrCrash = containerStderr != null && containerStderr.contains("OutOfMemoryError");
            SandboxModels.ExecutionStatus status = isOomOrCrash
                    ? SandboxModels.ExecutionStatus.RUNTIME_ERROR
                    : SandboxModels.ExecutionStatus.SECURITY_VIOLATION;
            Map<String, Object> summary =
                    summaryMap(status.name(), 0, totalTests, List.of(), 0, countHidden(specs));
            return new SandboxModels.SandboxResultMessage(
                    jobId, status, "", errText, null, exitCode, (int) elapsedMs, null, summary);
        }

        int passedTests = 0;
        int hiddenPassed = 0;
        int hiddenTotal = 0;
        boolean anyRuntimeError = false;
        String firstRuntimeError = null;
        List<Map<String, Object>> publicResults = new ArrayList<>();

        for (SandboxModels.SandboxTestSpec spec : specs) {
            if (spec.hidden()) {
                hiddenTotal++;
            }
            ParsedCase actual = parsedByOrdinal.get(spec.ordinal());
            boolean passed = false;
            String actualOutput = null;
            String errorMsg = null;
            if (actual == null) {
                anyRuntimeError = true;
                errorMsg = "Missing test case execution result";
            } else if (!actual.ok()) {
                anyRuntimeError = true;
                errorMsg = actual.payload();
                if (firstRuntimeError == null) {
                    firstRuntimeError = errorMsg;
                }
            } else {
                actualOutput = actual.payload();
                passed = normalizeOutput(actualOutput).equals(normalizeOutput(spec.expectedOutput()));
                if (passed) {
                    passedTests++;
                    if (spec.hidden()) {
                        hiddenPassed++;
                    }
                }
            }

            if (!spec.hidden()) {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("ordinal", spec.ordinal());
                item.put("passed", passed);
                item.put("actualOutput", actualOutput);
                item.put("error", errorMsg);
                publicResults.add(item);
            }
        }

        SandboxModels.ExecutionStatus status;
        String verdict;
        if (anyRuntimeError) {
            status = SandboxModels.ExecutionStatus.RUNTIME_ERROR;
            verdict = "RUNTIME_ERROR";
        } else if (passedTests == totalTests) {
            status = SandboxModels.ExecutionStatus.COMPLETED;
            verdict = "ACCEPTED";
        } else {
            status = SandboxModels.ExecutionStatus.WRONG_ANSWER;
            verdict = "WRONG_ANSWER";
        }

        Map<String, Object> summary = summaryMap(
                verdict, passedTests, totalTests, publicResults, hiddenPassed, hiddenTotal);
        return new SandboxModels.SandboxResultMessage(
                jobId,
                status,
                "",
                firstRuntimeError != null ? firstRuntimeError : containerStderr,
                null,
                exitCode,
                (int) elapsedMs,
                null,
                summary);
    }

    private static int countHidden(List<SandboxModels.SandboxTestSpec> specs) {
        if (specs == null) {
            return 0;
        }
        return (int) specs.stream().filter(SandboxModels.SandboxTestSpec::hidden).count();
    }

    private static Map<String, Object> summaryMap(
            String verdict,
            int passedTests,
            int totalTests,
            List<Map<String, Object>> publicResults,
            int hiddenPassed,
            int hiddenTotal) {
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("verdict", verdict);
        summary.put("passedTests", passedTests);
        summary.put("totalTests", totalTests);
        summary.put("publicResults", publicResults);
        summary.put("hiddenPassed", hiddenPassed);
        summary.put("hiddenTotal", hiddenTotal);
        return summary;
    }

    static String normalizeOutput(String raw) {
        if (raw == null) {
            return "";
        }
        String trimmed = raw.trim();
        if ((trimmed.startsWith("[") && trimmed.endsWith("]"))
                || (trimmed.startsWith("{") && trimmed.endsWith("}"))) {
            return trimmed.replaceAll(",\\s+", ",");
        }
        return trimmed;
    }
}
