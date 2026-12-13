package com.algoviz.algorithm.trace;

import com.algoviz.algorithm.api.AlgorithmModuleService;
import com.algoviz.algorithm.domain.AlgorithmCategory;
import com.algoviz.algorithm.domain.PriorityTier;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class InsertionSortTraceGenerator implements TraceGenerator {

    private static final String CODE = """
            public static void insertionSort(int[] arr) {
                for (int i = 1; i < arr.length; i++) {
                    int key = arr[i];
                    int j = i - 1;
                    while (j >= 0 && arr[j] > key) {
                        arr[j + 1] = arr[j];
                        j--;
                    }
                    arr[j + 1] = key;
                }
            }""";

    @Override
    public String slug() {
        return "insertion-sort";
    }

    @Override
    public String name() {
        return "Insertion Sort";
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
        return 3;
    }

    @Override
    public PriorityTier priorityTier() {
        return PriorityTier.P0;
    }

    @Override
    public String description() {
        return "Builds the sorted prefix one element at a time by shifting larger values right.";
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
        return Map.of("arrayInput", List.of(12, 11, 13, 5, 6));
    }

    @Override
    public List<AlgorithmModuleService.TraceStep> generate(AlgorithmModuleService.TraceRequest request) {
        int[] arr = TraceInputSupport.extractArray(request, List.of(12, 11, 13, 5, 6), maxInputSize());
        TraceBuilder builder = new TraceBuilder(CODE);
        List<Integer> sortedPrefix = new ArrayList<>();
        sortedPrefix.add(0);
        for (int i = 1; i < arr.length; i++) {
            int key = arr[i];
            int j = i - 1;
            builder.addStep(
                    AlgorithmModuleService.TraceOperationType.HIGHLIGHT,
                    3,
                    TraceBuilder.arraySnapshot(arr, List.of(i), sortedPrefix, i),
                    Map.of("i", i, "key", key, "j", j),
                    "Pick key = " + key + " at index " + i);
            while (j >= 0) {
                builder.incrementComparisons();
                builder.addStep(
                        AlgorithmModuleService.TraceOperationType.COMPARE,
                        5,
                        TraceBuilder.arraySnapshot(arr, List.of(j, j + 1), sortedPrefix, null),
                        Map.of("i", i, "j", j, "key", key),
                        "Compare arr[" + j + "]=" + arr[j] + " > key(" + key + ")");
                if (arr[j] > key) {
                    arr[j + 1] = arr[j];
                    builder.incrementSwaps();
                    builder.addStep(
                            AlgorithmModuleService.TraceOperationType.ASSIGN,
                            6,
                            TraceBuilder.arraySnapshot(arr, List.of(j, j + 1), sortedPrefix, null),
                            Map.of("i", i, "j", j, "key", key),
                            "Shift arr[" + j + "]=" + arr[j] + " right");
                    j--;
                } else {
                    break;
                }
            }
            arr[j + 1] = key;
            sortedPrefix.add(i);
            builder.addStep(
                    AlgorithmModuleService.TraceOperationType.ASSIGN,
                    9,
                    TraceBuilder.arraySnapshot(arr, List.of(j + 1), sortedPrefix, null),
                    Map.of("i", i, "insertedAt", j + 1, "key", key),
                    "Insert key=" + key + " at index " + (j + 1));
        }
        builder.addStep(
                AlgorithmModuleService.TraceOperationType.DONE,
                11,
                TraceBuilder.arraySnapshot(arr, List.of(), TraceInputSupport.allIndices(arr.length), null),
                Map.of("n", arr.length),
                "Insertion Sort complete");
        return builder.build();
    }
}
