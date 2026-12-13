package com.algoviz.algorithm.trace;

import com.algoviz.algorithm.api.AlgorithmModuleService;
import com.algoviz.algorithm.domain.AlgorithmCategory;
import com.algoviz.algorithm.domain.PriorityTier;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class KmpTraceGenerator implements TraceGenerator {

    private static final String CODE = """
            import java.util.ArrayList;
            import java.util.List;

            public static List<Integer> kmpSearch(String text, String pattern) {
                List<Integer> matches = new ArrayList<>();
                if (pattern.isEmpty()) {
                    return matches;
                }
                int[] lps = buildLps(pattern);
                int i = 0, j = 0;
                while (i < text.length()) {
                    if (text.charAt(i) == pattern.charAt(j)) {
                        i++;
                        j++;
                        if (j == pattern.length()) {
                            matches.add(i - j);
                            j = lps[j - 1];
                        }
                    } else if (j > 0) {
                        j = lps[j - 1];
                    } else {
                        i++;
                    }
                }
                return matches;
            }

            private static int[] buildLps(String pattern) {
                int[] lps = new int[pattern.length()];
                int len = 0, i = 1;
                while (i < pattern.length()) {
                    if (pattern.charAt(i) == pattern.charAt(len)) {
                        lps[i++] = ++len;
                    } else if (len > 0) {
                        len = lps[len - 1];
                    } else {
                        lps[i++] = 0;
                    }
                }
                return lps;
            }""";

    @Override
    public String slug() {
        return "kmp-pattern-matching";
    }

    @Override
    public String name() {
        return "KMP (Knuth-Morris-Pratt)";
    }

    @Override
    public AlgorithmCategory category() {
        return AlgorithmCategory.STRINGS;
    }

    @Override
    public int displayOrder() {
        return 2;
    }

    @Override
    public PriorityTier priorityTier() {
        return PriorityTier.P0;
    }

    @Override
    public String description() {
        return "Precomputes the longest prefix-suffix (LPS) table so mismatches never re-scan matched text characters.";
    }

    @Override
    public String timeComplexity() {
        return "O(n + m)";
    }

    @Override
    public String spaceComplexity() {
        return "O(m)";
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
        int[] lps = new int[m];

        builder.addStep(
                AlgorithmModuleService.TraceOperationType.HIGHLIGHT,
                29,
                StringTraceSupport.stringSnapshot(text, pattern, -1, 0, 0, matches, lps, "LPS"),
                Map.of("phase", "BUILD_LPS", "len", 0, "i", m > 1 ? 1 : 0),
                "Initialize LPS array of length " + m + " with lps[0] = 0");

        int len = 0;
        int lpsIdx = 1;
        while (lpsIdx < m) {
            builder.incrementComparisons();
            boolean charMatch = pattern.charAt(lpsIdx) == pattern.charAt(len);
            builder.addStep(
                    AlgorithmModuleService.TraceOperationType.COMPARE,
                    32,
                    StringTraceSupport.stringSnapshot(text, pattern, -1, lpsIdx, 0, matches, lps, "LPS"),
                    Map.of(
                            "phase", "BUILD_LPS",
                            "i", lpsIdx,
                            "len", len,
                            "charAtI", String.valueOf(pattern.charAt(lpsIdx)),
                            "charAtLen", String.valueOf(pattern.charAt(len))),
                    "Build LPS: compare pattern[" + lpsIdx + "]='" + pattern.charAt(lpsIdx)
                            + "' with pattern[" + len + "]='" + pattern.charAt(len) + "'");

            if (charMatch) {
                len++;
                lps[lpsIdx] = len;
                builder.addStep(
                        AlgorithmModuleService.TraceOperationType.ASSIGN,
                        33,
                        StringTraceSupport.stringSnapshot(text, pattern, -1, lpsIdx, 0, matches, lps, "LPS"),
                        Map.of("phase", "BUILD_LPS", "i", lpsIdx, "len", len, "lpsValue", len),
                        "Match in LPS: set lps[" + lpsIdx + "] = " + len);
                lpsIdx++;
            } else if (len > 0) {
                len = lps[len - 1];
                builder.addStep(
                        AlgorithmModuleService.TraceOperationType.HIGHLIGHT,
                        35,
                        StringTraceSupport.stringSnapshot(text, pattern, -1, lpsIdx, 0, matches, lps, "LPS"),
                        Map.of("phase", "BUILD_LPS", "i", lpsIdx, "len", len),
                        "Mismatch in LPS; fall back len = lps[len - 1] = " + len);
            } else {
                lps[lpsIdx] = 0;
                builder.addStep(
                        AlgorithmModuleService.TraceOperationType.ASSIGN,
                        37,
                        StringTraceSupport.stringSnapshot(text, pattern, -1, lpsIdx, 0, matches, lps, "LPS"),
                        Map.of("phase", "BUILD_LPS", "i", lpsIdx, "len", len, "lpsValue", 0),
                        "No prefix fallback; set lps[" + lpsIdx + "] = 0");
                lpsIdx++;
            }
        }

        int i = 0;
        int j = 0;
        builder.addStep(
                AlgorithmModuleService.TraceOperationType.HIGHLIGHT,
                10,
                StringTraceSupport.stringSnapshot(text, pattern, 0, 0, 0, matches, lps, "LPS"),
                Map.of("phase", "SEARCH", "i", i, "j", j, "offset", 0),
                "LPS table ready; start text scan with i=0, j=0");

        while (i < n) {
            int offset = i - j;
            builder.incrementComparisons();
            boolean charMatch = text.charAt(i) == pattern.charAt(j);
            builder.addStep(
                    AlgorithmModuleService.TraceOperationType.COMPARE,
                    12,
                    StringTraceSupport.stringSnapshot(text, pattern, i, j, offset, matches, lps, "LPS"),
                    Map.of(
                            "phase", "SEARCH",
                            "i", i,
                            "j", j,
                            "offset", offset,
                            "textChar", String.valueOf(text.charAt(i)),
                            "patternChar", String.valueOf(pattern.charAt(j))),
                    "Compare text[" + i + "]='" + text.charAt(i) + "' with pattern[" + j + "]='"
                            + pattern.charAt(j) + "' (offset=" + offset + ")");

            if (charMatch) {
                i++;
                j++;
                if (j == m) {
                    int matchStart = i - j;
                    matches.add(matchStart);
                    j = lps[j - 1];
                    builder.addStep(
                            AlgorithmModuleService.TraceOperationType.FOUND,
                            16,
                            StringTraceSupport.stringSnapshot(
                                    text, pattern, i - 1, m - 1, matchStart, matches, lps, "LPS"),
                            Map.of(
                                    "phase", "SEARCH",
                                    "matchIndex", matchStart,
                                    "nextJ", j,
                                    "matches", List.copyOf(matches)),
                            "Match found at index " + matchStart + "; shift j to lps[" + (m - 1) + "] = " + j);
                } else {
                    builder.addStep(
                            AlgorithmModuleService.TraceOperationType.HIGHLIGHT,
                            13,
                            StringTraceSupport.stringSnapshot(
                                    text, pattern, i < n ? i : n - 1, j, i - j, matches, lps, "LPS"),
                            Map.of("phase", "SEARCH", "i", i, "j", j, "offset", i - j),
                            "Characters match; advance to i=" + i + ", j=" + j);
                }
            } else if (j > 0) {
                j = lps[j - 1];
                builder.addStep(
                        AlgorithmModuleService.TraceOperationType.HIGHLIGHT,
                        20,
                        StringTraceSupport.stringSnapshot(text, pattern, i, j, i - j, matches, lps, "LPS"),
                        Map.of("phase", "SEARCH", "i", i, "j", j, "offset", i - j),
                        "Mismatch after partial match; shift pattern using lps to j=" + j + " (offset="
                                + (i - j) + ")");
            } else {
                i++;
                builder.addStep(
                        AlgorithmModuleService.TraceOperationType.HIGHLIGHT,
                        22,
                        StringTraceSupport.stringSnapshot(
                                text, pattern, i < n ? i : n - 1, j, i - j, matches, lps, "LPS"),
                        Map.of("phase", "SEARCH", "i", i, "j", j, "offset", i - j),
                        "Mismatch at pattern[0]; advance text index to i=" + i);
            }
        }

        if (matches.isEmpty()) {
            builder.addStep(
                    AlgorithmModuleService.TraceOperationType.NOT_FOUND,
                    25,
                    StringTraceSupport.stringSnapshot(
                            text, pattern, -1, -1, Math.max(0, n - m), matches, lps, "LPS"),
                    Map.of("matches", List.of(), "matchCount", 0),
                    "Pattern \"" + pattern + "\" not found in text");
        }

        builder.addStep(
                AlgorithmModuleService.TraceOperationType.DONE,
                25,
                StringTraceSupport.stringSnapshot(
                        text,
                        pattern,
                        -1,
                        -1,
                        matches.isEmpty() ? 0 : matches.get(matches.size() - 1),
                        matches,
                        lps,
                        "LPS"),
                Map.of("matches", List.copyOf(matches), "matchCount", matches.size()),
                "KMP search complete: found " + matches.size() + " match(es)");
        return builder.build();
    }
}
