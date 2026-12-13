package com.algoviz.algorithm.trace;

import com.algoviz.algorithm.api.AlgorithmModuleService;
import com.algoviz.algorithm.domain.AlgorithmCategory;
import com.algoviz.algorithm.domain.PriorityTier;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class MooresVotingTraceGenerator implements TraceGenerator {

    private static final String CODE = """
            public static int majorityElement(int[] nums) {
                int candidate = 0;
                int count = 0;
                for (int num : nums) {
                    if (count == 0) {
                        candidate = num;
                    }
                    count += (num == candidate) ? 1 : -1;
                }
                int freq = 0;
                for (int num : nums) {
                    if (num == candidate) {
                        freq++;
                    }
                }
                return freq > nums.length / 2 ? candidate : -1;
            }""";

    @Override
    public String slug() {
        return "moores-voting";
    }

    @Override
    public String name() {
        return "Moore's Voting Algorithm";
    }

    @Override
    public AlgorithmCategory category() {
        return AlgorithmCategory.ARRAYS_TECHNIQUES;
    }

    @Override
    public int displayOrder() {
        return 5;
    }

    @Override
    public PriorityTier priorityTier() {
        return PriorityTier.P1;
    }

    @Override
    public String description() {
        return "Identifies a majority element appearing more than n/2 times using constant auxiliary space.";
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
        return Map.of("arrayInput", List.of(2, 2, 1, 1, 1, 2, 2));
    }

    @Override
    public List<AlgorithmModuleService.TraceStep> generate(AlgorithmModuleService.TraceRequest request) {
        int[] arr = TraceInputSupport.extractArray(request, List.of(2, 2, 1, 1, 1, 2, 2), maxInputSize());
        TraceBuilder builder = new TraceBuilder(CODE);

        int candidate = 0;
        int count = 0;

        builder.addStep(
                AlgorithmModuleService.TraceOperationType.HIGHLIGHT,
                3,
                TraceBuilder.arraySnapshot(arr, List.of(), List.of(), null),
                Map.of("candidate", candidate, "count", count),
                "Initialize candidate=0, count=0");

        for (int i = 0; i < arr.length; i++) {
            int num = arr[i];
            if (count == 0) {
                candidate = num;
                builder.addStep(
                        AlgorithmModuleService.TraceOperationType.ASSIGN,
                        6,
                        TraceBuilder.arraySnapshot(arr, List.of(i), List.of(), i),
                        Map.of("i", i, "candidate", candidate, "count", count),
                        "count is 0; select new candidate = " + candidate);
            }
            builder.incrementComparisons();
            count += (num == candidate) ? 1 : -1;
            builder.addStep(
                    AlgorithmModuleService.TraceOperationType.COMPARE,
                    8,
                    TraceBuilder.arraySnapshot(arr, List.of(i), List.of(), null),
                    Map.of("i", i, "num", num, "candidate", candidate, "count", count),
                    "Compare arr[" + i + "]=" + num + " with candidate=" + candidate + " -> count=" + count);
        }

        int freq = 0;
        List<Integer> matchingIndices = new ArrayList<>();
        for (int i = 0; i < arr.length; i++) {
            builder.incrementComparisons();
            if (arr[i] == candidate) {
                freq++;
                matchingIndices.add(i);
            }
            builder.addStep(
                    AlgorithmModuleService.TraceOperationType.COMPARE,
                    12,
                    TraceBuilder.arraySnapshot(arr, List.of(i), matchingIndices, null),
                    Map.of("i", i, "candidate", candidate, "freq", freq),
                    "Verify candidate=" + candidate + ": freq=" + freq);
        }

        int majority = freq > arr.length / 2 ? candidate : -1;
        if (majority != -1) {
            builder.addStep(
                    AlgorithmModuleService.TraceOperationType.FOUND,
                    16,
                    TraceBuilder.arraySnapshot(arr, matchingIndices, matchingIndices, null),
                    Map.of("majorityElement", majority, "freq", freq),
                    "Majority element found: " + majority + " (" + freq + " > " + (arr.length / 2) + ")");
        } else {
            builder.addStep(
                    AlgorithmModuleService.TraceOperationType.NOT_FOUND,
                    16,
                    TraceBuilder.arraySnapshot(arr, List.of(), List.of(), null),
                    Map.of("majorityElement", -1, "candidate", candidate, "freq", freq),
                    "No majority element (> " + (arr.length / 2) + " occurrences)");
        }

        builder.addStep(
                AlgorithmModuleService.TraceOperationType.DONE,
                16,
                TraceBuilder.arraySnapshot(
                        arr, List.of(), majority != -1 ? matchingIndices : List.of(), null),
                Map.of("majorityElement", majority, "candidate", candidate, "freq", freq),
                "Moore's Voting Algorithm complete");
        return builder.build();
    }
}
