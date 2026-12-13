package com.algoviz.algorithm.trace;

import com.algoviz.algorithm.api.AlgorithmModuleService;
import com.algoviz.algorithm.domain.AlgorithmCategory;
import com.algoviz.algorithm.domain.PriorityTier;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class TwoPointersTraceGenerator implements TraceGenerator {

    private static final String CODE = """
            public static int[] twoSumSorted(int[] arr, int target) {
                int left = 0, right = arr.length - 1;
                while (left < right) {
                    int sum = arr[left] + arr[right];
                    if (sum == target) {
                        return new int[] {left, right};
                    }
                    if (sum < target) {
                        left++;
                    } else {
                        right--;
                    }
                }
                return new int[] {-1, -1};
            }""";

    @Override
    public String slug() {
        return "two-pointers";
    }

    @Override
    public String name() {
        return "Two Pointers";
    }

    @Override
    public AlgorithmCategory category() {
        return AlgorithmCategory.ARRAYS_TECHNIQUES;
    }

    @Override
    public int displayOrder() {
        return 7;
    }

    @Override
    public PriorityTier priorityTier() {
        return PriorityTier.P0;
    }

    @Override
    public String description() {
        return "Uses converging left and right pointers on a sorted array to find a target pair sum in linear time.";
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
        return Map.of("arrayInput", List.of(1, 2, 4, 6, 8, 9, 14), "targetValue", 13);
    }

    @Override
    public List<AlgorithmModuleService.TraceStep> generate(AlgorithmModuleService.TraceRequest request) {
        int[] arr = TraceInputSupport.extractArray(request, List.of(1, 2, 4, 6, 8, 9, 14), maxInputSize());
        Arrays.sort(arr);
        int target = (request != null && request.targetValue() != null) ? request.targetValue() : 13;
        TraceBuilder builder = new TraceBuilder(CODE);

        int left = 0;
        int right = arr.length - 1;

        builder.addStep(
                AlgorithmModuleService.TraceOperationType.HIGHLIGHT,
                2,
                TraceBuilder.arraySnapshot(arr, List.of(left, right), List.of(), null),
                Map.of("left", left, "right", right, "target", target),
                "Initialize left=0, right=" + right + " for target=" + target);

        while (left < right) {
            int sum = arr[left] + arr[right];
            builder.incrementComparisons();
            builder.addStep(
                    AlgorithmModuleService.TraceOperationType.COMPARE,
                    4,
                    TraceBuilder.arraySnapshot(arr, List.of(left, right), List.of(), null),
                    Map.of("left", left, "right", right, "sum", sum, "target", target),
                    "arr[" + left + "](" + arr[left] + ") + arr[" + right + "](" + arr[right] + ") = " + sum);

            if (sum == target) {
                List<Integer> pair = List.of(left, right);
                builder.addStep(
                        AlgorithmModuleService.TraceOperationType.FOUND,
                        6,
                        TraceBuilder.arraySnapshot(arr, pair, pair, null),
                        Map.of("left", left, "right", right, "sum", sum, "target", target),
                        "Found target pair at indices " + left + " and " + right);
                builder.addStep(
                        AlgorithmModuleService.TraceOperationType.DONE,
                        6,
                        TraceBuilder.arraySnapshot(arr, List.of(), pair, null),
                        Map.of("left", left, "right", right, "found", true),
                        "Two Pointers complete");
                return builder.build();
            }

            if (sum < target) {
                left++;
                builder.addStep(
                        AlgorithmModuleService.TraceOperationType.HIGHLIGHT,
                        9,
                        TraceBuilder.arraySnapshot(arr, List.of(left, right), List.of(), null),
                        Map.of("left", left, "right", right, "target", target),
                        "sum < target; move left to " + left);
            } else {
                right--;
                builder.addStep(
                        AlgorithmModuleService.TraceOperationType.HIGHLIGHT,
                        11,
                        TraceBuilder.arraySnapshot(arr, List.of(left, right), List.of(), null),
                        Map.of("left", left, "right", right, "target", target),
                        "sum > target; move right to " + right);
            }
        }

        builder.addStep(
                AlgorithmModuleService.TraceOperationType.NOT_FOUND,
                14,
                TraceBuilder.arraySnapshot(arr, List.of(), List.of(), null),
                Map.of("left", -1, "right", -1, "target", target),
                "No pair sums to " + target);
        builder.addStep(
                AlgorithmModuleService.TraceOperationType.DONE,
                14,
                TraceBuilder.arraySnapshot(arr, List.of(), List.of(), null),
                Map.of("left", -1, "right", -1, "found", false),
                "Two Pointers complete");
        return builder.build();
    }
}
