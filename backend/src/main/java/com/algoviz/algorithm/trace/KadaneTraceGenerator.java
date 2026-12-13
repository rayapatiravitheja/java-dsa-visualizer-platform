package com.algoviz.algorithm.trace;

import com.algoviz.algorithm.api.AlgorithmModuleService;
import com.algoviz.algorithm.domain.AlgorithmCategory;
import com.algoviz.algorithm.domain.PriorityTier;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class KadaneTraceGenerator implements TraceGenerator {

    private static final String CODE = """
            public static int maxSubarraySum(int[] arr) {
                int currentSum = arr[0];
                int bestSum = arr[0];
                for (int i = 1; i < arr.length; i++) {
                    currentSum = Math.max(arr[i], currentSum + arr[i]);
                    bestSum = Math.max(bestSum, currentSum);
                }
                return bestSum;
            }""";

    @Override
    public String slug() {
        return "kadane-algorithm";
    }

    @Override
    public String name() {
        return "Kadane's Algorithm";
    }

    @Override
    public AlgorithmCategory category() {
        return AlgorithmCategory.ARRAYS_TECHNIQUES;
    }

    @Override
    public int displayOrder() {
        return 4;
    }

    @Override
    public PriorityTier priorityTier() {
        return PriorityTier.P0;
    }

    @Override
    public String description() {
        return "Finds the maximum sum of any contiguous subarray in a single linear pass.";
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
        return Map.of("arrayInput", List.of(-2, 1, -3, 4, -1, 2, 1, -5, 4));
    }

    @Override
    public List<AlgorithmModuleService.TraceStep> generate(AlgorithmModuleService.TraceRequest request) {
        int[] arr = TraceInputSupport.extractArray(request, List.of(-2, 1, -3, 4, -1, 2, 1, -5, 4), maxInputSize());
        TraceBuilder builder = new TraceBuilder(CODE);

        int currentSum = arr[0];
        int bestSum = arr[0];
        int currentStart = 0;
        int bestStart = 0;
        int bestEnd = 0;

        builder.addStep(
                AlgorithmModuleService.TraceOperationType.HIGHLIGHT,
                3,
                TraceBuilder.arraySnapshot(arr, List.of(0), List.of(0), null),
                Map.of("currentSum", currentSum, "bestSum", bestSum, "bestStart", 0, "bestEnd", 0),
                "Initialize currentSum and bestSum with arr[0]=" + arr[0]);

        for (int i = 1; i < arr.length; i++) {
            builder.incrementComparisons();
            if (arr[i] > currentSum + arr[i]) {
                currentSum = arr[i];
                currentStart = i;
            } else {
                currentSum = currentSum + arr[i];
            }
            builder.addStep(
                    AlgorithmModuleService.TraceOperationType.ASSIGN,
                    5,
                    TraceBuilder.arraySnapshot(
                            arr,
                            TraceInputSupport.indexRange(currentStart, i),
                            TraceInputSupport.indexRange(bestStart, bestEnd),
                            i),
                    Map.of("i", i, "currentSum", currentSum, "bestSum", bestSum),
                    "Extend or restart subarray at index " + i + ": currentSum=" + currentSum);

            builder.incrementComparisons();
            if (currentSum > bestSum) {
                bestSum = currentSum;
                bestStart = currentStart;
                bestEnd = i;
                builder.addStep(
                        AlgorithmModuleService.TraceOperationType.HIGHLIGHT,
                        6,
                        TraceBuilder.arraySnapshot(
                                arr, List.of(i), TraceInputSupport.indexRange(bestStart, bestEnd), null),
                        Map.of("i", i, "bestSum", bestSum, "bestStart", bestStart, "bestEnd", bestEnd),
                        "New bestSum=" + bestSum + " over [" + bestStart + ".." + bestEnd + "]");
            }
        }

        builder.addStep(
                AlgorithmModuleService.TraceOperationType.DONE,
                8,
                TraceBuilder.arraySnapshot(arr, List.of(), TraceInputSupport.indexRange(bestStart, bestEnd), null),
                Map.of("bestSum", bestSum, "bestStart", bestStart, "bestEnd", bestEnd),
                "Kadane's Algorithm complete: max subarray sum = " + bestSum);
        return builder.build();
    }
}
