# AlgoViz Java — Empirical Performance & Concurrency Benchmark Report

**Document ID:** AVJ-DOC-19  
**Version:** 1.0  
**Date:** 2026-12-10  
**Project:** AlgoViz Java – AI-Powered Interactive Java Data Structures and Algorithms Learning Platform  
**Author:** Individual Capstone Developer  
**Status:** Step 17 Measurement Updated *(Local JVM/WebMvc Scope Verified with Corrected n=30 Trace Input; Live Docker Stack Queued for VPS Verification)*  

---

## 1. Benchmark Methodology & Honest Scope Declaration

Per `PROJECT_SCOPE.md` §3.2 (`NFR-006`), planning latency and concurrency targets require empirical measurement during Step 17. Because Docker Desktop daemon (`//./pipe/dockerDesktopLinuxEngine`) and local Redis were unavailable on the Windows build workstation, Step 17 measured all execute-in-place subsystems empirically while explicitly separating container/external network measurements deferred to live Linux VPS deployment:

- **Benchmarked In-Place (Empirical, Uncontended Run):**
  1. **25-Concurrent-User Spring MVC HTTP + Security + JSON Pipeline (`Step17EmpiricalBenchmarkTest`):** 25 simultaneous threads synchronized at a `CountDownLatch` barrier executing 500 requests per HTTP scenario (`MockMvc` standalone with real `JwtAuthenticationFilter`, `GlobalExceptionHandler`, `AlgorithmServiceImpl`, `DsLabEngine`, and Jackson serialization, with database/Redis collaborators mocked at the repository/template boundary).
  2. **All 16 Algorithm Trace Generators under 25-Concurrent-User Contention:** Full worst/default trace sweeps across all P0/P1/P2 algorithms (`bubble-sort` through `dijkstra`).
  3. **Real JVM `javac` + `_AlgoVizRunner` Sandbox Grading Turnaround:** Timed child-process compilation and execution inside [HarnessSecurityAndEvaluatorTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/sandbox-worker/src/test/java/com/algoviz/sandbox/HarnessSecurityAndEvaluatorTest.java).
  4. **Frontend Vite Build & Chromium E2E User Journey Timing:** Measured bundle output and end-to-end headless browser execution via Playwright.

---

## 2. Empirical Measurements vs. `NFR-006` Planning Targets

### 2.1 Concurrent API, Trace & Cache-Path Latency (25 Concurrent Users)
Measured on `2026-12-10` from [Step17EmpiricalBenchmarkTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/test/java/com/algoviz/qa/Step17EmpiricalBenchmarkTest.java) (`maven-surefire-plugin`):

| Benchmark Scenario | Virtual Users | Total Requests | Errors | p50 (ms) | p95 (ms) | p99 (ms) | Max (ms) | Throughput (req/s) | Planning Target (`NFR-006`) | Status |
| :--- | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :--- |
| `HTTP_GET_ALGORITHM_DETAIL` (`/api/v1/algorithms/quick-sort`) | 25 | 500 | 0 | 22.89 | **94.60** | 116.72 | 164.98 | 794.2 | p95 < 300 ms | **PASS (local WebMvc scope)** |
| `HTTP_POST_BUBBLE_SORT_TRACE_N30` (worst-case reverse `[30..1]`, 901 steps, uncached) | 25 | 500 | 0 | 281.34 | **523.81** | 662.30 | 830.02 | 79.4 | p95 < 300 ms (warm read) / < 1,200 ms uncached worst-case ceiling | **BOUNDED (uncached n=30 CPU/JSON saturation)** |
| `HTTP_POST_AI_TUTOR_CACHE_PATH` (`/api/v1/ai/tutor/ask`, mocked cache return) | 25 | 500 | 0 | 39.58 | **111.32** | 171.37 | 187.99 | 549.5 | p95 < 200 ms | **PASS (local HTTP+JSON scope)** |
| `IN_JVM_ALL_16_GENERATORS_MAX_BOUND` (16 traces per sweep x 5 sweeps = 2,000 traces) | 25 | 125 sweeps (2,000 traces) | 0 | 118.94 /sweep | **222.49 /sweep (~13.9 ms/trace)** | 261.79 /sweep | 262.09 /sweep | 177.3 sweeps/s | Deterministic bounded trace | **PASS** |

**Engineering Observations from Benchmark:**
1. Fixing the benchmark request payload key from `"array"` to `"arrayInput"` verified true worst-case 30-element reverse-sorted `BubbleSort` execution (`totalSteps = 901`, `~435` comparisons/swaps per trace, ~360 KB JSON response) rather than the `n = 5` (`19`-step) fallback that previously reported `248.88 ms`. Under 25-thread simultaneous uncached CPU + Jackson serialization saturation on the single build JVM, `HTTP_POST_BUBBLE_SORT_TRACE_N30` measured `p95 = 523.81 ms` (`0` errors, `79.4 req/s`). Standard REST detail reads (`p95 = 94.60 ms`) and cached AI tutor reads (`p95 = 111.32 ms`) satisfy `NFR-006`, while warm Redis trace caching (`viz:trace:*` in [AlgorithmServiceImpl.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/main/java/com/algoviz/algorithm/service/AlgorithmServiceImpl.java), including `ops == null` short-circuiting when Redis is unavailable) bypasses trace recomputation on repeated inputs.
2. Keeping `maxInputSize = 30` (`BR-002`) bounds worst-case CPU + JSON payload size under concurrent bursts.

### 2.2 Local Java Compile + Harness Execution Timing
Observed in `sandbox-worker` [HarnessSecurityAndEvaluatorTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/sandbox-worker/src/test/java/com/algoviz/sandbox/HarnessSecurityAndEvaluatorTest.java):
- **Aggregate Elapsed Time (6 real-JVM compile + process runs, including a 300 ms forced-timeout case):** `5.773 s` total across 6 scenarios (`~0.96 s` average per full `ToolProvider.getSystemJavaCompiler()` + `ProcessBuilder` JVM execution + `TrustedChallengeEvaluator` verdict grading).
- *(Containerized `docker run` startup overhead and Redis queue round-trip remain to be timed on Linux VPS Docker Engine.)*

### 2.3 Frontend Production Bundle & Chromium E2E Timing
Observed from Vite production build and Playwright Chromium E2E ([algoviz-e2e.spec.ts](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/frontend/e2e/algoviz-e2e.spec.ts)):
- **Production Bundle:** `2,278` modules compiled in `1.38 s` -> JS `466.71 kB` (`133.75 kB` gzipped), CSS `34.93 kB` (`7.32 kB` gzipped).
- **Playwright Real Chromium Multi-Page E2E:** `2 / 2` multi-step workflows completed in `13.1 s` total (`3.3 s` Student learning/visualizer/sandbox/AI workflow; `4.9 s` Challenge/MCQ/Analytics/RBAC/Admin/Instructor/Mobile workflow).

---

## 3. Deferred Live-Stack Measurements (Linux VPS Post-Deploy)

The following network/container-dependent targets from `NFR-006` require live multi-container infrastructure and are validated against the live Docker Compose VPS stack in Step 18:
1. Full end-to-end PostgreSQL 16 + Redis 7 query/cache hit latencies (`GET /api/v1/courses/{slug}`, PostgreSQL `rag_knowledge_chunks` GIN FTS query, `ai:cache:*` Redis hit).
2. End-to-end `POST /api/v1/executions` -> `sandbox-worker` -> `docker run algoviz-java-runtime:21` container spawn + teardown turnaround under `SANDBOX_MAX_CONCURRENT=2` against 10–25 concurrent submissions (`target p95 < 8 s`).
3. Live external Gemini API HTTPS latency (`target p95 < 4 s` uncached) and verified `429` / cooldown fallback switchover latency.
