package com.algoviz.algorithm.trace;

import com.algoviz.algorithm.api.AlgorithmModuleService;
import com.algoviz.algorithm.domain.AlgorithmCategory;
import com.algoviz.algorithm.domain.PriorityTier;
import com.algoviz.core.exception.ApiException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class CoinChangeDpTraceGenerator implements TraceGenerator {

    private static final List<Integer> DEFAULT_COINS = List.of(1, 2, 5);
    private static final int DEFAULT_AMOUNT = 11;

    private static final String CODE = """
            import java.util.Arrays;

            public static int minCoins(int[] coins, int amount) {
                int[] dp = new int[amount + 1];
                Arrays.fill(dp, amount + 1);
                dp[0] = 0;
                for (int a = 1; a <= amount; a++) {
                    for (int coin : coins) {
                        if (coin <= a) {
                            dp[a] = Math.min(dp[a], dp[a - coin] + 1);
                        }
                    }
                }
                return dp[amount] > amount ? -1 : dp[amount];
            }""";

    @Override
    public String slug() {
        return "coin-change-dp";
    }

    @Override
    public String name() {
        return "Coin Change (min coins)";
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
        return 4;
    }

    @Override
    public PriorityTier priorityTier() {
        return PriorityTier.P0;
    }

    @Override
    public String description() {
        return "Finds the minimum number of coins required to form a target amount using bottom-up 1D DP.";
    }

    @Override
    public String timeComplexity() {
        return "O(amount * coins)";
    }

    @Override
    public String spaceComplexity() {
        return "O(amount)";
    }

    @Override
    public String referenceJavaCode() {
        return CODE;
    }

    @Override
    public Map<String, Object> defaultInput() {
        return Map.of("arrayInput", DEFAULT_COINS, "targetValue", DEFAULT_AMOUNT);
    }

    @Override
    public List<AlgorithmModuleService.TraceStep> generate(AlgorithmModuleService.TraceRequest request) {
        int[] coins = TraceInputSupport.extractArray(request, DEFAULT_COINS, maxInputSize());
        for (int coin : coins) {
            if (coin <= 0) {
                throw ApiException.badRequest("INVALID_INPUT", "Coin denominations must be positive integers");
            }
        }

        int amount = (request != null && request.targetValue() != null) ? request.targetValue() : DEFAULT_AMOUNT;
        if (amount < 0 || amount > maxInputSize()) {
            throw ApiException.badRequest(
                    "INVALID_INPUT", "Target amount must be between 0 and " + maxInputSize());
        }

        TraceBuilder builder = new TraceBuilder(CODE);
        List<Integer> coinsList = List.copyOf(TraceBuilder.copyArray(coins));
        int inf = amount + 1;
        int[] dp = new int[amount + 1];
        Arrays.fill(dp, inf);
        dp[0] = 0;

        builder.addStep(
                AlgorithmModuleService.TraceOperationType.HIGHLIGHT,
                6,
                TraceBuilder.arraySnapshot(toDisplayDp(dp, amount), List.of(0), List.of(0), null),
                Map.of(
                        "coins", coinsList,
                        "amount", amount,
                        "dp", TraceBuilder.copyArray(toDisplayDp(dp, amount))),
                "Initialize dp[0]=0 and remaining states as -1 (unreachable)");

        for (int a = 1; a <= amount; a++) {
            boolean anyApplicable = false;
            for (int coin : coins) {
                if (coin <= a) {
                    anyApplicable = true;
                    builder.incrementComparisons();
                    int prevSub = dp[a - coin];
                    if (prevSub < inf && prevSub + 1 < dp[a]) {
                        dp[a] = prevSub + 1;
                        int[] display = toDisplayDp(dp, amount);
                        builder.addStep(
                                AlgorithmModuleService.TraceOperationType.ASSIGN,
                                10,
                                TraceBuilder.arraySnapshot(
                                        display, List.of(a - coin, a), reachableIndices(dp, amount), a),
                                Map.of(
                                        "a", a,
                                        "coin", coin,
                                        "dpA", dp[a],
                                        "dp", TraceBuilder.copyArray(display)),
                                "Update dp[" + a + "] = dp[" + (a - coin) + "] + 1 = " + dp[a] + " using coin "
                                        + coin);
                    } else {
                        int[] display = toDisplayDp(dp, amount);
                        builder.addStep(
                                AlgorithmModuleService.TraceOperationType.COMPARE,
                                10,
                                TraceBuilder.arraySnapshot(
                                        display, List.of(a - coin, a), reachableIndices(dp, amount), a),
                                Map.of(
                                        "a", a,
                                        "coin", coin,
                                        "dpA", display[a],
                                        "dp", TraceBuilder.copyArray(display)),
                                "Keep dp[" + a + "]=" + display[a] + " when testing coin " + coin);
                    }
                }
            }
            if (!anyApplicable) {
                int[] display = toDisplayDp(dp, amount);
                builder.addStep(
                        AlgorithmModuleService.TraceOperationType.HIGHLIGHT,
                        7,
                        TraceBuilder.arraySnapshot(display, List.of(a), reachableIndices(dp, amount), a),
                        Map.of("a", a, "dpA", -1, "dp", TraceBuilder.copyArray(display)),
                        "No coin <= " + a + "; dp[" + a + "] remains unreachable (-1)");
            }
        }

        int ans = dp[amount] > amount ? -1 : dp[amount];
        int[] finalDisplay = toDisplayDp(dp, amount);
        builder.addStep(
                AlgorithmModuleService.TraceOperationType.DONE,
                14,
                TraceBuilder.arraySnapshot(finalDisplay, List.of(), reachableIndices(dp, amount), null),
                Map.of(
                        "coins", coinsList,
                        "amount", amount,
                        "ans", ans,
                        "dp", TraceBuilder.copyArray(finalDisplay)),
                ans == -1
                        ? "Coin Change complete: amount " + amount + " is unreachable (-1)"
                        : "Coin Change complete: minimum coins for amount " + amount + " = " + ans);
        return builder.build();
    }

    private static int[] toDisplayDp(int[] dp, int amount) {
        int[] display = new int[dp.length];
        for (int i = 0; i < dp.length; i++) {
            display[i] = dp[i] > amount ? -1 : dp[i];
        }
        return display;
    }

    private static List<Integer> reachableIndices(int[] dp, int amount) {
        List<Integer> indices = new ArrayList<>();
        for (int i = 0; i < dp.length; i++) {
            if (dp[i] <= amount) {
                indices.add(i);
            }
        }
        return indices;
    }
}
