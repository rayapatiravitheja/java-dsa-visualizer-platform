package com.algoviz.algorithm.trace;

import com.algoviz.algorithm.api.AlgorithmModuleService;
import com.algoviz.algorithm.domain.AlgorithmCategory;
import com.algoviz.algorithm.domain.PriorityTier;
import com.algoviz.core.exception.ApiException;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class SlidingWindowFixedTraceGenerator implements TraceGenerator {

    private static final String CODE = """
            public static int maxFixedWindowSum(int[] arr, int k) {
                int windowSum = 0;
                for (int i = 0; i < k; i++) {
                    windowSum += arr[i];
                }
                int maxSum = windowSum;
                for (int i = k; i < arr.length; i++) {
                    windowSum += arr[i] - arr[i - k];
                    maxSum = Math.max(maxSum, windowSum);
                }
                return maxSum;
            }""";

    @Override
    public String slug() {
        return "sliding-window-fixed";
    }

    @Override
    public String name() {
        return "Sliding Window (Fixed)";
    }

    @Override
    public AlgorithmCategory category() {
        return AlgorithmCategory.ARRAYS_TECHNIQUES;
    }

    @Override
    public int displayOrder() {
        return 8;
    }

    @Override
    public PriorityTier priorityTier() {
        return PriorityTier.P0;
    }

    @Override
    public String description() {
        return "Maintains a fixed-size window of k elements to compute maximum subarray sums without recomputing.";
    }

    @Override
    public String timeComplexity() {
        return "O(n)";
    }

    @Override
    public String spaceComplexity() {
        return "O(1)";
    }

    @Override
    public String referenceJavaCode() {
        return CODE;
    }

    @Override
    public Map<String, Object> defaultInput() {
        return Map.of("arrayInput", List.of(2, 1, 5, 1, 3, 2), "targetValue", 3);
    }

    @Override
    public List<AlgorithmModuleService.TraceStep> generate(AlgorithmModuleService.TraceRequest request) {
        int[] arr = TraceInputSupport.extractArray(request, List.of(2, 1, 5, 1, 3, 2), maxInputSize());
        int k = (request != null && request.targetValue() != null) ? request.targetValue() : 3;
        if (k < 1 || k > arr.length) {
            throw ApiException.badRequest(
                    "INVALID_INPUT", "Window size k must be between 1 and array length (" + arr.length + ")");
        }

        TraceBuilder builder = new TraceBuilder(CODE);
        int windowSum = 0;
        for (int i = 0; i < k; i++) {
            windowSum += arr[i];
            builder.addStep(
                    AlgorithmModuleService.TraceOperationType.ASSIGN,
                    4,
                    TraceBuilder.arraySnapshot(arr, TraceInputSupport.indexRange(0, i), List.of(), null),
                    Map.of("i", i, "k", k, "windowSum", windowSum),
                    "Accumulate initial window element arr[" + i + "]=" + arr[i] + " -> windowSum=" + windowSum);
        }

        int maxSum = windowSum;
        int bestStart = 0;
        builder.addStep(
                AlgorithmModuleService.TraceOperationType.HIGHLIGHT,
                6,
                TraceBuilder.arraySnapshot(
                        arr, TraceInputSupport.indexRange(0, k - 1), TraceInputSupport.indexRange(0, k - 1), null),
                Map.of("k", k, "windowSum", windowSum, "maxSum", maxSum, "bestStart", bestStart),
                "Initial window [0.." + (k - 1) + "] sum = " + maxSum);

        for (int i = k; i < arr.length; i++) {
            int start = i - k + 1;
            windowSum += arr[i] - arr[i - k];
            builder.addStep(
                    AlgorithmModuleService.TraceOperationType.ASSIGN,
                    8,
                    TraceBuilder.arraySnapshot(
                            arr,
                            TraceInputSupport.indexRange(start, i),
                            TraceInputSupport.indexRange(bestStart, bestStart + k - 1),
                            i),
                    Map.of(
                            "i", i,
                            "removed", arr[i - k],
                            "added", arr[i],
                            "windowSum", windowSum,
                            "maxSum", maxSum),
                    "Slide window to [" + start + ".." + i + "]: windowSum=" + windowSum);

            builder.incrementComparisons();
            if (windowSum > maxSum) {
                maxSum = windowSum;
                bestStart = start;
                builder.addStep(
                        AlgorithmModuleService.TraceOperationType.HIGHLIGHT,
                        9,
                        TraceBuilder.arraySnapshot(
                                arr,
                                TraceInputSupport.indexRange(start, i),
                                TraceInputSupport.indexRange(bestStart, bestStart + k - 1),
                                null),
                        Map.of("maxSum", maxSum, "bestStart", bestStart, "k", k),
                        "New maxSum=" + maxSum + " at window [" + bestStart + ".." + (bestStart + k - 1) + "]");
            }
        }

        builder.addStep(
                AlgorithmModuleService.TraceOperationType.DONE,
                11,
                TraceBuilder.arraySnapshot(
                        arr, List.of(), TraceInputSupport.indexRange(bestStart, bestStart + k - 1), null),
                Map.of("maxSum", maxSum, "bestStart", bestStart, "k", k),
                "Sliding Window complete: maxSum = " + maxSum);
        return builder.build();
    }
}
