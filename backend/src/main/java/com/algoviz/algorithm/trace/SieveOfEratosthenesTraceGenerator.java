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
public class SieveOfEratosthenesTraceGenerator implements TraceGenerator {

    private static final int DEFAULT_N = 20;

    private static final String CODE = """
            import java.util.ArrayList;
            import java.util.Arrays;
            import java.util.List;

            public static List<Integer> sievePrimes(int n) {
                boolean[] isPrime = new boolean[n + 1];
                Arrays.fill(isPrime, true);
                if (n >= 0) {
                    isPrime[0] = false;
                }
                if (n >= 1) {
                    isPrime[1] = false;
                }
                for (int p = 2; p * p <= n; p++) {
                    if (isPrime[p]) {
                        for (int m = p * p; m <= n; m += p) {
                            isPrime[m] = false;
                        }
                    }
                }
                List<Integer> primes = new ArrayList<>();
                for (int i = 2; i <= n; i++) {
                    if (isPrime[i]) {
                        primes.add(i);
                    }
                }
                return primes;
            }""";

    @Override
    public String slug() {
        return "sieve-of-eratosthenes";
    }

    @Override
    public String name() {
        return "Sieve of Eratosthenes";
    }

    @Override
    public AlgorithmCategory category() {
        return AlgorithmCategory.MATHEMATICAL;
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
        return "Generates all primes up to N by iteratively marking multiples of each discovered prime as composite.";
    }

    @Override
    public String timeComplexity() {
        return "O(n log log n)";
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
        return Map.of("targetValue", DEFAULT_N);
    }

    @Override
    public List<AlgorithmModuleService.TraceStep> generate(AlgorithmModuleService.TraceRequest request) {
        int n = (request != null && request.targetValue() != null) ? request.targetValue() : DEFAULT_N;
        if (n < 2 || n > maxInputSize()) {
            throw ApiException.badRequest("INVALID_INPUT", "n must be between 2 and " + maxInputSize());
        }

        TraceBuilder builder = new TraceBuilder(CODE);
        int[] candidates = new int[n + 1];
        for (int i = 2; i <= n; i++) {
            candidates[i] = i;
        }

        builder.addStep(
                AlgorithmModuleService.TraceOperationType.HIGHLIGHT,
                12,
                TraceBuilder.arraySnapshot(candidates, List.of(0, 1), List.of(), null),
                Map.of("n", n),
                "Initialize candidates [0.." + n + "] with 0 and 1 marked non-prime (0)");

        List<Integer> discoveredPrimes = new ArrayList<>();
        for (int p = 2; p * p <= n; p++) {
            builder.incrementComparisons();
            if (candidates[p] != 0) {
                discoveredPrimes.add(p);
                builder.addStep(
                        AlgorithmModuleService.TraceOperationType.HIGHLIGHT,
                        15,
                        TraceBuilder.arraySnapshot(candidates, List.of(p), discoveredPrimes, p),
                        Map.of("n", n, "p", p, "primes", List.copyOf(discoveredPrimes)),
                        "Prime p=" + p + " discovered; sieve multiples starting at " + (p * p));

                for (int m = p * p; m <= n; m += p) {
                    candidates[m] = 0;
                    builder.addStep(
                            AlgorithmModuleService.TraceOperationType.ASSIGN,
                            17,
                            TraceBuilder.arraySnapshot(candidates, List.of(m), discoveredPrimes, p),
                            Map.of("n", n, "p", p, "multiple", m, "primes", List.copyOf(discoveredPrimes)),
                            "Mark composite multiple " + m + " of " + p + " as 0");
                }
            }
        }

        List<Integer> allPrimes = new ArrayList<>();
        for (int i = 2; i <= n; i++) {
            if (candidates[i] != 0) {
                allPrimes.add(i);
            }
        }

        builder.addStep(
                AlgorithmModuleService.TraceOperationType.DONE,
                27,
                TraceBuilder.arraySnapshot(candidates, List.of(), allPrimes, null),
                Map.of("n", n, "primes", List.copyOf(allPrimes), "primeCount", allPrimes.size()),
                "Sieve complete: found " + allPrimes.size() + " primes up to " + n);
        return builder.build();
    }
}
