package com.algoviz.algorithm.trace;

import com.algoviz.algorithm.api.AlgorithmModuleService;
import com.algoviz.algorithm.domain.AlgorithmCategory;
import com.algoviz.algorithm.domain.PriorityTier;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class LongestCommonSubsequenceTraceGenerator implements TraceGenerator {

    private static final String DEFAULT_A = "ABCBDAB";
    private static final String DEFAULT_B = "BDCABA";
    private static final int MAX_LEN = 12;

    private static final String CODE = """
            public static int lcs(String a, String b) {
                int m = a.length(), n = b.length();
                int[][] dp = new int[m + 1][n + 1];
                for (int i = 1; i <= m; i++) {
                    for (int j = 1; j <= n; j++) {
                        if (a.charAt(i - 1) == b.charAt(j - 1)) {
                            dp[i][j] = 1 + dp[i - 1][j - 1];
                        } else {
                            dp[i][j] = Math.max(dp[i - 1][j], dp[i][j - 1]);
                        }
                    }
                }
                return dp[m][n];
            }""";

    @Override
    public String slug() {
        return "longest-common-subsequence";
    }

    @Override
    public String name() {
        return "Longest Common Subsequence (LCS)";
    }

    @Override
    public AlgorithmCategory category() {
        return AlgorithmCategory.DYNAMIC_PROGRAMMING;
    }

    @Override
    public String subCategory() {
        return "8.2 2D DP";
    }

    @Override
    public int displayOrder() {
        return 14;
    }

    @Override
    public PriorityTier priorityTier() {
        return PriorityTier.P0;
    }

    @Override
    public String description() {
        return "Finds the length of the longest subsequence common to two strings via a 2D recurrence table.";
    }

    @Override
    public String timeComplexity() {
        return "O(m * n)";
    }

    @Override
    public String spaceComplexity() {
        return "O(m * n)";
    }

    @Override
    public int maxInputSize() {
        return MAX_LEN;
    }

    @Override
    public String referenceJavaCode() {
        return CODE;
    }

    @Override
    public Map<String, Object> defaultInput() {
        return Map.of("textInput", DEFAULT_A, "patternInput", DEFAULT_B);
    }

    @Override
    public List<AlgorithmModuleService.TraceStep> generate(AlgorithmModuleService.TraceRequest request) {
        String a = StringTraceSupport.extractText(request, DEFAULT_A, MAX_LEN);
        String b = StringTraceSupport.extractPattern(request, DEFAULT_B, MAX_LEN);
        int m = a.length();
        int n = b.length();
        int[][] dp = new int[m + 1][n + 1];

        List<String> rowLabels = DpGridTraceSupport.charLabels(a);
        List<String> colLabels = DpGridTraceSupport.charLabels(b);

        TraceBuilder builder = new TraceBuilder(CODE);
        builder.addStep(
                AlgorithmModuleService.TraceOperationType.HIGHLIGHT,
                3,
                DpGridTraceSupport.gridSnapshot(
                        dp, rowLabels, colLabels, DpGridTraceSupport.cell(0, 0), List.of(), List.of(), "FILL"),
                Map.of("m", m, "n", n, "textA", a, "textB", b),
                "Initialize (" + (m + 1) + " x " + (n + 1) + ") LCS table with 0s in row 0 and column 0");

        for (int i = 1; i <= m; i++) {
            char ca = a.charAt(i - 1);
            for (int j = 1; j <= n; j++) {
                char cb = b.charAt(j - 1);
                builder.incrementComparisons();
                if (ca == cb) {
                    dp[i][j] = 1 + dp[i - 1][j - 1];
                    builder.addStep(
                            AlgorithmModuleService.TraceOperationType.ASSIGN,
                            7,
                            DpGridTraceSupport.gridSnapshot(
                                    dp,
                                    rowLabels,
                                    colLabels,
                                    DpGridTraceSupport.cell(i, j),
                                    List.of(DpGridTraceSupport.cell(i - 1, j - 1)),
                                    List.of(),
                                    "FILL"),
                            Map.of(
                                    "i", i,
                                    "j", j,
                                    "charA", String.valueOf(ca),
                                    "charB", String.valueOf(cb),
                                    "cellValue", dp[i][j]),
                            "Match '" + ca + "' == '" + cb + "': dp[" + i + "][" + j + "] = 1 + dp["
                                    + (i - 1) + "][" + (j - 1) + "] = " + dp[i][j]);
                } else {
                    int up = dp[i - 1][j];
                    int left = dp[i][j - 1];
                    dp[i][j] = Math.max(up, left);
                    builder.addStep(
                            AlgorithmModuleService.TraceOperationType.ASSIGN,
                            9,
                            DpGridTraceSupport.gridSnapshot(
                                    dp,
                                    rowLabels,
                                    colLabels,
                                    DpGridTraceSupport.cell(i, j),
                                    List.of(DpGridTraceSupport.cell(i - 1, j), DpGridTraceSupport.cell(i, j - 1)),
                                    List.of(),
                                    "FILL"),
                            Map.of(
                                    "i", i,
                                    "j", j,
                                    "charA", String.valueOf(ca),
                                    "charB", String.valueOf(cb),
                                    "up", up,
                                    "left", left,
                                    "cellValue", dp[i][j]),
                            "Mismatch '" + ca + "' != '" + cb + "': dp[" + i + "][" + j + "] = max("
                                    + up + ", " + left + ") = " + dp[i][j]);
                }
            }
        }

        List<List<Integer>> highlightedPath = new ArrayList<>();
        StringBuilder lcsBuilder = new StringBuilder();
        int r = m;
        int c = n;
        while (r > 0 && c > 0) {
            highlightedPath.add(DpGridTraceSupport.cell(r, c));
            if (a.charAt(r - 1) == b.charAt(c - 1)) {
                char matched = a.charAt(r - 1);
                lcsBuilder.insert(0, matched);
                builder.addStep(
                        AlgorithmModuleService.TraceOperationType.HIGHLIGHT,
                        13,
                        DpGridTraceSupport.gridSnapshot(
                                dp,
                                rowLabels,
                                colLabels,
                                DpGridTraceSupport.cell(r, c),
                                List.of(DpGridTraceSupport.cell(r - 1, c - 1)),
                                highlightedPath,
                                "RECONSTRUCT"),
                        Map.of("r", r, "c", c, "matchedChar", String.valueOf(matched), "lcs", lcsBuilder.toString()),
                        "Reconstruct: '" + matched + "' matches; prepend to LCS -> \"" + lcsBuilder + "\"");
                r--;
                c--;
            } else if (dp[r - 1][c] >= dp[r][c - 1]) {
                builder.addStep(
                        AlgorithmModuleService.TraceOperationType.HIGHLIGHT,
                        13,
                        DpGridTraceSupport.gridSnapshot(
                                dp,
                                rowLabels,
                                colLabels,
                                DpGridTraceSupport.cell(r, c),
                                List.of(DpGridTraceSupport.cell(r - 1, c)),
                                highlightedPath,
                                "RECONSTRUCT"),
                        Map.of("r", r, "c", c, "lcs", lcsBuilder.toString()),
                        "Reconstruct: move up from (" + r + "," + c + ") to (" + (r - 1) + "," + c + ")");
                r--;
            } else {
                builder.addStep(
                        AlgorithmModuleService.TraceOperationType.HIGHLIGHT,
                        13,
                        DpGridTraceSupport.gridSnapshot(
                                dp,
                                rowLabels,
                                colLabels,
                                DpGridTraceSupport.cell(r, c),
                                List.of(DpGridTraceSupport.cell(r, c - 1)),
                                highlightedPath,
                                "RECONSTRUCT"),
                        Map.of("r", r, "c", c, "lcs", lcsBuilder.toString()),
                        "Reconstruct: move left from (" + r + "," + c + ") to (" + r + "," + (c - 1) + ")");
                c--;
            }
        }
        highlightedPath.add(DpGridTraceSupport.cell(r, c));

        String lcs = lcsBuilder.toString();
        builder.addStep(
                AlgorithmModuleService.TraceOperationType.DONE,
                13,
                DpGridTraceSupport.gridSnapshot(
                        dp, rowLabels, colLabels, null, List.of(), highlightedPath, "DONE"),
                Map.of("lcsLength", dp[m][n], "lcs", lcs, "textA", a, "textB", b),
                "LCS complete: length = " + dp[m][n] + ", subsequence = \"" + lcs + "\"");
        return builder.build();
    }
}
