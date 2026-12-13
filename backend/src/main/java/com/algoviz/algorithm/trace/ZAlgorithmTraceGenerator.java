package com.algoviz.algorithm.trace;

import com.algoviz.algorithm.api.AlgorithmModuleService;
import com.algoviz.algorithm.domain.AlgorithmCategory;
import com.algoviz.algorithm.domain.PriorityTier;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class ZAlgorithmTraceGenerator implements TraceGenerator {

    private static final String CODE = """
            import java.util.ArrayList;
            import java.util.List;

            public static List<Integer> zSearch(String text, String pattern) {
                List<Integer> matches = new ArrayList<>();
                int m = pattern.length();
                if (m == 0 || m > text.length()) {
                    return matches;
                }
                String combined = pattern + "$" + text;
                int[] z = computeZArray(combined, m);
                for (int i = m + 1; i < z.length; i++) {
                    if (z[i] == m) {
                        matches.add(i - m - 1);
                    }
                }
                return matches;
            }

            private static int[] computeZArray(String s, int m) {
                int n = s.length();
                int[] z = new int[n];
                int left = 0, right = 0;
                for (int i = 1; i < n; i++) {
                    if (i <= right) {
                        z[i] = Math.min(right - i + 1, z[i - left]);
                    }
                    while (i + z[i] < n && z[i] < m && s.charAt(z[i]) == s.charAt(i + z[i])) {
                        z[i]++;
                    }
                    if (i + z[i] - 1 > right) {
                        left = i;
                        right = i + z[i] - 1;
                    }
                }
                return z;
            }""";

    @Override
    public String slug() {
        return "z-algorithm";
    }

    @Override
    public String name() {
        return "Z-Algorithm";
    }

    @Override
    public AlgorithmCategory category() {
        return AlgorithmCategory.STRINGS;
    }

    @Override
    public int displayOrder() {
        return 4;
    }

    @Override
    public PriorityTier priorityTier() {
        return PriorityTier.P1;
    }

    @Override
    public String description() {
        return "Computes the Z-array storing the longest prefix starting at each index that matches a prefix of the string.";
    }

    @Override
    public String timeComplexity() {
        return "O(n + m)";
    }

    @Override
    public String spaceComplexity() {
        return "O(n + m)";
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
            int[] emptyZ = new int[m + 1 + n];
            builder.addStep(
                    AlgorithmModuleService.TraceOperationType.HIGHLIGHT,
                    7,
                    StringTraceSupport.stringSnapshot(text, pattern, -1, -1, 0, matches, emptyZ, "Z-Array"),
                    Map.of("n", n, "m", m, "L", 0, "R", 0),
                    "Pattern length (" + m + ") exceeds text length (" + n + ")");
            builder.addStep(
                    AlgorithmModuleService.TraceOperationType.NOT_FOUND,
                    8,
                    StringTraceSupport.stringSnapshot(text, pattern, -1, -1, 0, matches, emptyZ, "Z-Array"),
                    Map.of("L", 0, "R", 0, "matches", List.of(), "matchCount", 0),
                    "Pattern \"" + pattern + "\" cannot match a shorter text");
            builder.addStep(
                    AlgorithmModuleService.TraceOperationType.DONE,
                    8,
                    StringTraceSupport.stringSnapshot(text, pattern, -1, -1, 0, matches, emptyZ, "Z-Array"),
                    Map.of("L", 0, "R", 0, "matches", List.of(), "matchCount", 0),
                    "Z-Algorithm complete: found 0 match(es)");
            return builder.build();
        }

        String combined = pattern + "$" + text;
        int total = combined.length();
        int[] z = new int[total];
        int left = 0;
        int right = 0;

        builder.addStep(
                AlgorithmModuleService.TraceOperationType.HIGHLIGHT,
                10,
                StringTraceSupport.stringSnapshot(text, pattern, -1, 0, 0, matches, z, "Z-Array"),
                Map.of("combined", combined, "L", left, "R", right, "m", m, "n", n),
                "Concatenate pattern + \"$\" + text (length " + total + ") and initialize Z-array");

        for (int i = 1; i < total; i++) {
            int candOffset = i >= m + 1 ? i - m - 1 : 0;
            if (i <= right) {
                z[i] = Math.min(right - i + 1, z[i - left]);
                builder.addStep(
                        AlgorithmModuleService.TraceOperationType.ASSIGN,
                        26,
                        StringTraceSupport.stringSnapshot(
                                text,
                                pattern,
                                i >= m + 1 ? Math.min(n - 1, candOffset) : -1,
                                i < m ? i : 0,
                                candOffset,
                                matches,
                                z,
                                "Z-Array"),
                        Map.of("i", i, "L", left, "R", right, "zValue", z[i]),
                        "Inside Z-box [" + left + ", " + right + "]: reuse z[" + (i - left)
                                + "] to initialize z[" + i + "] = " + z[i]);
            }

            while (i + z[i] < total && z[i] < m) {
                builder.incrementComparisons();
                char leftChar = combined.charAt(z[i]);
                char rightChar = combined.charAt(i + z[i]);
                int pIdx = z[i] < m ? z[i] : -1;
                int tIdx = (i + z[i] >= m + 1) ? (i + z[i] - m - 1) : -1;
                builder.addStep(
                        AlgorithmModuleService.TraceOperationType.COMPARE,
                        28,
                        StringTraceSupport.stringSnapshot(
                                text, pattern, tIdx, pIdx, candOffset, matches, z, "Z-Array"),
                        Map.of(
                                "i", i,
                                "L", left,
                                "R", right,
                                "zValue", z[i],
                                "leftChar", String.valueOf(leftChar),
                                "rightChar", String.valueOf(rightChar)),
                        "Compare combined[" + z[i] + "]='" + leftChar + "' with combined[" + (i + z[i])
                                + "]='" + rightChar + "'");
                if (leftChar == rightChar) {
                    z[i]++;
                    builder.addStep(
                            AlgorithmModuleService.TraceOperationType.ASSIGN,
                            29,
                            StringTraceSupport.stringSnapshot(
                                    text, pattern, tIdx, pIdx, candOffset, matches, z, "Z-Array"),
                            Map.of("i", i, "L", left, "R", right, "zValue", z[i]),
                            "Prefix extends; increment z[" + i + "] to " + z[i]);
                } else {
                    break;
                }
            }

            if (i + z[i] - 1 > right) {
                left = i;
                right = i + z[i] - 1;
                builder.addStep(
                        AlgorithmModuleService.TraceOperationType.HIGHLIGHT,
                        33,
                        StringTraceSupport.stringSnapshot(
                                text,
                                pattern,
                                i >= m + 1 ? Math.min(n - 1, candOffset) : -1,
                                -1,
                                candOffset,
                                matches,
                                z,
                                "Z-Array"),
                        Map.of("i", i, "L", left, "R", right, "zValue", z[i]),
                        "Expand Z-box to [L=" + left + ", R=" + right + "]");
            }

            if (i >= m + 1 && z[i] == m) {
                int matchStart = i - m - 1;
                matches.add(matchStart);
                builder.addStep(
                        AlgorithmModuleService.TraceOperationType.FOUND,
                        14,
                        StringTraceSupport.stringSnapshot(
                                text,
                                pattern,
                                matchStart + m - 1,
                                m - 1,
                                matchStart,
                                matches,
                                z,
                                "Z-Array"),
                        Map.of(
                                "i", i,
                                "L", left,
                                "R", right,
                                "zValue", z[i],
                                "matchIndex", matchStart,
                                "matches", List.copyOf(matches)),
                        "Z[" + i + "] == " + m + ": match found at text index " + matchStart);
            }
        }

        if (matches.isEmpty()) {
            builder.addStep(
                    AlgorithmModuleService.TraceOperationType.NOT_FOUND,
                    17,
                    StringTraceSupport.stringSnapshot(
                            text, pattern, -1, -1, Math.max(0, n - m), matches, z, "Z-Array"),
                    Map.of("L", left, "R", right, "matches", List.of(), "matchCount", 0),
                    "Pattern \"" + pattern + "\" not found in text");
        }

        builder.addStep(
                AlgorithmModuleService.TraceOperationType.DONE,
                17,
                StringTraceSupport.stringSnapshot(
                        text,
                        pattern,
                        -1,
                        -1,
                        matches.isEmpty() ? 0 : matches.get(matches.size() - 1),
                        matches,
                        z,
                        "Z-Array"),
                Map.of("L", left, "R", right, "matches", List.copyOf(matches), "matchCount", matches.size()),
                "Z-Algorithm complete: found " + matches.size() + " match(es)");
        return builder.build();
    }
}
