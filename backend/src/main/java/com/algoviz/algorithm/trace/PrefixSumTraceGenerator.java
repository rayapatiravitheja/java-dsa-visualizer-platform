package com.algoviz.algorithm.trace;

import com.algoviz.algorithm.api.AlgorithmModuleService;
import com.algoviz.algorithm.domain.AlgorithmCategory;
import com.algoviz.algorithm.domain.PriorityTier;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class PrefixSumTraceGenerator implements TraceGenerator {

    private static final String CODE = """
            public static int[] buildPrefixSum(int[] arr) {
                int[] prefix = new int[arr.length + 1];
                for (int i = 0; i < arr.length; i++) {
                    prefix[i + 1] = prefix[i] + arr[i];
                }
                return prefix;
            }

            public static int rangeSum(int[] prefix, int left, int right) {
                return prefix[right + 1] - prefix[left];
            }""";

    @Override
    public String slug() {
        return "prefix-sum";
    }

    @Override
    public String name() {
        return "Prefix Sum";
    }

    @Override
    public AlgorithmCategory category() {
        return AlgorithmCategory.ARRAYS_TECHNIQUES;
    }

    @Override
    public int displayOrder() {
        return 10;
    }

    @Override
    public PriorityTier priorityTier() {
        return PriorityTier.P0;
    }

    @Override
    public String description() {
        return "Precomputes cumulative sums so arbitrary range sum queries execute in O(1) time.";
    }

    @Override
    public String timeComplexity() {
        return "O(n) build, O(1) query";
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
        return Map.of("arrayInput", List.of(3, 1, 4, 1, 5, 9));
    }

    @Override
    public List<AlgorithmModuleService.TraceStep> generate(AlgorithmModuleService.TraceRequest request) {
        int[] arr = TraceInputSupport.extractArray(request, List.of(3, 1, 4, 1, 5, 9), maxInputSize());
        TraceBuilder builder = new TraceBuilder(CODE);

        int[] prefix = new int[arr.length + 1];
        List<Integer> computed = new ArrayList<>();
        computed.add(0);
        List<Integer> inputList = TraceBuilder.copyArray(arr);

        builder.addStep(
                AlgorithmModuleService.TraceOperationType.HIGHLIGHT,
                2,
                TraceBuilder.arraySnapshot(prefix, List.of(0), computed, null),
                Map.of("inputArray", inputList, "prefix", TraceBuilder.copyArray(prefix)),
                "Initialize prefix array of length " + prefix.length + " with prefix[0]=0");

        for (int i = 0; i < arr.length; i++) {
            prefix[i + 1] = prefix[i] + arr[i];
            computed.add(i + 1);
            builder.addStep(
                    AlgorithmModuleService.TraceOperationType.ASSIGN,
                    4,
                    TraceBuilder.arraySnapshot(prefix, List.of(i, i + 1), computed, null),
                    Map.of(
                            "i", i,
                            "arrValue", arr[i],
                            "prefixValue", prefix[i + 1],
                            "prefix", TraceBuilder.copyArray(prefix)),
                    "prefix[" + (i + 1) + "] = prefix[" + i + "] + arr[" + i + "] = " + prefix[i + 1]);
        }

        int queryLeft = arr.length > 2 ? 1 : 0;
        int queryRight = arr.length > 2 ? arr.length - 2 : arr.length - 1;
        int queryResult = prefix[queryRight + 1] - prefix[queryLeft];

        builder.addStep(
                AlgorithmModuleService.TraceOperationType.HIGHLIGHT,
                10,
                TraceBuilder.arraySnapshot(prefix, List.of(queryLeft, queryRight + 1), computed, null),
                Map.of(
                        "queryLeft", queryLeft,
                        "queryRight", queryRight,
                        "rangeSum", queryResult,
                        "prefix", TraceBuilder.copyArray(prefix)),
                "Query rangeSum(" + queryLeft + ", " + queryRight + ") = prefix["
                        + (queryRight + 1) + "] - prefix[" + queryLeft + "] = " + queryResult);

        builder.addStep(
                AlgorithmModuleService.TraceOperationType.DONE,
                6,
                TraceBuilder.arraySnapshot(prefix, List.of(), TraceInputSupport.allIndices(prefix.length), null),
                Map.of(
                        "inputArray", inputList,
                        "prefix", TraceBuilder.copyArray(prefix),
                        "rangeSum", queryResult),
                "Prefix Sum complete");
        return builder.build();
    }
}
