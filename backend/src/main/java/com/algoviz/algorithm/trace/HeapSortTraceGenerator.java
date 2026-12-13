package com.algoviz.algorithm.trace;

import com.algoviz.algorithm.api.AlgorithmModuleService;
import com.algoviz.algorithm.domain.AlgorithmCategory;
import com.algoviz.algorithm.domain.PriorityTier;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class HeapSortTraceGenerator implements TraceGenerator {

    private static final String CODE = """
            public static void heapSort(int[] arr) {
                int n = arr.length;
                for (int i = n / 2 - 1; i >= 0; i--) {
                    heapify(arr, n, i);
                }
                for (int end = n - 1; end > 0; end--) {
                    int tmp = arr[0];
                    arr[0] = arr[end];
                    arr[end] = tmp;
                    heapify(arr, end, 0);
                }
            }

            private static void heapify(int[] arr, int n, int i) {
                int largest = i;
                int left = 2 * i + 1;
                int right = 2 * i + 2;
                if (left < n && arr[left] > arr[largest]) {
                    largest = left;
                }
                if (right < n && arr[right] > arr[largest]) {
                    largest = right;
                }
                if (largest != i) {
                    int tmp = arr[i];
                    arr[i] = arr[largest];
                    arr[largest] = tmp;
                    heapify(arr, n, largest);
                }
            }""";

    @Override
    public String slug() {
        return "heap-sort";
    }

    @Override
    public String name() {
        return "Heap Sort";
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
        return 6;
    }

    @Override
    public PriorityTier priorityTier() {
        return PriorityTier.P1;
    }

    @Override
    public String description() {
        return "Builds a max-heap in place and repeatedly extracts the maximum element to sort the array.";
    }

    @Override
    public String timeComplexity() {
        return "Best: O(n log n), Avg: O(n log n), Worst: O(n log n)";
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
        return Map.of("arrayInput", List.of(12, 11, 13, 5, 6, 7));
    }

    @Override
    public List<AlgorithmModuleService.TraceStep> generate(AlgorithmModuleService.TraceRequest request) {
        int[] arr = TraceInputSupport.extractArray(request, List.of(12, 11, 13, 5, 6, 7), maxInputSize());
        TraceBuilder builder = new TraceBuilder(CODE);
        List<Integer> sorted = new ArrayList<>();
        int n = arr.length;

        builder.addStep(
                AlgorithmModuleService.TraceOperationType.HIGHLIGHT,
                2,
                TraceBuilder.arraySnapshot(arr, List.of(), sorted, null),
                Map.of("n", n),
                "Build max-heap for n = " + n);

        for (int i = n / 2 - 1; i >= 0; i--) {
            heapify(arr, n, i, sorted, builder);
        }

        for (int end = n - 1; end > 0; end--) {
            int tmp = arr[0];
            arr[0] = arr[end];
            arr[end] = tmp;
            builder.incrementSwaps();
            sorted.add(end);
            builder.addStep(
                    AlgorithmModuleService.TraceOperationType.SWAP,
                    9,
                    TraceBuilder.arraySnapshot(arr, List.of(0, end), sorted, end),
                    Map.of("end", end, "extracted", arr[end]),
                    "Swap max root to sorted index " + end);
            heapify(arr, end, 0, sorted, builder);
        }

        builder.addStep(
                AlgorithmModuleService.TraceOperationType.DONE,
                12,
                TraceBuilder.arraySnapshot(arr, List.of(), TraceInputSupport.allIndices(n), null),
                Map.of("n", n),
                "Heap Sort complete");
        return builder.build();
    }

    private void heapify(int[] arr, int n, int i, List<Integer> sorted, TraceBuilder builder) {
        int largest = i;
        int left = 2 * i + 1;
        int right = 2 * i + 2;

        if (left < n) {
            builder.incrementComparisons();
            builder.addStep(
                    AlgorithmModuleService.TraceOperationType.COMPARE,
                    18,
                    TraceBuilder.arraySnapshot(arr, List.of(largest, left), sorted, i),
                    Map.of("i", i, "left", left, "largest", largest),
                    "Compare left child arr[" + left + "]=" + arr[left] + " with arr[" + largest + "]="
                            + arr[largest]);
            if (arr[left] > arr[largest]) {
                largest = left;
            }
        }
        if (right < n) {
            builder.incrementComparisons();
            builder.addStep(
                    AlgorithmModuleService.TraceOperationType.COMPARE,
                    21,
                    TraceBuilder.arraySnapshot(arr, List.of(largest, right), sorted, i),
                    Map.of("i", i, "right", right, "largest", largest),
                    "Compare right child arr[" + right + "]=" + arr[right] + " with arr[" + largest + "]="
                            + arr[largest]);
            if (arr[right] > arr[largest]) {
                largest = right;
            }
        }
        if (largest != i) {
            int tmp = arr[i];
            arr[i] = arr[largest];
            arr[largest] = tmp;
            builder.incrementSwaps();
            builder.addStep(
                    AlgorithmModuleService.TraceOperationType.SWAP,
                    27,
                    TraceBuilder.arraySnapshot(arr, List.of(i, largest), sorted, largest),
                    Map.of("i", i, "largest", largest),
                    "Sift down: swap indices " + i + " and " + largest);
            heapify(arr, n, largest, sorted, builder);
        }
    }
}
