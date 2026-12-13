package com.algoviz.algorithm.trace;

import com.algoviz.algorithm.api.AlgorithmModuleService;
import com.algoviz.algorithm.domain.AlgorithmCategory;
import com.algoviz.algorithm.domain.PriorityTier;
import com.algoviz.core.exception.ApiException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class CountingSortTraceGenerator implements TraceGenerator {

    private static final int MAX_VALUE_RANGE = 1000;

    private static final String CODE = """
            public static void countingSort(int[] arr) {
                if (arr.length <= 1) {
                    return;
                }
                int min = arr[0], max = arr[0];
                for (int v : arr) {
                    min = Math.min(min, v);
                    max = Math.max(max, v);
                }
                int range = max - min + 1;
                int[] count = new int[range];
                for (int v : arr) {
                    count[v - min]++;
                }
                for (int i = 1; i < range; i++) {
                    count[i] += count[i - 1];
                }
                int[] output = new int[arr.length];
                for (int i = arr.length - 1; i >= 0; i--) {
                    output[--count[arr[i] - min]] = arr[i];
                }
                System.arraycopy(output, 0, arr, 0, arr.length);
            }""";

    @Override
    public String slug() {
        return "counting-sort";
    }

    @Override
    public String name() {
        return "Counting Sort";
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
        return 7;
    }

    @Override
    public PriorityTier priorityTier() {
        return PriorityTier.P1;
    }

    @Override
    public String description() {
        return "Non-comparison stable sort that counts occurrences in a bounded integer range using prefix counts.";
    }

    @Override
    public String timeComplexity() {
        return "Best: O(n + k), Avg: O(n + k), Worst: O(n + k)";
    }

    @Override
    public String spaceComplexity() {
        return "O(n + k)";
    }

    @Override
    public String referenceJavaCode() {
        return CODE;
    }

    @Override
    public Map<String, Object> defaultInput() {
        return Map.of("arrayInput", List.of(4, 2, 2, 8, 3, 3, 1));
    }

    @Override
    public List<AlgorithmModuleService.TraceStep> generate(AlgorithmModuleService.TraceRequest request) {
        int[] arr = TraceInputSupport.extractArray(request, List.of(4, 2, 2, 8, 3, 3, 1), maxInputSize());
        TraceBuilder builder = new TraceBuilder(CODE);

        if (arr.length <= 1) {
            builder.addStep(
                    AlgorithmModuleService.TraceOperationType.DONE,
                    3,
                    TraceBuilder.arraySnapshot(arr, List.of(), TraceInputSupport.allIndices(arr.length), null),
                    Map.of("n", arr.length),
                    "Counting Sort complete");
            return builder.build();
        }

        int min = arr[0];
        int max = arr[0];
        for (int v : arr) {
            min = Math.min(min, v);
            max = Math.max(max, v);
        }
        long span = (long) max - (long) min;
        if (span > MAX_VALUE_RANGE) {
            throw ApiException.badRequest(
                    "INVALID_INPUT",
                    "Counting Sort value range (max - min = " + span + ") cannot exceed " + MAX_VALUE_RANGE);
        }

        int range = (int) span + 1;
        builder.addStep(
                AlgorithmModuleService.TraceOperationType.HIGHLIGHT,
                10,
                TraceBuilder.arraySnapshot(arr, List.of(), List.of(), null),
                Map.of("min", min, "max", max, "range", range),
                "Found value range [" + min + ".." + max + "] (size=" + range + ")");

        int[] count = new int[range];
        for (int i = 0; i < arr.length; i++) {
            int bucket = arr[i] - min;
            count[bucket]++;
            builder.addStep(
                    AlgorithmModuleService.TraceOperationType.HIGHLIGHT,
                    13,
                    TraceBuilder.arraySnapshot(arr, List.of(i), List.of(), null),
                    Map.of("i", i, "value", arr[i], "bucket", bucket, "bucketCount", count[bucket]),
                    "Count arr[" + i + "]=" + arr[i] + " at offset " + bucket);
        }

        for (int i = 1; i < range; i++) {
            count[i] += count[i - 1];
        }
        builder.addStep(
                AlgorithmModuleService.TraceOperationType.HIGHLIGHT,
                16,
                TraceBuilder.arraySnapshot(arr, List.of(), List.of(), null),
                Map.of("min", min, "max", max, "range", range),
                "Computed prefix sums across " + range + " count buckets");

        int[] output = new int[arr.length];
        for (int i = arr.length - 1; i >= 0; i--) {
            int pos = --count[arr[i] - min];
            output[pos] = arr[i];
            builder.addStep(
                    AlgorithmModuleService.TraceOperationType.HIGHLIGHT,
                    20,
                    TraceBuilder.arraySnapshot(arr, List.of(i), List.of(), null),
                    Map.of("sourceIndex", i, "value", arr[i], "targetIndex", pos),
                    "Place arr[" + i + "]=" + arr[i] + " at output[" + pos + "]");
        }

        List<Integer> sorted = new ArrayList<>();
        for (int i = 0; i < arr.length; i++) {
            arr[i] = output[i];
            sorted.add(i);
            builder.incrementSwaps();
            builder.addStep(
                    AlgorithmModuleService.TraceOperationType.ASSIGN,
                    22,
                    TraceBuilder.arraySnapshot(arr, List.of(i), sorted, null),
                    Map.of("i", i, "value", arr[i]),
                    "Write sorted value " + arr[i] + " to arr[" + i + "]");
        }

        builder.addStep(
                AlgorithmModuleService.TraceOperationType.DONE,
                23,
                TraceBuilder.arraySnapshot(arr, List.of(), TraceInputSupport.allIndices(arr.length), null),
                Map.of("n", arr.length),
                "Counting Sort complete");
        return builder.build();
    }
}
