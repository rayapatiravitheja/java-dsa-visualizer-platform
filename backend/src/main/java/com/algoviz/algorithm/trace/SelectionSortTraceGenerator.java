package com.algoviz.algorithm.trace;

import com.algoviz.algorithm.api.AlgorithmModuleService;
import com.algoviz.algorithm.domain.AlgorithmCategory;
import com.algoviz.algorithm.domain.PriorityTier;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class SelectionSortTraceGenerator implements TraceGenerator {

    private static final String CODE = """
            public static void selectionSort(int[] arr) {
                int n = arr.length;
                for (int i = 0; i < n - 1; i++) {
                    int minIdx = i;
                    for (int j = i + 1; j < n; j++) {
                        if (arr[j] < arr[minIdx]) {
                            minIdx = j;
                        }
                    }
                    int temp = arr[minIdx];
                    arr[minIdx] = arr[i];
                    arr[i] = temp;
                }
            }""";

    @Override
    public String slug() {
        return "selection-sort";
    }

    @Override
    public String name() {
        return "Selection Sort";
    }

    @Override
    public AlgorithmCategory category() {
        return AlgorithmCategory.SORTING;
    }

    @Override
    public Boolean stable() {
        return false;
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
        return "Repeatedly selects the minimum unsorted element and places it at the front.";
    }

    @Override
    public String timeComplexity() {
        return "Best: O(n^2), Avg: O(n^2), Worst: O(n^2)";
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
        return Map.of("arrayInput", List.of(64, 25, 12, 22, 11));
    }

    @Override
    public List<AlgorithmModuleService.TraceStep> generate(AlgorithmModuleService.TraceRequest request) {
        int[] arr = TraceInputSupport.extractArray(request, List.of(64, 25, 12, 22, 11), maxInputSize());
        TraceBuilder builder = new TraceBuilder(CODE);
        List<Integer> sorted = new ArrayList<>();
        int n = arr.length;
        for (int i = 0; i < n - 1; i++) {
            int minIdx = i;
            builder.addStep(
                    AlgorithmModuleService.TraceOperationType.HIGHLIGHT,
                    4,
                    TraceBuilder.arraySnapshot(arr, List.of(i), sorted, minIdx),
                    Map.of("i", i, "minIdx", minIdx),
                    "Assume minimum at index " + i);
            for (int j = i + 1; j < n; j++) {
                builder.incrementComparisons();
                builder.addStep(
                        AlgorithmModuleService.TraceOperationType.COMPARE,
                        6,
                        TraceBuilder.arraySnapshot(arr, List.of(j, minIdx), sorted, minIdx),
                        Map.of("i", i, "j", j, "minIdx", minIdx),
                        "Compare arr[" + j + "]=" + arr[j] + " with current min arr[" + minIdx + "]=" + arr[minIdx]);
                if (arr[j] < arr[minIdx]) {
                    minIdx = j;
                    builder.addStep(
                            AlgorithmModuleService.TraceOperationType.ASSIGN,
                            7,
                            TraceBuilder.arraySnapshot(arr, List.of(minIdx), sorted, minIdx),
                            Map.of("i", i, "j", j, "minIdx", minIdx),
                            "Update minIdx to " + minIdx);
                }
            }
            if (minIdx != i) {
                int tmp = arr[minIdx];
                arr[minIdx] = arr[i];
                arr[i] = tmp;
                builder.incrementSwaps();
                builder.addStep(
                        AlgorithmModuleService.TraceOperationType.SWAP,
                        11,
                        TraceBuilder.arraySnapshot(arr, List.of(i, minIdx), sorted, null),
                        Map.of("i", i, "minIdx", minIdx),
                        "Swap arr[" + i + "] and arr[" + minIdx + "]");
            }
            sorted.add(i);
        }
        builder.addStep(
                AlgorithmModuleService.TraceOperationType.DONE,
                14,
                TraceBuilder.arraySnapshot(arr, List.of(), TraceInputSupport.allIndices(n), null),
                Map.of("n", n),
                "Selection Sort complete");
        return builder.build();
    }
}
