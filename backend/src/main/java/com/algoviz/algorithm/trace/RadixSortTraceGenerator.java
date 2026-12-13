package com.algoviz.algorithm.trace;

import com.algoviz.algorithm.api.AlgorithmModuleService;
import com.algoviz.algorithm.domain.AlgorithmCategory;
import com.algoviz.algorithm.domain.PriorityTier;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class RadixSortTraceGenerator implements TraceGenerator {

    private static final String CODE = """
            public static void radixSort(int[] arr) {
                if (arr.length <= 1) return;
                int negCount = 0;
                for (int v : arr) if (v < 0) negCount++;
                int[] negatives = new int[negCount];
                int[] nonNegatives = new int[arr.length - negCount];
                int ni = 0, pi = 0;
                for (int v : arr) {
                    if (v < 0) negatives[ni++] = -v;
                    else nonNegatives[pi++] = v;
                }
                radixPassNonNegative(negatives);
                radixPassNonNegative(nonNegatives);
                for (int i = 0; i < negatives.length; i++) {
                    arr[i] = -negatives[negatives.length - 1 - i];
                }
                System.arraycopy(nonNegatives, 0, arr, negatives.length, nonNegatives.length);
            }

            private static void radixPassNonNegative(int[] arr) {
                if (arr.length <= 1) return;
                int max = 0;
                for (int v : arr) max = Math.max(max, v);
                for (long exp = 1; max / exp > 0; exp *= 10) {
                    int[] output = new int[arr.length];
                    int[] count = new int[10];
                    for (int v : arr) count[(int) ((v / exp) % 10)]++;
                    for (int i = 1; i < 10; i++) count[i] += count[i - 1];
                    for (int i = arr.length - 1; i >= 0; i--) {
                        int digit = (int) ((arr[i] / exp) % 10);
                        output[--count[digit]] = arr[i];
                    }
                    System.arraycopy(output, 0, arr, 0, arr.length);
                }
            }""";

    @Override
    public String slug() {
        return "radix-sort";
    }

    @Override
    public String name() {
        return "Radix Sort";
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
        return 8;
    }

    @Override
    public PriorityTier priorityTier() {
        return PriorityTier.P1;
    }

    @Override
    public String description() {
        return "Sorts integers digit-by-digit from least significant to most significant using stable counting buckets.";
    }

    @Override
    public String timeComplexity() {
        return "Best: O(d(n + k)), Avg: O(d(n + k)), Worst: O(d(n + k))";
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
        return Map.of("arrayInput", List.of(170, 45, 75, 90, 802, 24, 2, 66));
    }

    @Override
    public List<AlgorithmModuleService.TraceStep> generate(AlgorithmModuleService.TraceRequest request) {
        int[] arr = TraceInputSupport.extractArray(
                request, List.of(170, 45, 75, 90, 802, 24, 2, 66), maxInputSize());
        TraceBuilder builder = new TraceBuilder(CODE);

        if (arr.length <= 1) {
            builder.addStep(
                    AlgorithmModuleService.TraceOperationType.DONE,
                    2,
                    TraceBuilder.arraySnapshot(arr, List.of(), TraceInputSupport.allIndices(arr.length), null),
                    Map.of("n", arr.length),
                    "Radix Sort complete");
            return builder.build();
        }

        List<Integer> negativeValues = new ArrayList<>();
        List<Integer> nonNegativeValues = new ArrayList<>();
        for (int v : arr) {
            if (v < 0) {
                negativeValues.add(v);
            } else {
                nonNegativeValues.add(v);
            }
        }

        long[] negMagnitudes = new long[negativeValues.size()];
        for (int i = 0; i < negativeValues.size(); i++) {
            negMagnitudes[i] = Math.abs((long) negativeValues.get(i));
        }
        long[] nonNegMagnitudes = new long[nonNegativeValues.size()];
        for (int i = 0; i < nonNegativeValues.size(); i++) {
            nonNegMagnitudes[i] = nonNegativeValues.get(i);
        }

        writeCombined(arr, negMagnitudes, nonNegMagnitudes);
        builder.addStep(
                AlgorithmModuleService.TraceOperationType.HIGHLIGHT,
                8,
                TraceBuilder.arraySnapshot(arr, List.of(), List.of(), null),
                Map.of("negatives", negMagnitudes.length, "nonNegatives", nonNegMagnitudes.length),
                "Partition " + negMagnitudes.length + " negative and " + nonNegMagnitudes.length
                        + " non-negative values");

        if (negMagnitudes.length > 1) {
            sortMagnitudesLsd(negMagnitudes, arr, 0, true, builder);
        }
        if (nonNegMagnitudes.length > 1) {
            sortMagnitudesLsd(nonNegMagnitudes, arr, negMagnitudes.length, false, builder);
        }

        writeCombined(arr, negMagnitudes, nonNegMagnitudes);
        builder.addStep(
                AlgorithmModuleService.TraceOperationType.ASSIGN,
                17,
                TraceBuilder.arraySnapshot(arr, TraceInputSupport.allIndices(arr.length), List.of(), null),
                Map.of("n", arr.length),
                "Combine sorted negative and non-negative partitions");

        builder.addStep(
                AlgorithmModuleService.TraceOperationType.DONE,
                18,
                TraceBuilder.arraySnapshot(arr, List.of(), TraceInputSupport.allIndices(arr.length), null),
                Map.of("n", arr.length),
                "Radix Sort complete");
        return builder.build();
    }

    private void sortMagnitudesLsd(
            long[] values, int[] displayArr, int displayOffset, boolean reverseNegatives, TraceBuilder builder) {
        long max = 0;
        for (long v : values) {
            max = Math.max(max, v);
        }
        for (long exp = 1; max / exp > 0; exp *= 10) {
            long[] output = new long[values.length];
            int[] count = new int[10];
            for (long v : values) {
                int digit = (int) ((v / exp) % 10);
                count[digit]++;
            }
            for (int i = 1; i < 10; i++) {
                count[i] += count[i - 1];
            }
            for (int i = values.length - 1; i >= 0; i--) {
                int digit = (int) ((values[i] / exp) % 10);
                output[--count[digit]] = values[i];
            }
            System.arraycopy(output, 0, values, 0, values.length);

            for (int i = 0; i < values.length; i++) {
                long signed = reverseNegatives ? -values[values.length - 1 - i] : values[i];
                displayArr[displayOffset + i] = (int) signed;
            }
            builder.incrementSwaps();
            builder.addStep(
                    AlgorithmModuleService.TraceOperationType.ASSIGN,
                    33,
                    TraceBuilder.arraySnapshot(
                            displayArr,
                            TraceInputSupport.indexRange(displayOffset, displayOffset + values.length - 1),
                            List.of(),
                            null),
                    Map.of("exp", exp, "partition", reverseNegatives ? "negatives" : "nonNegatives"),
                    "Completed LSD pass for exp=" + exp);
        }
    }

    private static void writeCombined(int[] arr, long[] negMagnitudes, long[] nonNegMagnitudes) {
        for (int i = 0; i < negMagnitudes.length; i++) {
            arr[i] = (int) (-negMagnitudes[negMagnitudes.length - 1 - i]);
        }
        for (int i = 0; i < nonNegMagnitudes.length; i++) {
            arr[negMagnitudes.length + i] = (int) nonNegMagnitudes[i];
        }
    }
}
