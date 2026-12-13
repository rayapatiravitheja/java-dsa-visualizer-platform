package com.algoviz.algorithm.trace;

import com.algoviz.algorithm.api.AlgorithmModuleService;
import com.algoviz.algorithm.domain.AlgorithmCategory;
import com.algoviz.algorithm.domain.PriorityTier;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class EditDistanceTraceGenerator implements TraceGenerator {

    private static final String DEFAULT_A = "HORSE";
    private static final String DEFAULT_B = "ROS";
    private static final int MAX_LEN = 12;

    private static final String CODE = """
            public static int editDistance(String a, String b) {
                int m = a.length(), n = b.length();
                int[][] dp = new int[m + 1][n + 1];
                for (int i = 0; i <= m; i++) {
                    dp[i][0] = i;
                }
                for (int j = 0; j <= n; j++) {
                    dp[0][j] = j;
                }
                for (int i = 1; i <= m; i++) {
                    for (int j = 1; j <= n; j++) {
                        if (a.charAt(i - 1) == b.charAt(j - 1)) {
                            dp[i][j] = dp[i - 1][j - 1];
                        } else {
                            dp[i][j] = 1 + Math.min(dp[i - 1][j - 1], Math.min(dp[i - 1][j], dp[i][j - 1]));
                        }
                    }
                }
                return dp[m][n];
            }""";

    @Override
    public String slug() {
        return "edit-distance";
    }

    @Override
    public String name() {
        return "Edit Distance (Levenshtein)";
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
        return 16;
    }

    @Override
    public PriorityTier priorityTier() {
        return PriorityTier.P0;
    }

    @Override
    public String description() {
        return "Computes the minimum insert, delete, and replace edits to transform one string into another.";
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

        for (int i = 0; i <= m; i++) {
            dp[i][0] = i;
        }
        for (int j = 0; j <= n; j++) {
            dp[0][j] = j;
        }

        List<String> rowLabels = DpGridTraceSupport.charLabels(a);
        List<String> colLabels = DpGridTraceSupport.charLabels(b);

        TraceBuilder builder = new TraceBuilder(CODE);
        builder.addStep(
                AlgorithmModuleService.TraceOperationType.HIGHLIGHT,
                8,
                DpGridTraceSupport.gridSnapshot(
                        dp, rowLabels, colLabels, DpGridTraceSupport.cell(0, 0), List.of(), List.of(), "FILL"),
                Map.of("m", m, "n", n, "source", a, "target", b),
                "Initialize Edit Distance base row (0.." + n + ") and base column (0.." + m + ")");

        for (int i = 1; i <= m; i++) {
            char ca = a.charAt(i - 1);
            for (int j = 1; j <= n; j++) {
                char cb = b.charAt(j - 1);
                builder.incrementComparisons();
                if (ca == cb) {
                    dp[i][j] = dp[i - 1][j - 1];
                    builder.addStep(
                            AlgorithmModuleService.TraceOperationType.ASSIGN,
                            13,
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
                            "Characters match ('" + ca + "'): keep dp[" + (i - 1) + "][" + (j - 1) + "] = "
                                    + dp[i][j]);
                } else {
                    int replaceCost = dp[i - 1][j - 1];
                    int deleteCost = dp[i - 1][j];
                    int insertCost = dp[i][j - 1];
                    dp[i][j] = 1 + Math.min(replaceCost, Math.min(deleteCost, insertCost));
                    builder.addStep(
                            AlgorithmModuleService.TraceOperationType.ASSIGN,
                            15,
                            DpGridTraceSupport.gridSnapshot(
                                    dp,
                                    rowLabels,
                                    colLabels,
                                    DpGridTraceSupport.cell(i, j),
                                    List.of(
                                            DpGridTraceSupport.cell(i - 1, j - 1),
                                            DpGridTraceSupport.cell(i - 1, j),
                                            DpGridTraceSupport.cell(i, j - 1)),
                                    List.of(),
                                    "FILL"),
                            Map.of(
                                    "i", i,
                                    "j", j,
                                    "charA", String.valueOf(ca),
                                    "charB", String.valueOf(cb),
                                    "replaceCost", replaceCost,
                                    "deleteCost", deleteCost,
                                    "insertCost", insertCost,
                                    "cellValue", dp[i][j]),
                            "Edit '" + ca + "' -> '" + cb + "': 1 + min(replace=" + replaceCost + ", delete="
                                    + deleteCost + ", insert=" + insertCost + ") = " + dp[i][j]);
                }
            }
        }

        List<List<Integer>> highlightedPath = new ArrayList<>();
        List<String> operations = new ArrayList<>();
        int r = m;
        int c = n;
        while (r > 0 || c > 0) {
            highlightedPath.add(DpGridTraceSupport.cell(r, c));
            int nextR;
            int nextC;
            String op;
            if (r > 0 && c > 0 && a.charAt(r - 1) == b.charAt(c - 1)) {
                nextR = r - 1;
                nextC = c - 1;
                op = "KEEP '" + a.charAt(r - 1) + "'";
            } else if (r > 0 && c > 0 && dp[r][c] == dp[r - 1][c - 1] + 1) {
                nextR = r - 1;
                nextC = c - 1;
                op = "REPLACE '" + a.charAt(r - 1) + "'->'" + b.charAt(c - 1) + "'";
            } else if (r > 0 && dp[r][c] == dp[r - 1][c] + 1) {
                nextR = r - 1;
                nextC = c;
                op = "DELETE '" + a.charAt(r - 1) + "'";
            } else {
                nextR = r;
                nextC = c - 1;
                op = "INSERT '" + b.charAt(c - 1) + "'";
            }
            operations.add(op);
            builder.addStep(
                    AlgorithmModuleService.TraceOperationType.HIGHLIGHT,
                    19,
                    DpGridTraceSupport.gridSnapshot(
                            dp,
                            rowLabels,
                            colLabels,
                            DpGridTraceSupport.cell(r, c),
                            List.of(DpGridTraceSupport.cell(nextR, nextC)),
                            highlightedPath,
                            "RECONSTRUCT"),
                    Map.of("r", r, "c", c, "operation", op),
                    "Reconstruct: " + op + " from (" + r + "," + c + ") to (" + nextR + "," + nextC + ")");
            r = nextR;
            c = nextC;
        }
        highlightedPath.add(DpGridTraceSupport.cell(0, 0));
        Collections.reverse(operations);

        builder.addStep(
                AlgorithmModuleService.TraceOperationType.DONE,
                19,
                DpGridTraceSupport.gridSnapshot(
                        dp, rowLabels, colLabels, null, List.of(), highlightedPath, "DONE"),
                Map.of(
                        "editDistance", dp[m][n],
                        "source", a,
                        "target", b,
                        "operations", List.copyOf(operations)),
                "Edit Distance complete: minimum edits from \"" + a + "\" to \"" + b + "\" = " + dp[m][n]);
        return builder.build();
    }
}
