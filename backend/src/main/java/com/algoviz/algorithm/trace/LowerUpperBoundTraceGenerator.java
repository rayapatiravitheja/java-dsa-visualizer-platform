package com.algoviz.algorithm.trace;

import com.algoviz.algorithm.api.AlgorithmModuleService;
import com.algoviz.algorithm.domain.AlgorithmCategory;
import com.algoviz.algorithm.domain.PriorityTier;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class LowerUpperBoundTraceGenerator implements TraceGenerator {

    private static final String CODE = """
            public static int lowerBound(int[] arr, int target) {
                int left = 0, right = arr.length;
                while (left < right) {
                    int mid = left + (right - left) / 2;
                    if (arr[mid] < target) {
                        left = mid + 1;
                    } else {
                        right = mid;
                    }
                }
                return left;
            }

            public static int upperBound(int[] arr, int target) {
                int left = 0, right = arr.length;
                while (left < right) {
                    int mid = left + (right - left) / 2;
                    if (arr[mid] <= target) {
                        left = mid + 1;
                    } else {
                        right = mid;
                    }
                }
                return left;
            }""";

    @Override
    public String slug() {
        return "lower-upper-bound";
    }

    @Override
    public String name() {
        return "Lower Bound / Upper Bound";
    }

    @Override
    public AlgorithmCategory category() {
        return AlgorithmCategory.ARRAYS_TECHNIQUES;
    }

    @Override
    public int displayOrder() {
        return 3;
    }

    @Override
    public PriorityTier priorityTier() {
        return PriorityTier.P0;
    }

    @Override
    public String description() {
        return "Finds the first index >= target (lower bound) and first index > target (upper bound) in a sorted array.";
    }

    @Override
    public String timeComplexity() {
        return "O(log n)";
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
        return Map.of("arrayInput", List.of(1, 2, 2, 2, 4, 7), "targetValue", 2);
    }

    @Override
    public List<AlgorithmModuleService.TraceStep> generate(AlgorithmModuleService.TraceRequest request) {
        int[] arr = TraceInputSupport.extractArray(request, List.of(1, 2, 2, 2, 4, 7), maxInputSize());
        Arrays.sort(arr);
        int target = (request != null && request.targetValue() != null) ? request.targetValue() : 2;
        TraceBuilder builder = new TraceBuilder(CODE);

        int lb = findBound(arr, target, false, builder);
        int ub = findBound(arr, target, true, builder);

        List<Integer> rangeIndices = TraceInputSupport.indexRange(lb, ub - 1);

        if (!rangeIndices.isEmpty()) {
            builder.addStep(
                    AlgorithmModuleService.TraceOperationType.FOUND,
                    11,
                    TraceBuilder.arraySnapshot(arr, rangeIndices, rangeIndices, lb),
                    Map.of("lowerBound", lb, "upperBound", ub, "target", target),
                    "Target " + target + " spans indices [" + lb + ", " + ub + ")");
        } else {
            builder.addStep(
                    AlgorithmModuleService.TraceOperationType.NOT_FOUND,
                    11,
                    TraceBuilder.arraySnapshot(arr, List.of(), List.of(), null),
                    Map.of("lowerBound", lb, "upperBound", ub, "target", target),
                    "Target " + target + " not present; insertion point is " + lb);
        }

        builder.addStep(
                AlgorithmModuleService.TraceOperationType.DONE,
                24,
                TraceBuilder.arraySnapshot(arr, List.of(), rangeIndices, !rangeIndices.isEmpty() ? lb : null),
                Map.of("lowerBound", lb, "upperBound", ub, "target", target),
                "Lower/Upper Bound complete");
        return builder.build();
    }

    private int findBound(int[] arr, int target, boolean upper, TraceBuilder builder) {
        int lineOffset = upper ? 13 : 0;
        String label = upper ? "upperBound" : "lowerBound";
        int left = 0;
        int right = arr.length;

        builder.addStep(
                AlgorithmModuleService.TraceOperationType.HIGHLIGHT,
                2 + lineOffset,
                TraceBuilder.arraySnapshot(arr, List.of(), List.of(), null),
                Map.of("phase", label, "left", left, "right", right, "target", target),
                "Start " + label + " with left=0, right=" + right);

        while (left < right) {
            int mid = left + (right - left) / 2;
            builder.incrementComparisons();
            boolean moveLeft = upper ? arr[mid] <= target : arr[mid] < target;
            String cmpOp = upper ? "<=" : "<";
            builder.addStep(
                    AlgorithmModuleService.TraceOperationType.COMPARE,
                    5 + lineOffset,
                    TraceBuilder.arraySnapshot(arr, List.of(left, mid, Math.min(right, arr.length - 1)), List.of(), mid),
                    Map.of("phase", label, "left", left, "mid", mid, "right", right, "target", target),
                    label + ": compare arr[" + mid + "]=" + arr[mid] + " " + cmpOp + " " + target);
            if (moveLeft) {
                left = mid + 1;
                builder.addStep(
                        AlgorithmModuleService.TraceOperationType.HIGHLIGHT,
                        6 + lineOffset,
                        TraceBuilder.arraySnapshot(arr, List.of(mid), List.of(), null),
                        Map.of("phase", label, "left", left, "right", right),
                        label + ": advance left to " + left);
            } else {
                right = mid;
                builder.addStep(
                        AlgorithmModuleService.TraceOperationType.HIGHLIGHT,
                        8 + lineOffset,
                        TraceBuilder.arraySnapshot(arr, List.of(mid), List.of(), null),
                        Map.of("phase", label, "left", left, "right", right),
                        label + ": shrink right to " + right);
            }
        }
        return left;
    }
}
