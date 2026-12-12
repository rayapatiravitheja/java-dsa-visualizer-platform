package com.algoviz.algorithm.trace;

import com.algoviz.algorithm.api.AlgorithmModuleService;
import com.algoviz.algorithm.domain.AlgorithmCategory;
import com.algoviz.algorithm.domain.PriorityTier;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class BinarySearchTraceGenerator implements TraceGenerator {

    private static final String CODE = """
            public static int binarySearch(int[] arr, int target) {
                int left = 0, right = arr.length - 1;
                while (left <= right) {
                    int mid = left + (right - left) / 2;
                    if (arr[mid] == target) return mid;
                    if (arr[mid] < target) left = mid + 1;
                    else right = mid - 1;
                }
                return -1;
            }""";

    @Override
    public String slug() {
        return "binary-search";
    }

    @Override
    public String name() {
        return "Binary Search";
    }

    @Override
    public AlgorithmCategory category() {
        return AlgorithmCategory.ARRAYS_TECHNIQUES;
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
        return "Halves the sorted search interval repeatedly in logarithmic time.";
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
        return Map.of("arrayInput", List.of(2, 5, 8, 12, 16, 23, 38), "targetValue", 16);
    }

    @Override
    public List<AlgorithmModuleService.TraceStep> generate(AlgorithmModuleService.TraceRequest request) {
        int[] arr = TraceInputSupport.extractArray(request, List.of(2, 5, 8, 12, 16, 23, 38), maxInputSize());
        Arrays.sort(arr);
        int target = (request != null && request.targetValue() != null) ? request.targetValue() : 16;
        TraceBuilder builder = new TraceBuilder(CODE);

        int left = 0;
        int right = arr.length - 1;
        while (left <= right) {
            int mid = left + (right - left) / 2;
            builder.incrementComparisons();
            builder.addStep(
                    AlgorithmModuleService.TraceOperationType.COMPARE,
                    5,
                    TraceBuilder.arraySnapshot(arr, List.of(left, mid, right), List.of(), mid),
                    Map.of("left", left, "mid", mid, "right", right, "target", target),
                    "Check mid=" + mid + " (arr[mid]=" + arr[mid] + ") against target=" + target);
            if (arr[mid] == target) {
                builder.addStep(
                        AlgorithmModuleService.TraceOperationType.FOUND,
                        5,
                        TraceBuilder.arraySnapshot(arr, List.of(mid), List.of(mid), mid),
                        Map.of("foundIndex", mid, "target", target),
                        "Target " + target + " found at index " + mid);
                builder.addStep(
                        AlgorithmModuleService.TraceOperationType.DONE,
                        5,
                        TraceBuilder.arraySnapshot(arr, List.of(), List.of(mid), mid),
                        Map.of("result", mid),
                        "Binary Search complete");
                return builder.build();
            }
            if (arr[mid] < target) {
                left = mid + 1;
                builder.addStep(
                        AlgorithmModuleService.TraceOperationType.HIGHLIGHT,
                        6,
                        TraceBuilder.arraySnapshot(arr, List.of(left, right), List.of(), null),
                        Map.of("left", left, "right", right, "target", target),
                        "arr[mid] < target; move left to " + left);
            } else {
                right = mid - 1;
                builder.addStep(
                        AlgorithmModuleService.TraceOperationType.HIGHLIGHT,
                        7,
                        TraceBuilder.arraySnapshot(arr, List.of(left, right), List.of(), null),
                        Map.of("left", left, "right", right, "target", target),
                        "arr[mid] > target; move right to " + right);
            }
        }
        builder.addStep(
                AlgorithmModuleService.TraceOperationType.NOT_FOUND,
                9,
                TraceBuilder.arraySnapshot(arr, List.of(), List.of(), null),
                Map.of("result", -1, "target", target),
                "Target " + target + " not found");
        builder.addStep(
                AlgorithmModuleService.TraceOperationType.DONE,
                9,
                TraceBuilder.arraySnapshot(arr, List.of(), List.of(), null),
                Map.of("result", -1),
                "Binary Search complete");
        return builder.build();
    }
}
