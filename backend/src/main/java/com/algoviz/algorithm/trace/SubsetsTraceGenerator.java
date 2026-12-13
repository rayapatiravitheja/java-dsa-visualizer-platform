package com.algoviz.algorithm.trace;

import com.algoviz.algorithm.api.AlgorithmModuleService;
import com.algoviz.algorithm.domain.AlgorithmCategory;
import com.algoviz.algorithm.domain.PriorityTier;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class SubsetsTraceGenerator implements TraceGenerator {

    private static final List<Integer> DEFAULT_ARRAY = List.of(1, 2, 3);
    private static final int MAX_INPUT_SIZE = 4;

    private static final String CODE = """
            import java.util.ArrayList;
            import java.util.List;

            public static List<List<Integer>> subsets(int[] nums) {
                List<List<Integer>> res = new ArrayList<>();
                buildSubsets(0, nums, new ArrayList<>(), res);
                return res;
            }

            private static void buildSubsets(int idx, int[] nums, List<Integer> curr, List<List<Integer>> res) {
                if (idx == nums.length) {
                    res.add(new ArrayList<>(curr));
                    return;
                }
                curr.add(nums[idx]);
                buildSubsets(idx + 1, nums, curr, res);
                curr.remove(curr.size() - 1);
                buildSubsets(idx + 1, nums, curr, res);
            }""";

    @Override
    public String slug() {
        return "subsets-power-set";
    }

    @Override
    public String name() {
        return "Subsets / Power Set";
    }

    @Override
    public AlgorithmCategory category() {
        return AlgorithmCategory.BACKTRACKING;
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
        return "Enumerates all 2^n subsets of an array using include/exclude backtracking decisions.";
    }

    @Override
    public String timeComplexity() {
        return "O(n * 2^n)";
    }

    @Override
    public String spaceComplexity() {
        return "O(n)";
    }

    @Override
    public int maxInputSize() {
        return MAX_INPUT_SIZE;
    }

    @Override
    public String referenceJavaCode() {
        return CODE;
    }

    @Override
    public Map<String, Object> defaultInput() {
        return Map.of("arrayInput", DEFAULT_ARRAY);
    }

    @Override
    public List<AlgorithmModuleService.TraceStep> generate(AlgorithmModuleService.TraceRequest request) {
        int[] nums = TraceInputSupport.extractArray(request, DEFAULT_ARRAY, MAX_INPUT_SIZE);
        List<Integer> candidates = List.copyOf(TraceBuilder.copyArray(nums));
        List<Integer> path = new ArrayList<>();
        List<List<Integer>> solutions = new ArrayList<>();

        TraceBuilder builder = new TraceBuilder(CODE);
        backtrack(0, nums, candidates, path, solutions, builder);

        builder.addStep(
                AlgorithmModuleService.TraceOperationType.DONE,
                7,
                snapshot(candidates, List.of(), solutions, nums.length, "DONE"),
                Map.of("count", solutions.size(), "action", "DONE"),
                "Subsets generation complete: produced " + solutions.size() + " subsets");
        return builder.build();
    }

    private static void backtrack(
            int idx,
            int[] nums,
            List<Integer> candidates,
            List<Integer> path,
            List<List<Integer>> solutions,
            TraceBuilder builder) {
        builder.incrementComparisons();
        if (idx == nums.length) {
            List<Integer> subset = List.copyOf(path);
            solutions.add(subset);
            builder.addStep(
                    AlgorithmModuleService.TraceOperationType.FOUND,
                    12,
                    snapshot(candidates, path, solutions, idx, "RECORD"),
                    Map.of("index", idx, "subset", subset, "solutionsCount", solutions.size(), "action", "RECORD"),
                    "Record subset " + subset);
            return;
        }

        int value = nums[idx];
        path.add(value);
        builder.addStep(
                AlgorithmModuleService.TraceOperationType.ASSIGN,
                15,
                snapshot(candidates, path, solutions, idx, "INCLUDE"),
                Map.of("index", idx, "value", value, "path", List.copyOf(path), "action", "INCLUDE"),
                "Include nums[" + idx + "] = " + value + " -> path = " + path);

        backtrack(idx + 1, nums, candidates, path, solutions, builder);

        path.remove(path.size() - 1);
        builder.incrementSwaps();
        builder.addStep(
                AlgorithmModuleService.TraceOperationType.HIGHLIGHT,
                17,
                snapshot(candidates, path, solutions, idx, "BACKTRACK"),
                Map.of("index", idx, "value", value, "path", List.copyOf(path), "action", "BACKTRACK"),
                "Backtrack: remove " + value + " -> path = " + path);

        builder.addStep(
                AlgorithmModuleService.TraceOperationType.HIGHLIGHT,
                18,
                snapshot(candidates, path, solutions, idx, "EXCLUDE"),
                Map.of("index", idx, "value", value, "path", List.copyOf(path), "action", "EXCLUDE"),
                "Exclude nums[" + idx + "] = " + value + " and advance to index " + (idx + 1));

        backtrack(idx + 1, nums, candidates, path, solutions, builder);
    }

    private static Map<String, Object> snapshot(
            List<Integer> candidates,
            List<Integer> path,
            List<List<Integer>> solutions,
            int index,
            String action) {
        Map<String, Object> snap = new LinkedHashMap<>();
        snap.put("candidates", candidates);
        snap.put("path", List.copyOf(path));
        snap.put("solutions", DpGridTraceSupport.copyCells(solutions));
        snap.put("index", index);
        snap.put("action", action);
        return Collections.unmodifiableMap(snap);
    }
}
