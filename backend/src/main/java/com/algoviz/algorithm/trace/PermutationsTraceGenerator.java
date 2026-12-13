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
public class PermutationsTraceGenerator implements TraceGenerator {

    private static final List<Integer> DEFAULT_ARRAY = List.of(1, 2, 3);
    private static final int MAX_INPUT_SIZE = 4;

    private static final String CODE = """
            import java.util.ArrayList;
            import java.util.List;

            public static List<List<Integer>> permute(int[] nums) {
                List<List<Integer>> res = new ArrayList<>();
                backtrackPermute(nums, new boolean[nums.length], new ArrayList<>(), res);
                return res;
            }

            private static void backtrackPermute(
                    int[] nums, boolean[] used, List<Integer> curr, List<List<Integer>> res) {
                if (curr.size() == nums.length) {
                    res.add(new ArrayList<>(curr));
                    return;
                }
                for (int i = 0; i < nums.length; i++) {
                    if (used[i]) {
                        continue;
                    }
                    used[i] = true;
                    curr.add(nums[i]);
                    backtrackPermute(nums, used, curr, res);
                    curr.remove(curr.size() - 1);
                    used[i] = false;
                }
            }""";

    @Override
    public String slug() {
        return "permutations";
    }

    @Override
    public String name() {
        return "Permutations";
    }

    @Override
    public AlgorithmCategory category() {
        return AlgorithmCategory.BACKTRACKING;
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
        return "Generates all n! orderings of distinct elements via recursive swapping or visited-mask tracking.";
    }

    @Override
    public String timeComplexity() {
        return "O(n * n!)";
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
        boolean[] used = new boolean[nums.length];
        List<Integer> path = new ArrayList<>();
        List<List<Integer>> solutions = new ArrayList<>();

        TraceBuilder builder = new TraceBuilder(CODE);
        backtrack(nums, candidates, used, path, solutions, builder);

        builder.addStep(
                AlgorithmModuleService.TraceOperationType.DONE,
                7,
                snapshot(candidates, List.of(), used, solutions, "DONE"),
                Map.of("count", solutions.size(), "action", "DONE"),
                "Permutations complete: generated " + solutions.size() + " permutation(s)");
        return builder.build();
    }

    private static void backtrack(
            int[] nums,
            List<Integer> candidates,
            boolean[] used,
            List<Integer> path,
            List<List<Integer>> solutions,
            TraceBuilder builder) {
        if (path.size() == nums.length) {
            List<Integer> perm = List.copyOf(path);
            solutions.add(perm);
            builder.addStep(
                    AlgorithmModuleService.TraceOperationType.FOUND,
                    13,
                    snapshot(candidates, path, used, solutions, "RECORD"),
                    Map.of("permutation", perm, "solutionsCount", solutions.size(), "action", "RECORD"),
                    "Record permutation " + perm);
            return;
        }

        for (int i = 0; i < nums.length; i++) {
            builder.incrementComparisons();
            if (used[i]) {
                continue;
            }
            used[i] = true;
            path.add(nums[i]);
            builder.addStep(
                    AlgorithmModuleService.TraceOperationType.ASSIGN,
                    21,
                    snapshot(candidates, path, used, solutions, "CHOOSE"),
                    Map.of(
                            "index", i,
                            "value", nums[i],
                            "path", List.copyOf(path),
                            "action", "CHOOSE"),
                    "Choose nums[" + i + "] = " + nums[i] + " -> path = " + path);

            backtrack(nums, candidates, used, path, solutions, builder);

            path.remove(path.size() - 1);
            used[i] = false;
            builder.incrementSwaps();
            builder.addStep(
                    AlgorithmModuleService.TraceOperationType.HIGHLIGHT,
                    23,
                    snapshot(candidates, path, used, solutions, "BACKTRACK"),
                    Map.of(
                            "index", i,
                            "value", nums[i],
                            "path", List.copyOf(path),
                            "action", "BACKTRACK"),
                    "Backtrack: unchoose nums[" + i + "] = " + nums[i] + " -> path = " + path);
        }
    }

    private static Map<String, Object> snapshot(
            List<Integer> candidates,
            List<Integer> path,
            boolean[] used,
            List<List<Integer>> solutions,
            String action) {
        List<Boolean> usedList = new ArrayList<>(used.length);
        for (boolean u : used) {
            usedList.add(u);
        }
        Map<String, Object> snap = new LinkedHashMap<>();
        snap.put("candidates", candidates);
        snap.put("path", List.copyOf(path));
        snap.put("used", List.copyOf(usedList));
        snap.put("solutions", DpGridTraceSupport.copyCells(solutions));
        snap.put("action", action);
        return Collections.unmodifiableMap(snap);
    }
}
