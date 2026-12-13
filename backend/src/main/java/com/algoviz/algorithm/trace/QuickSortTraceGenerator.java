package com.algoviz.algorithm.trace;

import com.algoviz.algorithm.api.AlgorithmModuleService;
import com.algoviz.algorithm.domain.AlgorithmCategory;
import com.algoviz.algorithm.domain.PriorityTier;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class QuickSortTraceGenerator implements TraceGenerator {

    private static final String CODE = """
            public static void quickSort(int[] arr, int low, int high) {
                if (low >= high) return;
                int p = partition(arr, low, high);
                quickSort(arr, low, p - 1);
                quickSort(arr, p + 1, high);
            }
            private static int partition(int[] arr, int low, int high) {
                int pivot = arr[high];
                int i = low - 1;
                for (int j = low; j < high; j++) {
                    if (arr[j] <= pivot) {
                        i++;
                        swap(arr, i, j);
                    }
                }
                swap(arr, i + 1, high);
                return i + 1;
            }""";

    @Override
    public String slug() {
        return "quick-sort";
    }

    @Override
    public String name() {
        return "Quick Sort";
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
        return 5;
    }

    @Override
    public PriorityTier priorityTier() {
        return PriorityTier.P0;
    }

    @Override
    public String description() {
        return "In-place divide-and-conquer sort partitioning elements around a chosen pivot.";
    }

    @Override
    public String timeComplexity() {
        return "Best: O(n log n), Avg: O(n log n), Worst: O(n^2)";
    }

    @Override
    public String spaceComplexity() {
        return "O(log n)";
    }

    @Override
    public String referenceJavaCode() {
        return CODE;
    }

    @Override
    public Map<String, Object> defaultInput() {
        return Map.of("arrayInput", List.of(10, 7, 8, 9, 1, 5));
    }

    @Override
    public List<AlgorithmModuleService.TraceStep> generate(AlgorithmModuleService.TraceRequest request) {
        int[] arr = TraceInputSupport.extractArray(request, List.of(10, 7, 8, 9, 1, 5), maxInputSize());
        TraceBuilder builder = new TraceBuilder(CODE);
        List<Integer> fixed = new ArrayList<>();
        quickSort(arr, 0, arr.length - 1, fixed, builder);
        builder.addStep(
                AlgorithmModuleService.TraceOperationType.DONE,
                5,
                TraceBuilder.arraySnapshot(arr, List.of(), TraceInputSupport.allIndices(arr.length), null),
                Map.of("n", arr.length),
                "Quick Sort complete");
        return builder.build();
    }

    private void quickSort(int[] arr, int low, int high, List<Integer> fixed, TraceBuilder builder) {
        if (low >= high) {
            if (low == high && !fixed.contains(low)) {
                fixed.add(low);
            }
            return;
        }
        int p = partition(arr, low, high, fixed, builder);
        fixed.add(p);
        quickSort(arr, low, p - 1, fixed, builder);
        quickSort(arr, p + 1, high, fixed, builder);
    }

    private int partition(int[] arr, int low, int high, List<Integer> fixed, TraceBuilder builder) {
        int pivot = arr[high];
        int i = low - 1;
        builder.addStep(
                AlgorithmModuleService.TraceOperationType.HIGHLIGHT,
                8,
                TraceBuilder.arraySnapshot(arr, List.of(high), fixed, high),
                Map.of("low", low, "high", high, "pivot", pivot),
                "Choose pivot arr[" + high + "]=" + pivot);
        for (int j = low; j < high; j++) {
            builder.incrementComparisons();
            builder.addStep(
                    AlgorithmModuleService.TraceOperationType.COMPARE,
                    11,
                    TraceBuilder.arraySnapshot(arr, List.of(j, high), fixed, high),
                    Map.of("i", i, "j", j, "pivot", pivot),
                    "Compare arr[" + j + "]=" + arr[j] + " <= pivot(" + pivot + ")");
            if (arr[j] <= pivot) {
                i++;
                if (i != j) {
                    int tmp = arr[i];
                    arr[i] = arr[j];
                    arr[j] = tmp;
                    builder.incrementSwaps();
                    builder.addStep(
                            AlgorithmModuleService.TraceOperationType.SWAP,
                            13,
                            TraceBuilder.arraySnapshot(arr, List.of(i, j), fixed, high),
                            Map.of("i", i, "j", j, "pivot", pivot),
                            "Swap arr[" + i + "] and arr[" + j + "]");
                }
            }
        }
        if (i + 1 != high) {
            int tmp = arr[i + 1];
            arr[i + 1] = arr[high];
            arr[high] = tmp;
            builder.incrementSwaps();
            builder.addStep(
                    AlgorithmModuleService.TraceOperationType.SWAP,
                    16,
                    TraceBuilder.arraySnapshot(arr, List.of(i + 1, high), fixed, i + 1),
                    Map.of("pivotIndex", i + 1, "pivot", pivot),
                    "Place pivot at index " + (i + 1));
        }
        return i + 1;
    }
}
