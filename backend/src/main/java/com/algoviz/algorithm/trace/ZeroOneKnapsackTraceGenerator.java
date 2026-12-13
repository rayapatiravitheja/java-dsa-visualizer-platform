package com.algoviz.algorithm.trace;

import com.algoviz.algorithm.api.AlgorithmModuleService;
import com.algoviz.algorithm.domain.AlgorithmCategory;
import com.algoviz.algorithm.domain.PriorityTier;
import com.algoviz.core.exception.ApiException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class ZeroOneKnapsackTraceGenerator implements TraceGenerator {

    private static final List<Integer> DEFAULT_WEIGHTS = List.of(1, 3, 4, 5);
    private static final List<Integer> DEFAULT_VALUES = List.of(1, 4, 5, 7);
    private static final int DEFAULT_CAPACITY = 7;
    private static final int MAX_ITEMS = 8;
    private static final int MAX_WEIGHT = 50;
    private static final int MAX_CAPACITY = 15;

    private static final String CODE = """
            public static int knapsack01(int[] weights, int[] values, int capacity) {
                int n = weights.length;
                int[][] dp = new int[n + 1][capacity + 1];
                for (int i = 1; i <= n; i++) {
                    for (int w = 0; w <= capacity; w++) {
                        dp[i][w] = dp[i - 1][w];
                        if (weights[i - 1] <= w) {
                            dp[i][w] = Math.max(dp[i][w], dp[i - 1][w - weights[i - 1]] + values[i - 1]);
                        }
                    }
                }
                return dp[n][capacity];
            }""";

    @Override
    public String slug() {
        return "zero-one-knapsack";
    }

    @Override
    public String name() {
        return "0/1 Knapsack";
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
        return 9;
    }

    @Override
    public PriorityTier priorityTier() {
        return PriorityTier.P0;
    }

    @Override
    public String description() {
        return "Maximizes total value within capacity W when each item can be chosen at most once.";
    }

    @Override
    public String timeComplexity() {
        return "O(n * W)";
    }

    @Override
    public String spaceComplexity() {
        return "O(n * W)";
    }

    @Override
    public int maxInputSize() {
        return MAX_ITEMS;
    }

    @Override
    public String referenceJavaCode() {
        return CODE;
    }

    @Override
    public Map<String, Object> defaultInput() {
        return Map.of(
                "arrayInput", DEFAULT_WEIGHTS,
                "valuesInput", DEFAULT_VALUES,
                "targetValue", DEFAULT_CAPACITY);
    }

    @Override
    public List<AlgorithmModuleService.TraceStep> generate(AlgorithmModuleService.TraceRequest request) {
        int[] weights = extractWeights(request);
        int[] values = extractValues(request, weights);
        int capacity = (request != null && request.targetValue() != null) ? request.targetValue() : DEFAULT_CAPACITY;
        if (capacity < 0 || capacity > MAX_CAPACITY) {
            throw ApiException.badRequest(
                    "INVALID_INPUT", "Knapsack capacity must be between 0 and " + MAX_CAPACITY);
        }

        int n = weights.length;
        int[][] dp = new int[n + 1][capacity + 1];

        List<String> rowLabels = new ArrayList<>(n + 1);
        rowLabels.add("0 (empty)");
        for (int i = 0; i < n; i++) {
            rowLabels.add("I" + (i + 1) + " (w=" + weights[i] + ",v=" + values[i] + ")");
        }
        List<String> colLabels = new ArrayList<>(capacity + 1);
        for (int w = 0; w <= capacity; w++) {
            colLabels.add(String.valueOf(w));
        }
        List<String> immutableRowLabels = List.copyOf(rowLabels);
        List<String> immutableColLabels = List.copyOf(colLabels);

        TraceBuilder builder = new TraceBuilder(CODE);
        builder.addStep(
                AlgorithmModuleService.TraceOperationType.HIGHLIGHT,
                3,
                DpGridTraceSupport.gridSnapshot(
                        dp,
                        immutableRowLabels,
                        immutableColLabels,
                        DpGridTraceSupport.cell(0, 0),
                        List.of(),
                        List.of(),
                        "FILL"),
                Map.of("n", n, "capacity", capacity, "mode", "FILL"),
                "Initialize (" + (n + 1) + " x " + (capacity + 1) + ") 0/1 Knapsack DP table with 0s");

        for (int i = 1; i <= n; i++) {
            int wt = weights[i - 1];
            int val = values[i - 1];
            for (int w = 0; w <= capacity; w++) {
                builder.incrementComparisons();
                int excludeVal = dp[i - 1][w];
                if (wt <= w) {
                    int includeVal = dp[i - 1][w - wt] + val;
                    dp[i][w] = Math.max(excludeVal, includeVal);
                    builder.addStep(
                            AlgorithmModuleService.TraceOperationType.ASSIGN,
                            8,
                            DpGridTraceSupport.gridSnapshot(
                                    dp,
                                    immutableRowLabels,
                                    immutableColLabels,
                                    DpGridTraceSupport.cell(i, w),
                                    List.of(DpGridTraceSupport.cell(i - 1, w), DpGridTraceSupport.cell(i - 1, w - wt)),
                                    List.of(),
                                    "FILL"),
                            Map.of(
                                    "i", i,
                                    "w", w,
                                    "weight", wt,
                                    "value", val,
                                    "excludeVal", excludeVal,
                                    "includeVal", includeVal,
                                    "cellValue", dp[i][w]),
                            "Item " + i + " (w=" + wt + ", v=" + val + ") fits in w=" + w + ": max("
                                    + excludeVal + ", " + includeVal + ") = " + dp[i][w]);
                } else {
                    dp[i][w] = excludeVal;
                    builder.addStep(
                            AlgorithmModuleService.TraceOperationType.ASSIGN,
                            6,
                            DpGridTraceSupport.gridSnapshot(
                                    dp,
                                    immutableRowLabels,
                                    immutableColLabels,
                                    DpGridTraceSupport.cell(i, w),
                                    List.of(DpGridTraceSupport.cell(i - 1, w)),
                                    List.of(),
                                    "FILL"),
                            Map.of(
                                    "i", i,
                                    "w", w,
                                    "weight", wt,
                                    "value", val,
                                    "excludeVal", excludeVal,
                                    "cellValue", dp[i][w]),
                            "Item " + i + " (w=" + wt + ") exceeds w=" + w + ": inherit dp[" + (i - 1)
                                    + "][" + w + "] = " + dp[i][w]);
                }
            }
        }

        List<List<Integer>> highlightedPath = new ArrayList<>();
        List<Integer> selectedItems = new ArrayList<>();
        int r = n;
        int remW = capacity;
        highlightedPath.add(DpGridTraceSupport.cell(r, remW));
        while (r > 0) {
            boolean took = dp[r][remW] != dp[r - 1][remW];
            int nextW = took ? remW - weights[r - 1] : remW;
            if (took) {
                selectedItems.add(r);
            }
            builder.addStep(
                    AlgorithmModuleService.TraceOperationType.HIGHLIGHT,
                    12,
                    DpGridTraceSupport.gridSnapshot(
                            dp,
                            immutableRowLabels,
                            immutableColLabels,
                            DpGridTraceSupport.cell(r, remW),
                            List.of(DpGridTraceSupport.cell(r - 1, nextW)),
                            highlightedPath,
                            "RECONSTRUCT"),
                    Map.of(
                            "row", r,
                            "remainingCapacity", remW,
                            "selectedItem", took ? r : 0,
                            "selectedItems", List.copyOf(selectedItems)),
                    took
                            ? "Reconstruct: item " + r + " (w=" + weights[r - 1] + ", v=" + values[r - 1]
                                    + ") was selected; remaining capacity = " + nextW
                            : "Reconstruct: item " + r + " was skipped; remaining capacity = " + nextW);
            remW = nextW;
            r--;
            highlightedPath.add(DpGridTraceSupport.cell(r, remW));
        }

        Collections.reverse(selectedItems);
        int maxProfit = dp[n][capacity];
        builder.addStep(
                AlgorithmModuleService.TraceOperationType.DONE,
                12,
                DpGridTraceSupport.gridSnapshot(
                        dp,
                        immutableRowLabels,
                        immutableColLabels,
                        null,
                        List.of(),
                        highlightedPath,
                        "DONE"),
                Map.of(
                        "maxProfit", maxProfit,
                        "capacity", capacity,
                        "n", n,
                        "selectedItems", List.copyOf(selectedItems)),
                "0/1 Knapsack complete: maxProfit = " + maxProfit + ", selectedItems = " + selectedItems);
        return builder.build();
    }

    private static int[] extractWeights(AlgorithmModuleService.TraceRequest request) {
        List<Integer> raw = (request != null && request.arrayInput() != null) ? request.arrayInput() : DEFAULT_WEIGHTS;
        if (raw.isEmpty() || raw.size() > MAX_ITEMS) {
            throw ApiException.badRequest(
                    "INVALID_INPUT", "Item weights must contain between 1 and " + MAX_ITEMS + " elements");
        }
        int[] weights = new int[raw.size()];
        for (int i = 0; i < raw.size(); i++) {
            Integer v = raw.get(i);
            if (v == null || v < 1 || v > MAX_WEIGHT) {
                throw ApiException.badRequest(
                        "INVALID_INPUT", "Each item weight must be between 1 and " + MAX_WEIGHT);
            }
            weights[i] = v;
        }
        return weights;
    }

    private static int[] extractValues(AlgorithmModuleService.TraceRequest request, int[] weights) {
        int n = weights.length;
        if (request == null || request.valuesInput() == null) {
            if (n == DEFAULT_VALUES.size()) {
                return DEFAULT_VALUES.stream().mapToInt(Integer::intValue).toArray();
            }
            int[] fallback = new int[n];
            for (int i = 0; i < n; i++) {
                fallback[i] = i < DEFAULT_VALUES.size() ? DEFAULT_VALUES.get(i) : weights[i] + 2;
            }
            return fallback;
        }
        List<Integer> raw = request.valuesInput();
        if (raw.size() != n) {
            throw ApiException.badRequest(
                    "INVALID_INPUT", "Values length (" + raw.size() + ") must match weights length (" + n + ")");
        }
        int[] values = new int[n];
        for (int i = 0; i < n; i++) {
            Integer v = raw.get(i);
            if (v == null || v < 0 || v > 9999) {
                throw ApiException.badRequest("INVALID_INPUT", "Item values must be between 0 and 9999");
            }
            values[i] = v;
        }
        return values;
    }
}
