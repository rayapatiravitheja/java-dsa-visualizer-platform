package com.algoviz.algorithm.trace;

import com.algoviz.algorithm.api.AlgorithmModuleService;
import com.algoviz.algorithm.domain.AlgorithmCategory;
import com.algoviz.algorithm.domain.PriorityTier;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class RabinKarpTraceGenerator implements TraceGenerator {

    private static final long BASE = 256L;
    private static final long MOD = 1_000_000_007L;

    private static final String CODE = """
            import java.util.ArrayList;
            import java.util.List;

            public static List<Integer> rabinKarp(String text, String pattern) {
                List<Integer> matches = new ArrayList<>();
                int n = text.length(), m = pattern.length();
                if (m == 0 || m > n) {
                    return matches;
                }
                long base = 256, mod = 1_000_000_007L;
                long power = 1, patHash = 0, winHash = 0;
                for (int i = 0; i < m - 1; i++) {
                    power = (power * base) % mod;
                }
                for (int i = 0; i < m; i++) {
                    patHash = (patHash * base + pattern.charAt(i)) % mod;
                    winHash = (winHash * base + text.charAt(i)) % mod;
                }
                for (int i = 0; i <= n - m; i++) {
                    if (patHash == winHash && text.regionMatches(i, pattern, 0, m)) {
                        matches.add(i);
                    }
                    if (i < n - m) {
                        winHash = (winHash - text.charAt(i) * power % mod + mod) % mod;
                        winHash = (winHash * base + text.charAt(i + m)) % mod;
                    }
                }
                return matches;
            }""";

    @Override
    public String slug() {
        return "rabin-karp";
    }

    @Override
    public String name() {
        return "Rabin-Karp";
    }

    @Override
    public AlgorithmCategory category() {
        return AlgorithmCategory.STRINGS;
    }

    @Override
    public int displayOrder() {
        return 3;
    }

    @Override
    public PriorityTier priorityTier() {
        return PriorityTier.P1;
    }

    @Override
    public String description() {
        return "Uses a rolling polynomial hash to filter candidate substring positions before verifying exact character equality.";
    }

    @Override
    public String timeComplexity() {
        return "O(n + m) avg, O(nm) worst";
    }

    @Override
    public String spaceComplexity() {
        return "O(1)";
    }

    @Override
    public int maxInputSize() {
        return StringTraceSupport.MAX_TEXT_LENGTH;
    }

    @Override
    public String referenceJavaCode() {
        return CODE;
    }

    @Override
    public Map<String, Object> defaultInput() {
        return StringTraceSupport.defaultInput();
    }

    @Override
    public List<AlgorithmModuleService.TraceStep> generate(AlgorithmModuleService.TraceRequest request) {
        String text = StringTraceSupport.extractText(request);
        String pattern = StringTraceSupport.extractPattern(request);
        int n = text.length();
        int m = pattern.length();

        TraceBuilder builder = new TraceBuilder(CODE);
        List<Integer> matches = new ArrayList<>();

        if (m > n) {
            builder.addStep(
                    AlgorithmModuleService.TraceOperationType.HIGHLIGHT,
                    7,
                    StringTraceSupport.stringSnapshot(text, pattern, -1, -1, 0, matches),
                    Map.of("n", n, "m", m, "hashPattern", 0L, "hashWindow", 0L),
                    "Pattern length (" + m + ") exceeds text length (" + n + ")");
            builder.addStep(
                    AlgorithmModuleService.TraceOperationType.NOT_FOUND,
                    8,
                    StringTraceSupport.stringSnapshot(text, pattern, -1, -1, 0, matches),
                    Map.of("hashPattern", 0L, "hashWindow", 0L, "matches", List.of(), "matchCount", 0),
                    "Pattern \"" + pattern + "\" cannot match a shorter text");
            builder.addStep(
                    AlgorithmModuleService.TraceOperationType.DONE,
                    8,
                    StringTraceSupport.stringSnapshot(text, pattern, -1, -1, 0, matches),
                    Map.of("hashPattern", 0L, "hashWindow", 0L, "matches", List.of(), "matchCount", 0),
                    "Rabin-Karp complete: found 0 match(es)");
            return builder.build();
        }

        long power = 1L;
        for (int i = 0; i < m - 1; i++) {
            power = (power * BASE) % MOD;
        }

        long patHash = 0L;
        long winHash = 0L;
        for (int i = 0; i < m; i++) {
            patHash = (patHash * BASE + pattern.charAt(i)) % MOD;
            winHash = (winHash * BASE + text.charAt(i)) % MOD;
        }

        builder.addStep(
                AlgorithmModuleService.TraceOperationType.ASSIGN,
                16,
                StringTraceSupport.stringSnapshot(text, pattern, 0, 0, 0, matches),
                Map.of(
                        "i", 0,
                        "hashPattern", patHash,
                        "hashWindow", winHash,
                        "base", BASE,
                        "mod", MOD),
                "Compute initial hashPattern=" + patHash + " and hashWindow=" + winHash);

        for (int i = 0; i <= n - m; i++) {
            builder.incrementComparisons();
            boolean hashMatch = patHash == winHash;
            builder.addStep(
                    AlgorithmModuleService.TraceOperationType.COMPARE,
                    20,
                    StringTraceSupport.stringSnapshot(text, pattern, i, 0, i, matches),
                    Map.of("i", i, "hashPattern", patHash, "hashWindow", winHash),
                    "Offset " + i + ": compare hashWindow=" + winHash + " vs hashPattern=" + patHash);

            if (hashMatch) {
                boolean exactMatch = true;
                for (int j = 0; j < m; j++) {
                    builder.incrementComparisons();
                    boolean charMatch = text.charAt(i + j) == pattern.charAt(j);
                    builder.addStep(
                            AlgorithmModuleService.TraceOperationType.COMPARE,
                            20,
                            StringTraceSupport.stringSnapshot(text, pattern, i + j, j, i, matches),
                            Map.of(
                                    "i", i,
                                    "j", j,
                                    "hashPattern", patHash,
                                    "hashWindow", winHash,
                                    "textChar", String.valueOf(text.charAt(i + j)),
                                    "patternChar", String.valueOf(pattern.charAt(j))),
                            "Hash match at offset " + i + "; verify text[" + (i + j) + "]='"
                                    + text.charAt(i + j) + "' vs pattern[" + j + "]='" + pattern.charAt(j) + "'");
                    if (!charMatch) {
                        exactMatch = false;
                        break;
                    }
                }
                if (exactMatch) {
                    matches.add(i);
                    builder.addStep(
                            AlgorithmModuleService.TraceOperationType.FOUND,
                            21,
                            StringTraceSupport.stringSnapshot(text, pattern, i + m - 1, m - 1, i, matches),
                            Map.of(
                                    "i", i,
                                    "hashPattern", patHash,
                                    "hashWindow", winHash,
                                    "matchIndex", i,
                                    "matches", List.copyOf(matches)),
                            "Verified exact match at index " + i);
                }
            }

            if (i < n - m) {
                winHash = (winHash - text.charAt(i) * power % MOD + MOD) % MOD;
                winHash = (winHash * BASE + text.charAt(i + m)) % MOD;
                builder.addStep(
                        AlgorithmModuleService.TraceOperationType.ASSIGN,
                        25,
                        StringTraceSupport.stringSnapshot(text, pattern, i + 1, 0, i + 1, matches),
                        Map.of("i", i + 1, "hashPattern", patHash, "hashWindow", winHash),
                        "Roll window hash to offset " + (i + 1) + ": hashWindow=" + winHash);
            }
        }

        if (matches.isEmpty()) {
            builder.addStep(
                    AlgorithmModuleService.TraceOperationType.NOT_FOUND,
                    28,
                    StringTraceSupport.stringSnapshot(text, pattern, -1, -1, Math.max(0, n - m), matches),
                    Map.of(
                            "hashPattern", patHash,
                            "hashWindow", winHash,
                            "matches", List.of(),
                            "matchCount", 0),
                    "Pattern \"" + pattern + "\" not found in text");
        }

        builder.addStep(
                AlgorithmModuleService.TraceOperationType.DONE,
                28,
                StringTraceSupport.stringSnapshot(
                        text,
                        pattern,
                        -1,
                        -1,
                        matches.isEmpty() ? 0 : matches.get(matches.size() - 1),
                        matches),
                Map.of(
                        "hashPattern", patHash,
                        "hashWindow", winHash,
                        "matches", List.copyOf(matches),
                        "matchCount", matches.size()),
                "Rabin-Karp complete: found " + matches.size() + " match(es)");
        return builder.build();
    }
}
