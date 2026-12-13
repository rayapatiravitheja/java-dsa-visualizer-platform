package com.algoviz.algorithm.trace;

import com.algoviz.algorithm.api.AlgorithmModuleService;
import com.algoviz.core.exception.ApiException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class TraceBuilder {

    public static final int MAX_STEPS = 1000;

    private final int maxLine;
    private final List<AlgorithmModuleService.TraceStep> steps = new ArrayList<>();
    private int comparisons = 0;
    private int swaps = 0;

    public TraceBuilder(String referenceJavaCode) {
        this.maxLine = referenceJavaCode.split("\n", -1).length;
    }

    public void incrementComparisons() {
        this.comparisons++;
    }

    public void incrementSwaps() {
        this.swaps++;
    }

    public void addStep(
            AlgorithmModuleService.TraceOperationType operationType,
            int activeLine,
            Map<String, Object> stateSnapshot,
            Map<String, Object> variables,
            String explanation) {
        if (steps.size() >= MAX_STEPS) {
            throw ApiException.unprocessable("TRACE_STEP_LIMIT_EXCEEDED", "Visualization trace exceeded 1000 steps");
        }
        if (activeLine < 1 || activeLine > maxLine) {
            throw new IllegalStateException(
                    "Invalid activeLine " + activeLine + " outside [1, " + maxLine + "]");
        }
        int idx = steps.size();
        Map<String, Object> immutableSnapshot = stateSnapshot == null || stateSnapshot.isEmpty()
                ? Map.of()
                : Collections.unmodifiableMap(new LinkedHashMap<>(stateSnapshot));
        steps.add(new AlgorithmModuleService.TraceStep(
                idx,
                operationType,
                activeLine,
                immutableSnapshot,
                variables != null ? Map.copyOf(variables) : Map.of(),
                explanation,
                new AlgorithmModuleService.TraceMetrics(comparisons, swaps, idx + 1)));
    }

    public List<AlgorithmModuleService.TraceStep> build() {
        return List.copyOf(steps);
    }

    public static List<Integer> copyArray(int[] arr) {
        List<Integer> list = new ArrayList<>(arr.length);
        for (int v : arr) {
            list.add(v);
        }
        return list;
    }

    public static Map<String, Object> arraySnapshot(
            int[] arr, List<Integer> activeIndices, List<Integer> sortedIndices, Integer pivotIndex) {
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("array", copyArray(arr));
        snapshot.put("activeIndices", activeIndices != null ? List.copyOf(activeIndices) : List.of());
        snapshot.put("sortedIndices", sortedIndices != null ? List.copyOf(sortedIndices) : List.of());
        if (pivotIndex != null) {
            snapshot.put("pivotIndex", pivotIndex);
        }
        return snapshot;
    }
}
