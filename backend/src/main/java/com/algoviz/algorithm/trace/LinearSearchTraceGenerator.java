package com.algoviz.algorithm.trace;

import com.algoviz.algorithm.api.AlgorithmModuleService;
import com.algoviz.algorithm.domain.AlgorithmCategory;
import com.algoviz.algorithm.domain.PriorityTier;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class LinearSearchTraceGenerator implements TraceGenerator {

    private static final String CODE = """
            public static int linearSearch(int[] arr, int target) {
                for (int i = 0; i < arr.length; i++) {
                    if (arr[i] == target) {
                        return i;
                    }
                }
                return -1;
            }""";

    @Override
    public String slug() {
        return "linear-search";
    }

    @Override
    public String name() {
        return "Linear Search";
    }

    @Override
    public AlgorithmCategory category() {
        return AlgorithmCategory.ARRAYS_TECHNIQUES;
    }

    @Override
    public int displayOrder() {
        return 1;
    }

    @Override
    public PriorityTier priorityTier() {
        return PriorityTier.P0;
    }

    @Override
    public String description() {
        return "Sequentially scans elements from left to right until the target key is found.";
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
        return Map.of("arrayInput", List.of(4, 9, 2, 7, 5), "targetValue", 7);
    }

    @Override
    public List<AlgorithmModuleService.TraceStep> generate(AlgorithmModuleService.TraceRequest request) {
        int[] arr = TraceInputSupport.extractArray(request, List.of(4, 9, 2, 7, 5), maxInputSize());
        int target = (request != null && request.targetValue() != null) ? request.targetValue() : 7;
        TraceBuilder builder = new TraceBuilder(CODE);

        for (int i = 0; i < arr.length; i++) {
            builder.incrementComparisons();
            builder.addStep(
                    AlgorithmModuleService.TraceOperationType.COMPARE,
                    3,
                    TraceBuilder.arraySnapshot(arr, List.of(i), List.of(), null),
                    Map.of("i", i, "target", target, "current", arr[i]),
                    "Check arr[" + i + "]=" + arr[i] + " == " + target);
            if (arr[i] == target) {
                builder.addStep(
                        AlgorithmModuleService.TraceOperationType.FOUND,
                        4,
                        TraceBuilder.arraySnapshot(arr, List.of(i), List.of(i), i),
                        Map.of("foundIndex", i, "target", target),
                        "Found target " + target + " at index " + i);
                builder.addStep(
                        AlgorithmModuleService.TraceOperationType.DONE,
                        4,
                        TraceBuilder.arraySnapshot(arr, List.of(), List.of(i), i),
                        Map.of("result", i),
                        "Linear Search complete");
                return builder.build();
            }
        }
        builder.addStep(
                AlgorithmModuleService.TraceOperationType.NOT_FOUND,
                7,
                TraceBuilder.arraySnapshot(arr, List.of(), List.of(), null),
                Map.of("result", -1, "target", target),
                "Target " + target + " not found");
        builder.addStep(
                AlgorithmModuleService.TraceOperationType.DONE,
                7,
                TraceBuilder.arraySnapshot(arr, List.of(), List.of(), null),
                Map.of("result", -1),
                "Linear Search complete");
        return builder.build();
    }
}
