package com.algoviz.algorithm.trace;

import com.algoviz.algorithm.api.AlgorithmModuleService;
import com.algoviz.algorithm.domain.AlgorithmCategory;
import com.algoviz.algorithm.domain.PriorityTier;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class ShellSortTraceGenerator implements TraceGenerator {

    private static final String CODE = """
            public static void shellSort(int[] arr) {
                int n = arr.length;
                for (int gap = n / 2; gap > 0; gap /= 2) {
                    for (int i = gap; i < n; i++) {
                        int temp = arr[i];
                        int j = i;
                        while (j >= gap && arr[j - gap] > temp) {
                            arr[j] = arr[j - gap];
                            j -= gap;
                        }
                        arr[j] = temp;
                    }
                }
            }""";

    @Override
    public String slug() {
        return "shell-sort";
    }

    @Override
    public String name() {
        return "Shell Sort";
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
        return 10;
    }

    @Override
    public PriorityTier priorityTier() {
        return PriorityTier.P2;
    }

    @Override
    public String description() {
        return "Generalizes insertion sort by comparing gapped elements across shrinking gap sequences.";
    }

    @Override
    public String timeComplexity() {
        return "Best: O(n log n), Avg: O(n^1.3), Worst: O(n^2)";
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
        return Map.of("arrayInput", List.of(23, 12, 1, 8, 34, 54, 2, 3));
    }

    @Override
    public List<AlgorithmModuleService.TraceStep> generate(AlgorithmModuleService.TraceRequest request) {
        int[] arr = TraceInputSupport.extractArray(request, List.of(23, 12, 1, 8, 34, 54, 2, 3), maxInputSize());
        TraceBuilder builder = new TraceBuilder(CODE);
        int n = arr.length;

        builder.addStep(
                AlgorithmModuleService.TraceOperationType.HIGHLIGHT,
                2,
                TraceBuilder.arraySnapshot(arr, List.of(), List.of(), null),
                Map.of("n", n),
                "Initialize Shell Sort for n = " + n);

        for (int gap = n / 2; gap > 0; gap /= 2) {
            builder.addStep(
                    AlgorithmModuleService.TraceOperationType.HIGHLIGHT,
                    3,
                    TraceBuilder.arraySnapshot(arr, List.of(), List.of(), null),
                    Map.of("gap", gap),
                    "Start gapped insertion pass with gap = " + gap);
            for (int i = gap; i < n; i++) {
                int temp = arr[i];
                int j = i;
                builder.addStep(
                        AlgorithmModuleService.TraceOperationType.HIGHLIGHT,
                        5,
                        TraceBuilder.arraySnapshot(arr, List.of(i), List.of(), i),
                        Map.of("gap", gap, "i", i, "temp", temp),
                        "Pick temp = arr[" + i + "] = " + temp);
                while (j >= gap) {
                    builder.incrementComparisons();
                    builder.addStep(
                            AlgorithmModuleService.TraceOperationType.COMPARE,
                            7,
                            TraceBuilder.arraySnapshot(arr, List.of(j - gap, j), List.of(), null),
                            Map.of("gap", gap, "j", j, "temp", temp),
                            "Compare arr[" + (j - gap) + "]=" + arr[j - gap] + " > temp(" + temp + ")");
                    if (arr[j - gap] > temp) {
                        arr[j] = arr[j - gap];
                        builder.incrementSwaps();
                        builder.addStep(
                                AlgorithmModuleService.TraceOperationType.ASSIGN,
                                8,
                                TraceBuilder.arraySnapshot(arr, List.of(j - gap, j), List.of(), null),
                                Map.of("gap", gap, "j", j, "shifted", arr[j]),
                                "Shift arr[" + (j - gap) + "]=" + arr[j] + " to index " + j);
                        j -= gap;
                    } else {
                        break;
                    }
                }
                arr[j] = temp;
                builder.addStep(
                        AlgorithmModuleService.TraceOperationType.ASSIGN,
                        11,
                        TraceBuilder.arraySnapshot(arr, List.of(j), List.of(), null),
                        Map.of("gap", gap, "insertedAt", j, "temp", temp),
                        "Place temp=" + temp + " at index " + j);
            }
        }

        builder.addStep(
                AlgorithmModuleService.TraceOperationType.DONE,
                14,
                TraceBuilder.arraySnapshot(arr, List.of(), TraceInputSupport.allIndices(n), null),
                Map.of("n", n),
                "Shell Sort complete");
        return builder.build();
    }
}
