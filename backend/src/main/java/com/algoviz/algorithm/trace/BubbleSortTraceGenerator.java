package com.algoviz.algorithm.trace;

import com.algoviz.algorithm.api.AlgorithmModuleService;
import com.algoviz.algorithm.domain.AlgorithmCategory;
import com.algoviz.algorithm.domain.PriorityTier;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class BubbleSortTraceGenerator implements TraceGenerator {

    public static final String CODE = """
            public static void bubbleSort(int[] arr) {
                int n = arr.length;
                for (int i = 0; i < n - 1; i++) {
                    boolean swapped = false;
                    for (int j = 0; j < n - 1 - i; j++) {
                        if (arr[j] > arr[j + 1]) {
                            int temp = arr[j];
                            arr[j] = arr[j + 1];
                            arr[j + 1] = temp;
                            swapped = true;
                        }
                    }
                    if (!swapped) break;
                }
            }""";

    @Override
    public String slug() {
        return "bubble-sort";
    }

    @Override
    public String name() {
        return "Bubble Sort";
    }

    @Override
    public AlgorithmCategory category() {
        return AlgorithmCategory.SORTING;
    }

    @Override
    public Boolean stable() {
        return true;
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
        return "Repeatedly compares adjacent pairs and swaps out-of-order elements until sorted.";
    }

    @Override
    public String timeComplexity() {
        return "Best: O(n), Avg: O(n^2), Worst: O(n^2)";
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
        return Map.of("arrayInput", List.of(5, 1, 4, 2, 8));
    }

    @Override
    public List<AlgorithmModuleService.TraceStep> generate(AlgorithmModuleService.TraceRequest request) {
        int[] arr = TraceInputSupport.extractArray(request, List.of(5, 1, 4, 2, 8), maxInputSize());
        TraceBuilder builder = new TraceBuilder(CODE);
        List<Integer> sorted = new ArrayList<>();
        int n = arr.length;

        builder.addStep(
                AlgorithmModuleService.TraceOperationType.HIGHLIGHT,
                2,
                TraceBuilder.arraySnapshot(arr, List.of(), sorted, null),
                Map.of("n", n),
                "Initialize array length n = " + n);

        for (int i = 0; i < n - 1; i++) {
            boolean swapped = false;
            builder.addStep(
                    AlgorithmModuleService.TraceOperationType.HIGHLIGHT,
                    4,
                    TraceBuilder.arraySnapshot(arr, List.of(), sorted, null),
                    Map.of("i", i, "swapped", false),
                    "Start pass " + (i + 1));
            for (int j = 0; j < n - 1 - i; j++) {
                builder.incrementComparisons();
                builder.addStep(
                        AlgorithmModuleService.TraceOperationType.COMPARE,
                        6,
                        TraceBuilder.arraySnapshot(arr, List.of(j, j + 1), sorted, null),
                        Map.of("i", i, "j", j, "left", arr[j], "right", arr[j + 1]),
                        "Compare arr[" + j + "]=" + arr[j] + " and arr[" + (j + 1) + "]=" + arr[j + 1]);
                if (arr[j] > arr[j + 1]) {
                    int temp = arr[j];
                    arr[j] = arr[j + 1];
                    arr[j + 1] = temp;
                    swapped = true;
                    builder.incrementSwaps();
                    builder.addStep(
                            AlgorithmModuleService.TraceOperationType.SWAP,
                            8,
                            TraceBuilder.arraySnapshot(arr, List.of(j, j + 1), sorted, null),
                            Map.of("i", i, "j", j, "swapped", true),
                            "Swap indices " + j + " and " + (j + 1));
                }
            }
            sorted.add(n - 1 - i);
            if (!swapped) {
                for (int k = 0; k < n - 1 - i; k++) {
                    if (!sorted.contains(k)) {
                        sorted.add(k);
                    }
                }
                builder.addStep(
                        AlgorithmModuleService.TraceOperationType.HIGHLIGHT,
                        13,
                        TraceBuilder.arraySnapshot(arr, List.of(), sorted, null),
                        Map.of("i", i, "swapped", false),
                        "No swaps in pass; array is already sorted");
                break;
            }
        }
        List<Integer> allSorted = new ArrayList<>();
        for (int idx = 0; idx < n; idx++) {
            allSorted.add(idx);
        }
        builder.addStep(
                AlgorithmModuleService.TraceOperationType.DONE,
                15,
                TraceBuilder.arraySnapshot(arr, List.of(), allSorted, null),
                Map.of("n", n),
                "Bubble Sort complete");
        return builder.build();
    }
}
