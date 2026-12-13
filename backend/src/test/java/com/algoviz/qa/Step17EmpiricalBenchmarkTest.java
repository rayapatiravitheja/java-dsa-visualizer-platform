package com.algoviz.qa;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.algoviz.ai.api.AiModuleService;
import com.algoviz.ai.domain.AiProviderUsed;
import com.algoviz.ai.domain.AiTutorMode;
import com.algoviz.ai.web.AiTutorController;
import com.algoviz.algorithm.api.AlgorithmModuleService;
import com.algoviz.algorithm.repository.AlgorithmRepository;
import com.algoviz.algorithm.service.AlgorithmServiceImpl;
import com.algoviz.algorithm.trace.AvlTreeTraceGenerator;
import com.algoviz.algorithm.trace.BfsTraceGenerator;
import com.algoviz.algorithm.trace.BinarySearchTraceGenerator;
import com.algoviz.algorithm.trace.BstTraceGenerator;
import com.algoviz.algorithm.trace.BubbleSortTraceGenerator;
import com.algoviz.algorithm.trace.CoinChangeDpTraceGenerator;
import com.algoviz.algorithm.trace.CountingSortTraceGenerator;
import com.algoviz.algorithm.trace.DfsTraceGenerator;
import com.algoviz.algorithm.trace.DijkstraTraceGenerator;
import com.algoviz.algorithm.trace.DsLabEngine;
import com.algoviz.algorithm.trace.DutchNationalFlagTraceGenerator;
import com.algoviz.algorithm.trace.EditDistanceTraceGenerator;
import com.algoviz.algorithm.trace.FibonacciDpTraceGenerator;
import com.algoviz.algorithm.trace.HeapSortTraceGenerator;
import com.algoviz.algorithm.trace.HeapTraceGenerator;
import com.algoviz.algorithm.trace.InsertionSortTraceGenerator;
import com.algoviz.algorithm.trace.KadaneTraceGenerator;
import com.algoviz.algorithm.trace.KmpTraceGenerator;
import com.algoviz.algorithm.trace.LinearSearchTraceGenerator;
import com.algoviz.algorithm.trace.LinkedListDsTraceGenerator;
import com.algoviz.algorithm.trace.LongestCommonSubsequenceTraceGenerator;
import com.algoviz.algorithm.trace.LowerUpperBoundTraceGenerator;
import com.algoviz.algorithm.trace.MergeSortTraceGenerator;
import com.algoviz.algorithm.trace.MooresVotingTraceGenerator;
import com.algoviz.algorithm.trace.NQueensTraceGenerator;
import com.algoviz.algorithm.trace.PermutationsTraceGenerator;
import com.algoviz.algorithm.trace.PrefixSumTraceGenerator;
import com.algoviz.algorithm.trace.QueueDsTraceGenerator;
import com.algoviz.algorithm.trace.QuickSortTraceGenerator;
import com.algoviz.algorithm.trace.RabinKarpTraceGenerator;
import com.algoviz.algorithm.trace.RadixSortTraceGenerator;
import com.algoviz.algorithm.trace.SelectionSortTraceGenerator;
import com.algoviz.algorithm.trace.ShellSortTraceGenerator;
import com.algoviz.algorithm.trace.SieveOfEratosthenesTraceGenerator;
import com.algoviz.algorithm.trace.SlidingWindowFixedTraceGenerator;
import com.algoviz.algorithm.trace.StackDsTraceGenerator;
import com.algoviz.algorithm.trace.SubsetsTraceGenerator;
import com.algoviz.algorithm.trace.TraceGenerator;
import com.algoviz.algorithm.trace.TwoPointersTraceGenerator;
import com.algoviz.algorithm.trace.ZAlgorithmTraceGenerator;
import com.algoviz.algorithm.trace.ZeroOneKnapsackTraceGenerator;
import com.algoviz.algorithm.web.AlgorithmController;
import com.algoviz.core.security.AuthPrincipal;
import com.algoviz.core.security.JwtAuthenticationFilter;
import com.algoviz.core.security.JwtService;
import com.algoviz.core.web.GlobalExceptionHandler;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class Step17EmpiricalBenchmarkTest {

    private static final int CONCURRENT_USERS = 25;
    private static final int OPS_PER_USER = 20;

    @Test
    void measureConcurrentHttpPipelineAndAlgorithmEngineUnder25VirtualUsers() throws Exception {
        AlgorithmRepository algRepo = mock(AlgorithmRepository.class);
        StringRedisTemplate redisTemplate = mock(StringRedisTemplate.class);
        List<TraceGenerator> generators = List.of(
                new BubbleSortTraceGenerator(),
                new SelectionSortTraceGenerator(),
                new InsertionSortTraceGenerator(),
                new MergeSortTraceGenerator(),
                new QuickSortTraceGenerator(),
                new LinearSearchTraceGenerator(),
                new BinarySearchTraceGenerator(),
                new StackDsTraceGenerator(),
                new QueueDsTraceGenerator(),
                new LinkedListDsTraceGenerator(),
                new BstTraceGenerator(),
                new HeapTraceGenerator(),
                new BfsTraceGenerator(),
                new DfsTraceGenerator(),
                new AvlTreeTraceGenerator(),
                new DijkstraTraceGenerator(),
                new LowerUpperBoundTraceGenerator(),
                new KadaneTraceGenerator(),
                new MooresVotingTraceGenerator(),
                new DutchNationalFlagTraceGenerator(),
                new TwoPointersTraceGenerator(),
                new SlidingWindowFixedTraceGenerator(),
                new PrefixSumTraceGenerator(),
                new HeapSortTraceGenerator(),
                new CountingSortTraceGenerator(),
                new RadixSortTraceGenerator(),
                new ShellSortTraceGenerator(),
                new FibonacciDpTraceGenerator(),
                new CoinChangeDpTraceGenerator(),
                new SieveOfEratosthenesTraceGenerator(),
                new KmpTraceGenerator(),
                new RabinKarpTraceGenerator(),
                new ZAlgorithmTraceGenerator(),
                new ZeroOneKnapsackTraceGenerator(),
                new LongestCommonSubsequenceTraceGenerator(),
                new EditDistanceTraceGenerator(),
                new NQueensTraceGenerator(),
                new SubsetsTraceGenerator(),
                new PermutationsTraceGenerator());
        assertThat(generators).hasSize(39);

        AlgorithmServiceImpl algorithmService = new AlgorithmServiceImpl(
                algRepo, generators, new DsLabEngine(), new ObjectMapper(), redisTemplate);

        for (TraceGenerator gen : generators) {
            var defaultTrace = algorithmService.generateTrace(
                    gen.slug(), new AlgorithmModuleService.TraceRequest(null, null, null));
            assertThat(defaultTrace.totalSteps()).isBetween(1, 1000);
            var maxTrace = algorithmService.generateTrace(gen.slug(), maxRequestFor(gen));
            assertThat(maxTrace.totalSteps()).isBetween(1, 1000);
        }

        AiModuleService aiService = mock(AiModuleService.class);
        when(aiService.askTutor(any(), any()))
                .thenReturn(new AiModuleService.AiTutorResponse(
                        "Cached complexity explanation",
                        AiProviderUsed.CACHE,
                        false,
                        List.of("Bubble Sort Essentials"),
                        24));

        JwtService jwtService = mock(JwtService.class);
        UUID userId = UUID.randomUUID();
        when(jwtService.parseAccessToken(anyString()))
                .thenReturn(Optional.of(new AuthPrincipal(userId, "bench_user", "STUDENT")));

        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(
                        new AlgorithmController(algorithmService), new AiTutorController(aiService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .addFilters(new JwtAuthenticationFilter(jwtService))
                .setCustomArgumentResolvers(
                        new org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver())
                .build();

        String aiCacheReq = "{\"mode\":\""
                + AiTutorMode.EXPLAIN_ALGORITHM
                + "\",\"prompt\":\"Explain time complexity of Bubble Sort\",\"algorithmSlug\":\"bubble-sort\"}";
        String maxArrayBody =
                "{\"arrayInput\":[30,29,28,27,26,25,24,23,22,21,20,19,18,17,16,15,14,13,12,11,10,9,8,7,6,5,4,3,2,1]}";

        // Warm JIT across controller endpoints
        for (int i = 0; i < 20; i++) {
            mockMvc.perform(get("/api/v1/algorithms/bubble-sort").header("Authorization", "Bearer bench-jwt"))
                    .andExpect(status().isOk());
            mockMvc.perform(post("/api/v1/ai/tutor/ask")
                            .header("Authorization", "Bearer bench-jwt")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(aiCacheReq))
                    .andExpect(status().isOk());
        }
        mockMvc.perform(post("/api/v1/algorithms/bubble-sort/trace")
                        .header("Authorization", "Bearer bench-jwt")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(maxArrayBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalSteps").value(901));

        BenchmarkResult algoReadResult = runConcurrent(
                "HTTP_GET_ALGORITHM_DETAIL",
                CONCURRENT_USERS,
                OPS_PER_USER,
                () -> {
                    long t0 = System.nanoTime();
                    mockMvc.perform(get("/api/v1/algorithms/quick-sort")
                                    .header("Authorization", "Bearer bench-jwt"))
                            .andExpect(status().isOk());
                    return System.nanoTime() - t0;
                });

        BenchmarkResult aiCacheResult = runConcurrent(
                "HTTP_POST_AI_TUTOR_CACHE_PATH",
                CONCURRENT_USERS,
                OPS_PER_USER,
                () -> {
                    long t0 = System.nanoTime();
                    mockMvc.perform(post("/api/v1/ai/tutor/ask")
                                    .header("Authorization", "Bearer bench-jwt")
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content(aiCacheReq))
                            .andExpect(status().isOk());
                    return System.nanoTime() - t0;
                });

        BenchmarkResult traceResult = runConcurrent(
                "HTTP_POST_BUBBLE_SORT_TRACE_N30",
                CONCURRENT_USERS,
                OPS_PER_USER,
                () -> {
                    long t0 = System.nanoTime();
                    mockMvc.perform(post("/api/v1/algorithms/bubble-sort/trace")
                                    .header("Authorization", "Bearer bench-jwt")
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content(maxArrayBody))
                            .andExpect(status().isOk());
                    return System.nanoTime() - t0;
                });

        BenchmarkResult engineResult = runConcurrent(
                "IN_JVM_GENERATORS_39_MAX_BOUND",
                CONCURRENT_USERS,
                5,
                () -> {
                    long t0 = System.nanoTime();
                    for (TraceGenerator gen : generators) {
                        var trace = algorithmService.generateTrace(gen.slug(), maxRequestFor(gen));
                        assertThat(trace.totalSteps()).isPositive();
                    }
                    return System.nanoTime() - t0;
                });

        // Print structured metrics for Step 17 report evidence
        System.out.println("BENCHMARK_SUMMARY|" + algoReadResult.format());
        System.out.println("BENCHMARK_SUMMARY|" + traceResult.format());
        System.out.println("BENCHMARK_SUMMARY|" + aiCacheResult.format());
        System.out.println("BENCHMARK_SUMMARY|" + engineResult.format());

        assertThat(algoReadResult.errors()).isZero();
        assertThat(algoReadResult.p95Ms()).isLessThan(300.0);
        // Worst-case n=30 reverse array emits 901 steps (~360 KB JSON) per request uncached across 25 concurrent threads.
        assertThat(traceResult.errors()).isZero();
        assertThat(traceResult.p95Ms()).isLessThan(1200.0);
        assertThat(aiCacheResult.errors()).isZero();
        assertThat(aiCacheResult.p95Ms()).isLessThan(200.0);
        assertThat(engineResult.errors()).isZero();
    }

    private static AlgorithmModuleService.TraceRequest maxRequestFor(TraceGenerator gen) {
        return switch (gen.slug()) {
            case "zero-one-knapsack" -> new AlgorithmModuleService.TraceRequest(
                    List.of(1, 2, 3, 4, 5, 6, 7, 8), 15, null, null, null, List.of(2, 4, 6, 8, 10, 12, 14, 16));
            case "longest-common-subsequence" -> new AlgorithmModuleService.TraceRequest(
                    null, null, null, "ABCDEFGHIJKL", "ACEGIKBDFHJL", null);
            case "edit-distance" -> new AlgorithmModuleService.TraceRequest(
                    null, null, null, "ABCDEFGHIJKL", "ZYXWVUTSRQPO", null);
            case "n-queens" -> new AlgorithmModuleService.TraceRequest(null, 6, null);
            case "subsets-power-set", "permutations" -> new AlgorithmModuleService.TraceRequest(
                    List.of(1, 2, 3, 4), null, null);
            case "kmp-pattern-matching", "rabin-karp", "z-algorithm" -> new AlgorithmModuleService.TraceRequest(
                    null, null, null, "a".repeat(64), "a".repeat(32), null);
            case "fibonacci-dp" -> new AlgorithmModuleService.TraceRequest(null, 20, null);
            case "coin-change-dp" -> new AlgorithmModuleService.TraceRequest(List.of(1, 2, 5), 30, null);
            case "sieve-of-eratosthenes" -> new AlgorithmModuleService.TraceRequest(null, 30, null);
            default -> new AlgorithmModuleService.TraceRequest(null, null, null);
        };
    }

    private BenchmarkResult runConcurrent(
            String name, int users, int iterationsPerUser, Callable<Long> op) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(users);
        CountDownLatch ready = new CountDownLatch(users);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<List<Long>>> futures = new ArrayList<>();
        int errors = 0;

        long suiteStart = System.nanoTime();
        for (int u = 0; u < users; u++) {
            futures.add(pool.submit(() -> {
                ready.countDown();
                start.await();
                List<Long> samples = new ArrayList<>(iterationsPerUser);
                for (int i = 0; i < iterationsPerUser; i++) {
                    samples.add(op.call());
                }
                return samples;
            }));
        }
        ready.await();
        start.countDown();

        List<Long> allNanos = new ArrayList<>(users * iterationsPerUser);
        for (Future<List<Long>> f : futures) {
            try {
                allNanos.addAll(f.get());
            } catch (Exception ex) {
                errors++;
            }
        }
        long wallNanos = System.nanoTime() - suiteStart;
        pool.shutdownNow();

        long[] sorted = allNanos.stream().mapToLong(Long::longValue).sorted().toArray();
        double p50 = percentileMs(sorted, 0.50);
        double p95 = percentileMs(sorted, 0.95);
        double p99 = percentileMs(sorted, 0.99);
        double max = sorted.length == 0 ? 0.0 : sorted[sorted.length - 1] / 1_000_000.0;
        double rps = (sorted.length * 1_000_000_000.0) / Math.max(1L, wallNanos);
        return new BenchmarkResult(name, users, sorted.length, errors, p50, p95, p99, max, rps);
    }

    private double percentileMs(long[] sortedNanos, double q) {
        if (sortedNanos.length == 0) {
            return 0.0;
        }
        int idx = Math.min(sortedNanos.length - 1, (int) Math.ceil(q * sortedNanos.length) - 1);
        return sortedNanos[Math.max(0, idx)] / 1_000_000.0;
    }

    private record BenchmarkResult(
            String name,
            int concurrency,
            int requests,
            int errors,
            double p50Ms,
            double p95Ms,
            double p99Ms,
            double maxMs,
            double throughputRps) {
        String format() {
            return String.format(
                    "%s|users=%d|reqs=%d|err=%d|p50=%.2fms|p95=%.2fms|p99=%.2fms|max=%.2fms|rps=%.1f",
                    name, concurrency, requests, errors, p50Ms, p95Ms, p99Ms, maxMs, throughputRps);
        }
    }
}
