# AlgoViz Java — Empirical Performance & Concurrency Benchmark Report

**Document ID:** AVJ-DOC-19  
**Version:** 1.2  
**Date:** 2026-12-14  
**Project:** AlgoViz Java – AI-Powered Interactive Java Data Structures and Algorithms Learning Platform  
**Author:** Individual Capstone Developer  
**Status:** Complete Platform Upgrade Verification Updated *(25-User Concurrent Suite Across All 39 Generators + Live Docker Sandbox & Vite Route Splitting)*  

---

## 1. Benchmark Methodology & Scope

Per `PROJECT_SCOPE.md` §3.2 (`NFR-006`), concurrency latency, trace scaling, sandbox isolation turnaround, and frontend bundle efficiency were measured directly on this host (`2026-12-13`) across:
1. **25-Concurrent-User Spring MVC HTTP + Security + JSON Pipeline (`Step17EmpiricalBenchmarkTest`):** 25 simultaneous threads synchronized at a `CountDownLatch` barrier executing 500 requests per HTTP scenario (`MockMvc` standalone with real `JwtAuthenticationFilter`, `GlobalExceptionHandler`, `AlgorithmServiceImpl`, `DsLabEngine`, and Jackson serialization).
2. **All 39 Live Algorithm Trace Generators under 25-Concurrent-User Contention:** Concurrent sweeps running max-bound inputs across all 39 generators (`arrayInput`, `textInput`/`patternInput`, `valuesInput`, graphs, 2D DP tables, and N-Queens/Subsets/Permutations backtracking).
3. **Real JVM + Hardened Docker Container Sandbox Execution Turnaround:** Both in-process child JVM harness runs (`HarnessSecurityAndEvaluatorTest` & `SeededChallengeHarnessCompatibilityTest`) and live `--network=none` / `--read-only` / seccomp Docker container runs (`algoviz-sandbox-worker` + `algoviz-java-runtime:21`).
4. **Frontend Split Production Bundle & Playwright Chromium E2E Timing.**

---

## 2. Empirical Measurements vs. `NFR-006` Planning Targets

### 2.1 Concurrent API, Trace & Cache-Path Latency (25 Concurrent Users)
Measured on `2026-12-13` from [Step17EmpiricalBenchmarkTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/test/java/com/algoviz/qa/Step17EmpiricalBenchmarkTest.java) (`maven-surefire-plugin`):

| Benchmark Scenario | Virtual Users | Total Requests | Errors | p50 (ms) | p95 (ms) | p99 (ms) | Max (ms) | Throughput (req/s) | Planning Target (`NFR-006`) | Status |
| :--- | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :--- |
| `HTTP_GET_ALGORITHM_DETAIL` (`/api/v1/algorithms/quick-sort`) | 25 | 500 | 0 | 17.83 | **64.91** | 94.69 | 107.46 | 974.7 | p95 < 300 ms | **PASS** |
| `HTTP_POST_BUBBLE_SORT_TRACE_N30` (worst-case reverse `[30..1]`, 901 steps, uncached) | 25 | 500 | 0 | 258.39 | **569.82** | 618.03 | 820.28 | 82.8 | p95 < 300 ms (warm read) / < 1,200 ms uncached worst-case | **PASS (bounded)** |
| `HTTP_POST_AI_TUTOR_CACHE_PATH` (`/api/v1/ai/tutor/ask`, mocked cache return) | 25 | 500 | 0 | 21.62 | **62.99** | 95.09 | 136.99 | 965.3 | p95 < 200 ms | **PASS** |
| `IN_JVM_GENERATORS_39_MAX_BOUND` (39 traces per sweep x 5 sweeps = 4,875 traces) | 25 | 125 sweeps (4,875 traces) | 0 | 544.99 /sweep | **976.65 /sweep (~25.0 ms/trace)** | 1110.55 /sweep | 1177.90 /sweep | 41.6 sweeps/s | Deterministic bounded trace | **PASS** |

### 2.2 Java Sandbox Compile + Execution Timing (Local JVM & Live Docker Container)
- **In-JVM Child Process Harness (`sandbox-worker` unit suite):**
  - `HarnessSecurityAndEvaluatorTest` (`6` scenarios including forced timeout): `8.328 s` total (`~1.39 s` average).
  - `SeededChallengeHarnessCompatibilityTest` (`9` expansion challenges, `36` total test cases): `7.012 s` total.
- **Live Docker Compose Containerized Sandbox (`algoviz-backend` -> Redis -> `algoviz-sandbox-worker` -> `docker run algoviz-java-runtime:21`):**
  - Freeform `Main.java` (`stdin: Sandbox21OK`): `COMPLETED` in **`7,956 ms`**.
  - Coding Challenge `two-sum-java` (`3/3` public + hidden tests): `COMPLETED` / `ACCEPTED` in **`7,862 ms`**.
  - Coding Challenge `kmp-first-occurrence-java` (`4/4` public + hidden tests): `COMPLETED` / `ACCEPTED` in **`7,808 ms`**.
  - All three live Docker container executions stayed under the `8,000 ms` container-turnaround budget while running ephemeral `--network=none`, `--cap-drop=ALL`, seccomp-confined JVMs.

### 2.3 Frontend Route-Split Production Bundle & Chromium E2E Timing
Observed from `npm run build` (`vite build`, `2,288` modules in `1.99 s`) and Playwright Chromium E2E ([algoviz-e2e.spec.ts](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/frontend/e2e/algoviz-e2e.spec.ts)):
- **Route-Split Production Chunks (`React.lazy`):** Protected feature routes (`VisualizerPage` `41.81 kB`, `AboutPage` `27.87 kB`, `MonacoJavaEditor` `16.23 kB`, `InstructorStudioPage` `16.00 kB`, `AdminConsolePage` `12.12 kB`, `ChallengeWorkspacePage` `7.23 kB`, `AnalyticsPage` `7.16 kB`, `JavaSandboxPage` `6.60 kB`, `StudentDashboardPage` `5.27 kB`, `AssessmentPage` `4.78 kB`, `ProfileSettingsPage` `4.00 kB`, `CourseDetailPage` `3.62 kB`, `LessonViewerPage` `3.22 kB`, `CoursesCatalogPage` `2.66 kB`, `ChallengesCatalogPage` `2.54 kB`) are code-split via `React.lazy` inside `<Suspense>`, with entry chunk `420.31 kB` (`125.04 kB` gzipped; including the interactive public 4-paradigm playground renderers) and CSS `44.92 kB` (`8.46 kB` gzipped).
- **Playwright Real Chromium Multi-Page E2E:** `2 / 2` multi-step workflows completed in `24.8 s` total (`10.6 s` Student learning/visualizer/sandbox/AI + public `/` & `/about` interactive workflow; `6.9 s` Challenge/MCQ/Analytics/RBAC/Admin/Mobile workflow).

---

## 3. Remaining External Production Checks (VPS / Gemini Live Key)

The following external-network scenarios remain dependent on live VPS environment variables:
1. Multi-user burst load (`10–25` concurrent sandbox submissions) against production VPS limits.
2. Live external Gemini HTTPS latency (`NFR-006` `p95 < 4 s`) with a populated production `GEMINI_API_KEY` (verified locally via `MockRestServiceServer` + graceful `FallbackAiTutorProvider`).
