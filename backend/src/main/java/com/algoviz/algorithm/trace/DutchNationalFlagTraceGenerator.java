package com.algoviz.algorithm.trace;

import com.algoviz.algorithm.api.AlgorithmModuleService;
import com.algoviz.algorithm.domain.AlgorithmCategory;
import com.algoviz.algorithm.domain.PriorityTier;
import com.algoviz.core.exception.ApiException;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class DutchNationalFlagTraceGenerator implements TraceGenerator {

    private static final String CODE = """
            public static void sortColors(int[] arr) {
                int low = 0, mid = 0, high = arr.length - 1;
                while (mid <= high) {
                    if (arr[mid] == 0) {
                        swap(arr, low++, mid++);
                    } else if (arr[mid] == 1) {
                        mid++;
                    } else {
                        swap(arr, mid, high--);
                    }
                }
            }

            private static void swap(int[] arr, int i, int j) {
                int temp = arr[i];
                arr[i] = arr[j];
                arr[j] = temp;
            }""";

    @Override
    public String slug() {
        return "dutch-national-flag";
    }

    @Override
    public String name() {
        return "Dutch National Flag";
    }

    @Override
    public AlgorithmCategory category() {
        return AlgorithmCategory.ARRAYS_TECHNIQUES;
    }

    @Override
    public int displayOrder() {
        return 6;
    }

    @Override
    public PriorityTier priorityTier() {
        return PriorityTier.P0;
    }

    @Override
    public String description() {
        return "Three-way partitions an array of 0s, 1s, and 2s in-place using low, mid, and high pointers.";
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
        return Map.of("arrayInput", List.of(2, 0, 2, 1, 1, 0));
    }

    @Override
    public List<AlgorithmModuleService.TraceStep> generate(AlgorithmModuleService.TraceRequest request) {
        int[] arr = TraceInputSupport.extractArray(request, List.of(2, 0, 2, 1, 1, 0), maxInputSize());
        for (int i = 0; i < arr.length; i++) {
            if (arr[i] < 0 || arr[i] > 2) {
                throw ApiException.badRequest(
                        "INVALID_INPUT",
                        "Dutch National Flag only accepts values 0, 1, or 2 (found "
                                + arr[i]
                                + " at index "
                                + i
                                + ")");
            }
        }

        TraceBuilder builder = new TraceBuilder(CODE);
        int low = 0;
        int mid = 0;
        int high = arr.length - 1;

        builder.addStep(
                AlgorithmModuleService.TraceOperationType.HIGHLIGHT,
                2,
                TraceBuilder.arraySnapshot(arr, List.of(low, high), List.of(), null),
                Map.of("low", low, "mid", mid, "high", high),
                "Initialize low=0, mid=0, high=" + high);

        while (mid <= high) {
            builder.incrementComparisons();
            builder.addStep(
                    AlgorithmModuleService.TraceOperationType.COMPARE,
                    4,
                    TraceBuilder.arraySnapshot(arr, List.of(low, mid, high), List.of(), mid),
                    Map.of("low", low, "mid", mid, "high", high, "val", arr[mid]),
                    "Inspect arr[" + mid + "]=" + arr[mid]);
            if (arr[mid] == 0) {
                swap(arr, low, mid);
                if (low != mid) {
                    builder.incrementSwaps();
                }
                builder.addStep(
                        AlgorithmModuleService.TraceOperationType.SWAP,
                        5,
                        TraceBuilder.arraySnapshot(arr, List.of(low, mid), List.of(), null),
                        Map.of("low", low + 1, "mid", mid + 1, "high", high),
                        "arr[mid] == 0: swap indices " + low + " and " + mid + ", advance low and mid");
                low++;
                mid++;
            } else if (arr[mid] == 1) {
                mid++;
                builder.addStep(
                        AlgorithmModuleService.TraceOperationType.HIGHLIGHT,
                        7,
                        TraceBuilder.arraySnapshot(arr, List.of(mid - 1), List.of(), null),
                        Map.of("low", low, "mid", mid, "high", high),
                        "arr[mid] == 1: keep in middle partition, advance mid to " + mid);
            } else {
                swap(arr, mid, high);
                if (mid != high) {
                    builder.incrementSwaps();
                }
                builder.addStep(
                        AlgorithmModuleService.TraceOperationType.SWAP,
                        9,
                        TraceBuilder.arraySnapshot(arr, List.of(mid, high), List.of(), null),
                        Map.of("low", low, "mid", mid, "high", high - 1),
                        "arr[mid] == 2: swap indices " + mid + " and " + high + ", decrement high");
                high--;
            }
        }

        builder.addStep(
                AlgorithmModuleService.TraceOperationType.DONE,
                12,
                TraceBuilder.arraySnapshot(arr, List.of(), TraceInputSupport.allIndices(arr.length), null),
                Map.of("n", arr.length),
                "Dutch National Flag partitioning complete");
        return builder.build();
    }

    private static void swap(int[] arr, int i, int j) {
        int temp = arr[i];
        arr[i] = arr[j];
        arr[j] = temp;
    }
}
