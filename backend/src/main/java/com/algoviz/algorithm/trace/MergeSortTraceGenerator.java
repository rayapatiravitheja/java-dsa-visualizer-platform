package com.algoviz.algorithm.trace;

import com.algoviz.algorithm.api.AlgorithmModuleService;
import com.algoviz.algorithm.domain.AlgorithmCategory;
import com.algoviz.algorithm.domain.PriorityTier;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class MergeSortTraceGenerator implements TraceGenerator {

    private static final String CODE = """
            public static void mergeSort(int[] arr, int l, int r) {
                if (l >= r) return;
                int mid = l + (r - l) / 2;
                mergeSort(arr, l, mid);
                mergeSort(arr, mid + 1, r);
                merge(arr, l, mid, r);
            }
            private static void merge(int[] arr, int l, int m, int r) {
                int[] temp = new int[r - l + 1];
                int i = l, j = m + 1, k = 0;
                while (i <= m && j <= r) {
                    if (arr[i] <= arr[j]) temp[k++] = arr[i++];
                    else temp[k++] = arr[j++];
                }
                while (i <= m) temp[k++] = arr[i++];
                while (j <= r) temp[k++] = arr[j++];
                System.arraycopy(temp, 0, arr, l, temp.length);
            }""";

    @Override
    public String slug() {
        return "merge-sort";
    }

    @Override
    public String name() {
        return "Merge Sort";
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
        return 4;
    }

    @Override
    public PriorityTier priorityTier() {
        return PriorityTier.P0;
    }

    @Override
    public String description() {
        return "Divide-and-conquer stable sort that splits recursively and merges sorted halves.";
    }

    @Override
    public String timeComplexity() {
        return "Best: O(n log n), Avg: O(n log n), Worst: O(n log n)";
    }

    @Override
    public String spaceComplexity() {
        return "O(n)";
    }

    @Override
    public String referenceJavaCode() {
        return CODE;
    }

    @Override
    public Map<String, Object> defaultInput() {
        return Map.of("arrayInput", List.of(38, 27, 43, 3, 9, 82, 10));
    }

    @Override
    public List<AlgorithmModuleService.TraceStep> generate(AlgorithmModuleService.TraceRequest request) {
        int[] arr = TraceInputSupport.extractArray(request, List.of(38, 27, 43, 3, 9, 82, 10), maxInputSize());
        TraceBuilder builder = new TraceBuilder(CODE);
        mergeSort(arr, 0, arr.length - 1, builder);
        builder.addStep(
                AlgorithmModuleService.TraceOperationType.DONE,
                7,
                TraceBuilder.arraySnapshot(arr, List.of(), TraceInputSupport.allIndices(arr.length), null),
                Map.of("n", arr.length),
                "Merge Sort complete");
        return builder.build();
    }

    private void mergeSort(int[] arr, int l, int r, TraceBuilder builder) {
        if (l >= r) {
            return;
        }
        int mid = l + (r - l) / 2;
        builder.addStep(
                AlgorithmModuleService.TraceOperationType.HIGHLIGHT,
                3,
                TraceBuilder.arraySnapshot(arr, List.of(l, mid, r), List.of(), mid),
                Map.of("l", l, "mid", mid, "r", r),
                "Divide subarray [" + l + ".." + r + "] at mid=" + mid);
        mergeSort(arr, l, mid, builder);
        mergeSort(arr, mid + 1, r, builder);
        merge(arr, l, mid, r, builder);
    }

    private void merge(int[] arr, int l, int m, int r, TraceBuilder builder) {
        int[] temp = new int[r - l + 1];
        int i = l;
        int j = m + 1;
        int k = 0;
        while (i <= m && j <= r) {
            builder.incrementComparisons();
            builder.addStep(
                    AlgorithmModuleService.TraceOperationType.COMPARE,
                    12,
                    TraceBuilder.arraySnapshot(arr, List.of(i, j), List.of(), null),
                    Map.of("l", l, "m", m, "r", r, "i", i, "j", j),
                    "Compare arr[" + i + "]=" + arr[i] + " and arr[" + j + "]=" + arr[j]);
            if (arr[i] <= arr[j]) {
                temp[k++] = arr[i++];
            } else {
                temp[k++] = arr[j++];
            }
        }
        while (i <= m) {
            temp[k++] = arr[i++];
        }
        while (j <= r) {
            temp[k++] = arr[j++];
        }
        System.arraycopy(temp, 0, arr, l, temp.length);
        builder.incrementSwaps();
        builder.addStep(
                AlgorithmModuleService.TraceOperationType.ASSIGN,
                17,
                TraceBuilder.arraySnapshot(arr, List.of(l, r), List.of(), null),
                Map.of("l", l, "r", r),
                "Merged sorted range [" + l + ".." + r + "]");
    }
}
