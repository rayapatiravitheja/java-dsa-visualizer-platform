package com.algoviz.sandbox;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.ByteArrayOutputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;
import javax.tools.JavaCompiler;
import javax.tools.ToolProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SeededChallengeHarnessCompatibilityTest {

    private record ChallengeCase(
            String slug,
            String methodSignature,
            String referenceSolution,
            List<SandboxModels.SandboxTestSpec> specs) {}

    private static final List<ChallengeCase> EXPANSION_CHALLENGES = List.of(
            new ChallengeCase(
                    "kmp-first-occurrence-java",
                    "int strStr(String haystack, String needle)",
                    """
                    public class Solution {
                        public int strStr(String haystack, String needle) {
                            return haystack.indexOf(needle);
                        }
                    }""",
                    List.of(
                            new SandboxModels.SandboxTestSpec(1, "hello|ll", "2", false),
                            new SandboxModels.SandboxTestSpec(2, "aaaaa|bba", "-1", false),
                            new SandboxModels.SandboxTestSpec(3, "ababcabcabababd|ababd", "10", true),
                            new SandboxModels.SandboxTestSpec(4, "algorithm|alg", "0", true))),
            new ChallengeCase(
                    "reverse-sequence-java",
                    "int[] reverseArray(int[] nums)",
                    """
                    public class Solution {
                        public int[] reverseArray(int[] nums) {
                            int l = 0, r = nums.length - 1;
                            while (l < r) {
                                int tmp = nums[l];
                                nums[l++] = nums[r];
                                nums[r--] = tmp;
                            }
                            return nums;
                        }
                    }""",
                    List.of(
                            new SandboxModels.SandboxTestSpec(1, "1,2,3,4", "[4,3,2,1]", false),
                            new SandboxModels.SandboxTestSpec(2, "10,20", "[20,10]", false),
                            new SandboxModels.SandboxTestSpec(3, "7", "[7]", true),
                            new SandboxModels.SandboxTestSpec(4, "", "[]", true))),
            new ChallengeCase(
                    "next-greater-element-java",
                    "int[] nextGreaterRight(int[] nums)",
                    """
                    import java.util.*;
                    public class Solution {
                        public int[] nextGreaterRight(int[] nums) {
                            int[] ans = new int[nums.length];
                            Arrays.fill(ans, -1);
                            Deque<Integer> stack = new ArrayDeque<>();
                            for (int i = 0; i < nums.length; i++) {
                                while (!stack.isEmpty() && nums[stack.peek()] < nums[i]) {
                                    ans[stack.pop()] = nums[i];
                                }
                                stack.push(i);
                            }
                            return ans;
                        }
                    }""",
                    List.of(
                            new SandboxModels.SandboxTestSpec(1, "2,1,2,4,3", "[4,2,4,-1,-1]", false),
                            new SandboxModels.SandboxTestSpec(2, "4,3,2,1", "[-1,-1,-1,-1]", false),
                            new SandboxModels.SandboxTestSpec(3, "1,3,2,4", "[3,4,4,-1]", true),
                            new SandboxModels.SandboxTestSpec(4, "5", "[-1]", true))),
            new ChallengeCase(
                    "network-reachability-bfs-java",
                    "int shortestHopCount(int n, int[] fromNodes, int[] toNodes, int src, int dst)",
                    """
                    import java.util.*;
                    public class Solution {
                        public int shortestHopCount(int n, int[] fromNodes, int[] toNodes, int src, int dst) {
                            if (src == dst) return 0;
                            List<List<Integer>> adj = new ArrayList<>();
                            for (int i = 0; i < n; i++) adj.add(new ArrayList<>());
                            for (int i = 0; i < fromNodes.length; i++) {
                                adj.get(fromNodes[i]).add(toNodes[i]);
                                adj.get(toNodes[i]).add(fromNodes[i]);
                            }
                            int[] dist = new int[n];
                            Arrays.fill(dist, -1);
                            dist[src] = 0;
                            Queue<Integer> q = new ArrayDeque<>();
                            q.offer(src);
                            while (!q.isEmpty()) {
                                int u = q.poll();
                                for (int v : adj.get(u)) {
                                    if (dist[v] == -1) {
                                        dist[v] = dist[u] + 1;
                                        if (v == dst) return dist[v];
                                        q.offer(v);
                                    }
                                }
                            }
                            return -1;
                        }
                    }""",
                    List.of(
                            new SandboxModels.SandboxTestSpec(1, "4|0,1,2|1,2,3|0|3", "3", false),
                            new SandboxModels.SandboxTestSpec(2, "4|0,1|1,2|0|3", "-1", false),
                            new SandboxModels.SandboxTestSpec(3, "5|0,0,1,2,3|1,2,3,4,4|0|4", "2", true),
                            new SandboxModels.SandboxTestSpec(4, "3|0|1|2|2", "0", true))),
            new ChallengeCase(
                    "lcs-length-java",
                    "int longestCommonSubsequence(String text1, String text2)",
                    """
                    public class Solution {
                        public int longestCommonSubsequence(String text1, String text2) {
                            int m = text1.length(), n = text2.length();
                            int[][] dp = new int[m + 1][n + 1];
                            for (int i = 1; i <= m; i++) {
                                for (int j = 1; j <= n; j++) {
                                    if (text1.charAt(i - 1) == text2.charAt(j - 1)) {
                                        dp[i][j] = 1 + dp[i - 1][j - 1];
                                    } else {
                                        dp[i][j] = Math.max(dp[i - 1][j], dp[i][j - 1]);
                                    }
                                }
                            }
                            return dp[m][n];
                        }
                    }""",
                    List.of(
                            new SandboxModels.SandboxTestSpec(1, "abcde|ace", "3", false),
                            new SandboxModels.SandboxTestSpec(2, "abc|def", "0", false),
                            new SandboxModels.SandboxTestSpec(3, "ABCBDAB|BDCABA", "4", true),
                            new SandboxModels.SandboxTestSpec(4, "aggtab|gxtxayb", "4", true))),
            new ChallengeCase(
                    "knapsack-max-value-java",
                    "int knapsackMaxValue(int[] weights, int[] values, int capacity)",
                    """
                    public class Solution {
                        public int knapsackMaxValue(int[] weights, int[] values, int capacity) {
                            int[] dp = new int[capacity + 1];
                            for (int i = 0; i < weights.length; i++) {
                                for (int w = capacity; w >= weights[i]; w--) {
                                    dp[w] = Math.max(dp[w], values[i] + dp[w - weights[i]]);
                                }
                            }
                            return dp[capacity];
                        }
                    }""",
                    List.of(
                            new SandboxModels.SandboxTestSpec(1, "1,3,4,5|1,4,5,7|7", "9", false),
                            new SandboxModels.SandboxTestSpec(2, "2,3,4|3,4,5|5", "7", false),
                            new SandboxModels.SandboxTestSpec(3, "5,6|10,12|4", "0", true),
                            new SandboxModels.SandboxTestSpec(4, "1,2,3|10,15,40|6", "65", true))),
            new ChallengeCase(
                    "count-n-queens-java",
                    "int totalNQueens(int n)",
                    """
                    public class Solution {
                        public int totalNQueens(int n) {
                            return dfs(0, n, new boolean[n], new boolean[2 * n], new boolean[2 * n]);
                        }
                        private int dfs(int r, int n, boolean[] cols, boolean[] d1, boolean[] d2) {
                            if (r == n) return 1;
                            int count = 0;
                            for (int c = 0; c < n; c++) {
                                int id1 = r - c + n, id2 = r + c;
                                if (cols[c] || d1[id1] || d2[id2]) continue;
                                cols[c] = d1[id1] = d2[id2] = true;
                                count += dfs(r + 1, n, cols, d1, d2);
                                cols[c] = d1[id1] = d2[id2] = false;
                            }
                            return count;
                        }
                    }""",
                    List.of(
                            new SandboxModels.SandboxTestSpec(1, "4", "2", false),
                            new SandboxModels.SandboxTestSpec(2, "1", "1", false),
                            new SandboxModels.SandboxTestSpec(3, "5", "10", true),
                            new SandboxModels.SandboxTestSpec(4, "6", "4", true))),
            new ChallengeCase(
                    "single-number-xor-java",
                    "int singleNumber(int[] nums)",
                    """
                    public class Solution {
                        public int singleNumber(int[] nums) {
                            int xor = 0;
                            for (int x : nums) xor ^= x;
                            return xor;
                        }
                    }""",
                    List.of(
                            new SandboxModels.SandboxTestSpec(1, "4,1,2,1,2", "4", false),
                            new SandboxModels.SandboxTestSpec(2, "2,2,1", "1", false),
                            new SandboxModels.SandboxTestSpec(3, "7", "7", true),
                            new SandboxModels.SandboxTestSpec(4, "-3,5,-3,9,5", "9", true))),
            new ChallengeCase(
                    "count-primes-sieve-java",
                    "int countPrimes(int n)",
                    """
                    public class Solution {
                        public int countPrimes(int n) {
                            if (n <= 2) return 0;
                            boolean[] composite = new boolean[n];
                            for (int p = 2; p * p < n; p++) {
                                if (!composite[p]) {
                                    for (int m = p * p; m < n; m += p) composite[m] = true;
                                }
                            }
                            int count = 0;
                            for (int i = 2; i < n; i++) if (!composite[i]) count++;
                            return count;
                        }
                    }""",
                    List.of(
                            new SandboxModels.SandboxTestSpec(1, "10", "4", false),
                            new SandboxModels.SandboxTestSpec(2, "0", "0", false),
                            new SandboxModels.SandboxTestSpec(3, "2", "0", true),
                            new SandboxModels.SandboxTestSpec(4, "30", "10", true))));

    @Test
    void allExpansionChallengesCompileAndPassAllTestsWithHarness(@TempDir Path tempDir) throws Exception {
        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        for (ChallengeCase challenge : EXPANSION_CHALLENGES) {
            Path workDir = tempDir.resolve(challenge.slug());
            Files.createDirectories(workDir);

            String runnerSource = JavaChallengeHarnessGenerator.generateRunnerSource(challenge.methodSignature());
            Path solFile = workDir.resolve("Solution.java");
            Path runnerFile = workDir.resolve("_AlgoVizRunner.java");
            Files.writeString(solFile, challenge.referenceSolution(), StandardCharsets.UTF_8);
            Files.writeString(runnerFile, runnerSource, StandardCharsets.UTF_8);

            ByteArrayOutputStream compilerErr = new ByteArrayOutputStream();
            int rc = compiler.run(
                    null, null, compilerErr, "-d", workDir.toString(), solFile.toString(), runnerFile.toString());
            assertEquals(0, rc, challenge.slug() + " failed compilation: " + compilerErr);

            String nonce = TrustedChallengeEvaluator.generateNonce();
            String stdinData = JavaChallengeHarnessGenerator.encodeRunnerInput(nonce, challenge.specs());

            Process process = new ProcessBuilder("java", "-cp", workDir.toString(), "_AlgoVizRunner").start();
            try (OutputStream os = process.getOutputStream()) {
                os.write(stdinData.getBytes(StandardCharsets.UTF_8));
            }
            boolean finished = process.waitFor(5000, TimeUnit.MILLISECONDS);
            assertEquals(true, finished, challenge.slug() + " timed out");
            int exitCode = process.exitValue();
            String stdout = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            String stderr = new String(process.getErrorStream().readAllBytes(), StandardCharsets.UTF_8);

            SandboxModels.SandboxResultMessage result = TrustedChallengeEvaluator.evaluate(
                    null, nonce, challenge.specs(), stdout, stderr, exitCode, false, 15L);
            assertEquals(
                    SandboxModels.ExecutionStatus.COMPLETED,
                    result.status(),
                    challenge.slug() + " unexpected status: " + result.verdictSummary());
            assertEquals("ACCEPTED", result.verdictSummary().get("verdict"), challenge.slug());
            assertEquals(challenge.specs().size(), result.verdictSummary().get("passedTests"), challenge.slug());
        }
    }
}
