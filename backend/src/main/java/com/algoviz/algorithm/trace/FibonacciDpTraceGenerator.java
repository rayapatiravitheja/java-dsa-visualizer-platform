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
public class FibonacciDpTraceGenerator implements TraceGenerator {

    private static final int DEFAULT_N = 8;
    private static final int MAX_N = 20;

    private static final String CODE = """
            public static int fibonacciDp(int n) {
                if (n <= 1) {
                    return n;
                }
                int[] dp = new int[n + 1];
                dp[0] = 0;
                dp[1] = 1;
                for (int i = 2; i <= n; i++) {
                    dp[i] = dp[i - 1] + dp[i - 2];
                }
                return dp[n];
            }""";

    @Override
    public String slug() {
        return "fibonacci-dp";
    }

    @Override
    public String name() {
        return "Fibonacci (DP)";
    }

    @Override
    public AlgorithmCategory category() {
        return AlgorithmCategory.DYNAMIC_PROGRAMMING;
    }

    @Override
    public String subCategory() {
        return "8.1 1D DP";
    }

    @Override
    public int displayOrder() {
        return 1;
    }

    @Override
    public PriorityTier priorityTier() {
        return PriorityTier.P0;
    }

    @Override
    public String description() {
        return "Computes the nth Fibonacci number bottom-up using tabulated overlapping subproblems.";
    }

    @Override
    public String timeComplexity() {
        return "O(n)";
    }

    @Override
    public String spaceComplexity() {
        return "O(n) or O(1)";
    }

    @Override
    public String referenceJavaCode() {
        return CODE;
    }

    @Override
    public Map<String, Object> defaultInput() {
        return Map.of("targetValue", DEFAULT_N);
    }

    @Override
    public int maxInputSize() {
        return MAX_N;
    }

    @Override
    public List<AlgorithmModuleService.TraceStep> generate(AlgorithmModuleService.TraceRequest request) {
        int n = (request != null && request.targetValue() != null) ? request.targetValue() : DEFAULT_N;
        if (n < 1 || n > maxInputSize()) {
            throw ApiException.badRequest(
                    "INVALID_INPUT", "Fibonacci index n must be between 1 and " + maxInputSize());
        }

        TraceBuilder builder = new TraceBuilder(CODE);
        if (n == 1) {
            int[] dp = new int[] {0, 1};
            builder.addStep(
                    AlgorithmModuleService.TraceOperationType.DONE,
                    3,
                    TraceBuilder.arraySnapshot(dp, List.of(), List.of(0, 1), null),
                    Map.of("n", n, "ans", dp[1], "dp", TraceBuilder.copyArray(dp)),
                    "Base case n=1 returns 1");
            return builder.build();
        }

        int[] dp = new int[n + 1];
        dp[0] = 0;
        dp[1] = 1;
        List<Integer> computed = new ArrayList<>();
        computed.add(0);
        computed.add(1);

        builder.addStep(
                AlgorithmModuleService.TraceOperationType.HIGHLIGHT,
                7,
                TraceBuilder.arraySnapshot(dp, List.of(0, 1), computed, null),
                Map.of("n", n, "dp0", 0, "dp1", 1, "dp", TraceBuilder.copyArray(dp)),
                "Initialize base cases dp[0]=0, dp[1]=1");

        for (int i = 2; i <= n; i++) {
            dp[i] = dp[i - 1] + dp[i - 2];
            computed.add(i);
            builder.addStep(
                    AlgorithmModuleService.TraceOperationType.ASSIGN,
                    9,
                    TraceBuilder.arraySnapshot(dp, List.of(i - 2, i - 1, i), computed, i),
                    Map.of(
                            "i", i,
                            "dpPrev1", dp[i - 1],
                            "dpPrev2", dp[i - 2],
                            "dpI", dp[i],
                            "dp", TraceBuilder.copyArray(dp)),
                    "dp[" + i + "] = dp[" + (i - 1) + "] (" + dp[i - 1] + ") + dp[" + (i - 2) + "] ("
                            + dp[i - 2] + ") = " + dp[i]);
        }

        builder.addStep(
                AlgorithmModuleService.TraceOperationType.DONE,
                11,
                TraceBuilder.arraySnapshot(dp, List.of(), TraceInputSupport.allIndices(dp.length), null),
                Map.of("n", n, "ans", dp[n], "dp", TraceBuilder.copyArray(dp)),
                "Fibonacci DP complete: fib(" + n + ") = " + dp[n]);
        return builder.build();
    }
}
