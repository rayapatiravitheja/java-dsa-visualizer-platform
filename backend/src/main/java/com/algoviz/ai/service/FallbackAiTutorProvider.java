package com.algoviz.ai.service;

import java.util.Locale;
import org.springframework.stereotype.Component;

@Component
public class FallbackAiTutorProvider {

    public AiTutorProvider.ProviderResult generateFallback(AiTutorProvider.PromptContext context, String reason) {
        StringBuilder sb = new StringBuilder();
        sb.append("**Fallback Study Guidance** _(").append(reason).append(")_\n\n");

        if ((context.lessonContext() != null && !context.lessonContext().isBlank())
                || (context.challengeContext() != null && !context.challengeContext().isBlank())) {
            sb.append("### Active Study Context\n");
            if (context.lessonContext() != null && !context.lessonContext().isBlank()) {
                sb.append("- **Lesson:** ").append(context.lessonContext().trim()).append("\n");
            }
            if (context.challengeContext() != null && !context.challengeContext().isBlank()) {
                String summaryLine = context.challengeContext().split("\\R", 2)[0].trim();
                sb.append("- **Challenge:** ").append(summaryLine).append("\n");
            }
            sb.append("\n");
        }

        if (!context.ragExcerpts().isEmpty()) {
            sb.append("### Relevant Curriculum Notes\n");
            for (String excerpt : context.ragExcerpts()) {
                sb.append("- ").append(excerpt.trim()).append("\n");
            }
            sb.append("\n");
        }

        String topicKey = detectTopic(context);
        sb.append("### Guided Next Steps\n");
        switch (context.mode()) {
            case HINT -> sb.append(buildSocraticHint(topicKey));
            case DEBUG_ERROR -> sb.append(diagnoseError(context.errorMessage()));
            case EXPLAIN_CODE -> sb.append(explainCodeStructure(context.codeSnippet()));
            case EXPLAIN_ALGORITHM -> sb.append(explainAlgorithmFallback(topicKey));
            case GENERATE_PRACTICE_QUESTION -> sb.append(buildPracticeQuestion(topicKey));
        }
        return new AiTutorProvider.ProviderResult(sb.toString(), 0);
    }

    private String detectTopic(AiTutorProvider.PromptContext context) {
        String combined = (safe(context.lessonContext())
                        + " "
                        + safe(context.challengeContext())
                        + " "
                        + String.join(" ", context.sourceTitles())
                        + " "
                        + safe(context.sanitizedPrompt()))
                .toLowerCase(Locale.ROOT);

        if (combined.contains("binary search") || combined.contains("binary-search")) {
            return "binary-search";
        }
        if (combined.contains("quick sort") || combined.contains("quick-sort")) {
            return "quick-sort";
        }
        if (combined.contains("merge sort") || combined.contains("merge-sort")) {
            return "merge-sort";
        }
        if (combined.contains("breadth-first") || combined.contains("bfs")) {
            return "bfs";
        }
        if (combined.contains("depth-first") || combined.contains("dfs")) {
            return "dfs";
        }
        if (combined.contains("dijkstra")) {
            return "dijkstra";
        }
        if (combined.contains("bst") || combined.contains("binary search tree") || combined.contains("avl")) {
            return "tree";
        }
        if (combined.contains("heap") || combined.contains("priorityqueue")) {
            return "heap";
        }
        if (combined.contains("stack") || combined.contains("queue") || combined.contains("linked")) {
            return "linear-ds";
        }
        if (combined.contains("two sum") || combined.contains("two-sum") || combined.contains("hashmap")) {
            return "two-sum";
        }
        if (combined.contains("sort")) {
            return "sorting";
        }
        return "general";
    }

    private String buildSocraticHint(String topicKey) {
        String topicHint =
                switch (topicKey) {
                    case "binary-search" ->
                        "- Check the loop invariant `[left, right]`: when `left <= right` stops, why is `mid = left + (right - left) / 2` safe from overflow?\n";
                    case "two-sum" ->
                        "- Instead of checking every pair `(i, j)` in `O(n^2)`, think about what value (`target - nums[i]`) you need to look up in `O(1)` before updating your lookup structure.\n";
                    case "bfs", "dfs", "dijkstra" ->
                        "- Track a `visited` set/boolean array BEFORE enqueueing or recursing so cycles do not revisit nodes indefinitely.\n";
                    case "merge-sort", "quick-sort", "sorting" ->
                        "- Trace the exact partition/merge boundary indices (`low`, `mid`, `high`) on a 4-element array `[4, 2, 3, 1]`.\n";
                    default ->
                        "- Break the problem into base cases and loop/recursion invariants before coding.\n";
                };
        return topicHint
                + "- Trace a small 3–4 element Java input manually (check off-by-one bounds `< n` vs `<= n`).\n"
                + "- Verify edge cases: empty input, single element, duplicates, and negative values.\n";
    }

    private String diagnoseError(String errorMessage) {
        if (errorMessage == null || errorMessage.isBlank()) {
            return "- Check `javac` line numbers for missing semicolons, mismatched types, or unimported `java.util.*` classes.\n";
        }
        String lower = errorMessage.toLowerCase(Locale.ROOT);
        if (lower.contains("arrayindexoutofboundsexception") || lower.contains("indexoutofbounds")) {
            return "- **Bounds Check:** Your index reached `< 0` or `>= arr.length`. Inspect loop end conditions (`i < arr.length - 1` when accessing `arr[i + 1]`).\n";
        }
        if (lower.contains("nullpointerexception")) {
            return "- **Null Reference Check:** Guard `node != null` before reading `node.val`, `node.next`, or `node.left`/`node.right`.\n";
        }
        if (lower.contains("cannot find symbol")) {
            return "- **Symbol/Import Check:** Verify variable spelling, scope, and `import java.util.*;` declarations.\n";
        }
        if (lower.contains("incompatible types")) {
            return "- **Type Mismatch Check:** Verify method return type and array/generic declarations match `int[]` vs `List<Integer>` or primitive/boxed types.\n";
        }
        if (lower.contains("stackoverflowerror") || lower.contains("timeout")) {
            return "- **Termination / Base-Case Check:** Ensure recursion shrinks problem bounds (`left < right` or `node != null`) and iterative loops advance pointers on every pass.\n";
        }
        if (lower.contains("expected") || lower.contains("reached end of file")) {
            return "- **Syntax Check:** Check matching `{}` braces, `)` parentheses, and trailing `;` semicolons near the first reported `javac` line.\n";
        }
        return "- Inspect the first reported line in `javac` / stack trace and verify variable types and boundary conditions.\n";
    }

    private String explainCodeStructure(String codeSnippet) {
        StringBuilder sb = new StringBuilder();
        String code = safe(codeSnippet);
        if (code.contains("ArrayDeque") || code.contains("Queue") || code.contains("Stack")) {
            sb.append("- Detects queue/stack discipline (`offer`/`poll` or `push`/`pop`) driving `O(1)` amortized state updates.\n");
        }
        if (code.contains("HashMap") || code.contains("HashSet")) {
            sb.append("- Uses hash-based lookup (`O(1)` average) to trade auxiliary `O(n)` memory for faster membership or complement checks.\n");
        }
        if (code.contains("left + (right - left) / 2")) {
            sb.append("- Halves an ordered search interval each iteration while preventing signed 32-bit `left + right` overflow.\n");
        }
        sb.append("- Identify loop bounds, state variables updated inside each iteration, and early-return invariants.\n");
        sb.append("- Step through a 4–5 element input in the synchronized Visualizer to observe variable updates line by line.\n");
        return sb.toString();
    }

    private String explainAlgorithmFallback(String topicKey) {
        return switch (topicKey) {
            case "binary-search" ->
                "- **Binary Search:** Maintains an ordered window `[left, right]` and discards half the candidates per comparison (`O(log n)` time, `O(1)` iterative space).\n";
            case "merge-sort" ->
                "- **Merge Sort:** Stable divide-and-conquer sort dividing in `O(log n)` levels with linear `O(n)` merging (`O(n log n)` guaranteed time, `O(n)` space).\n";
            case "quick-sort" ->
                "- **Quick Sort:** Partitions elements around a pivot into `<= pivot` and `> pivot` regions (`O(n log n)` average time, `O(log n)` stack space).\n";
            case "bfs" ->
                "- **Breadth-First Search (BFS):** Explores vertices layer by layer using a FIFO `ArrayDeque` and `visited` set (`O(V + E)` time), yielding shortest unweighted paths.\n";
            case "dfs" ->
                "- **Depth-First Search (DFS):** Explores each branch completely before backtracking via call stack or explicit stack (`O(V + E)` time).\n";
            default ->
                "- Review the invariant maintained at each step, plus worst/best/average time and auxiliary space complexity.\n";
        };
    }

    private String buildPracticeQuestion(String topicKey) {
        return switch (topicKey) {
            case "binary-search" ->
                "- **Binary Search Practice Question:** Given sorted array `[2, 5, 8, 12, 16, 23, 38]` and `target = 23`, list `(left, right, mid)` at every iteration of standard Binary Search.\n"
                        + "- **Self-Check Outline:** Iteration 1 checks `mid=3` (`12 < 23`), Iteration 2 checks `mid=5` (`23 == 23`) -> returns index `5` in 2 comparisons (`O(log n)`).\n";
            case "bfs", "dfs", "dijkstra" ->
                "- **Graph Traversal Practice Question:** On an unweighted graph with edges `0-1, 0-2, 1-3, 2-3, 3-4`, trace the queue/stack visit order starting at `0`.\n"
                        + "- **Self-Check Outline:** Level-order BFS visits `[0, 1, 2, 3, 4]` and finds distance `2` to node `3` in `O(V + E)` time.\n";
            case "tree", "heap" ->
                "- **Tree / Heap Practice Question:** Insert keys `[10, 4, 15, 2, 7]` sequentially into the data structure and trace how the root or height invariant is restored.\n"
                        + "- **Self-Check Outline:** Check comparison count along one root-to-leaf path (`O(h)` per operation).\n";
            case "linear-ds" ->
                "- **Linear DS Practice Question:** Simulate executing `push(3)`, `push(7)`, `pop()`, `push(9)` on a Java `ArrayDeque` and write the resulting top-to-bottom state.\n"
                        + "- **Self-Check Outline:** `push/pop` affect the same LIFO end (`[9, 3]`, top = `9`) in `O(1)` time.\n";
            default ->
                "- **Sorting / Trace Practice Question:** Trace adjacent comparisons on `[5, 1, 4, 2]` and verify why an early-exit check reduces sorted best-case time to `O(n)`.\n"
                        + "- **Self-Check Outline:** Count passes until zero inversions remain and state auxiliary space (`O(1)` in-place).\n";
        };
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }
}
