# AlgoViz Java — Complete Platform Upgrade Design Spec

**Date:** 2026-12-13  
**Base Branch:** `main` (`695912d`)  
**Scope:** End-to-end execution of all 9 architectural, learning-depth, UX, live-sandbox, benchmark, and documentation improvements identified across `backend/`, `sandbox-worker/`, `frontend/`, `deploy`/Docker, and `docs/`.

---

## 1. Goals & Architecture Principles

1. **Interactive Depth Across Top Algorithmic Paradigms:** Upgrade `VisualizerPage` with 3 specialized renderers (`DpGridRenderer`, `StringPatternRenderer`, `BacktrackingBoardRenderer`) and 9 flagship live `TraceGenerator`s across Strings (`kmp-pattern-matching`, `rabin-karp`, `z-algorithm`), 2D Dynamic Programming (`zero-one-knapsack`, `longest-common-subsequence`, `edit-distance`), and Backtracking (`n-queens`, `subsets-generation`, `permutations-generation`), expanding live visualizers from `30` to **`39`**.
2. **Full 14-Category LMS & RAG Coverage:** Expand `CurriculumSeedRunner` beyond 2 topics so all 14 categories are represented in published courses, lessons (linked to visualizers), runnable Java coding challenges (with hidden test cases), and MCQ assessments, while indexing all `209` `catalog.json` entries into `rag_knowledge_chunks` for grounded AI Tutor citations.
3. **Frontend Performance & State Safety:** Split route bundles via `React.lazy` + `<Suspense>` in `App.tsx`, and sync `location.state?.sourceCode` in `JavaSandboxPage.tsx` on navigation updates even if `/sandbox` is already mounted.
4. **Live Sandbox Verification, Benchmark & Docs Parity:** Run live containerized Java sandbox & challenge grading checks against `algoviz-sandbox-worker`, expand `Step17EmpiricalBenchmarkTest` to all `39` generators, and synchronize `API_SPECIFICATION.yaml`, `PERFORMANCE_BENCHMARK_REPORT.md`, `USER_MANUAL.md`, and `TEST_REPORT.md`.

---

## 2. Backend Changes

### 2.1 `TraceRequest` Additive Contract (`AlgorithmModuleService` & `API_SPECIFICATION.yaml`)
- Add 3 optional, backward-compatible fields to `AlgorithmModuleService.TraceRequest`:
  - `@Size(max = 64) String textInput`
  - `@Size(max = 32) String patternInput`
  - `@Size(min = 1, max = 30) List<@Min(0) @Max(9999) Integer> valuesInput`
- Preserve existing JSON constructor/compatibility (`{ arrayInput, targetValue, graphInput }`) so existing callers and tests remain 100% valid.
- Update `AlgorithmServiceImpl.buildTraceCacheKey` to incorporate `textInput`, `patternInput`, and `valuesInput` deterministically.
- Update `docs/API_SPECIFICATION.yaml` (`TraceRequest` schema) and verify parity via `OpenApiContractParityTest`.

### 2.2 Nine New `TraceGenerator`s (`30 -> 39`)
Every generator returns immutable snapshots, bounds `activeLine` within `[1, CODE.lines().length]`, enforces `MAX_STEPS = 1000`, and ends with `TraceOperationType.DONE`:
1. **Strings (`Category 3`, `StringPatternRenderer` snapshot schema `{ text, pattern, textIndex, patternIndex, patternOffset, matchedIndices, auxArray, auxLabel }`):**
   - `kmp-pattern-matching`: builds LPS array (`auxArray`), animates prefix/suffix shifts & matches.
   - `rabin-karp`: rolling polynomial hash comparisons (`hashText`, `hashPattern` in `variables`), collision checks, match indices.
   - `z-algorithm`: concatenated `pattern + "$" + text` Z-box window `[L, R]` (`auxArray` = Z values) & matches.
   *(Default: `textInput: "ababcabcabababd"`, `patternInput: "ababd"`.)*
2. **2D Dynamic Programming (`Category 8`, `DpGridRenderer` snapshot schema `{ grid, rowLabels, colLabels, activeCell, dependencyCells, highlightedCells, mode }`):**
   - `zero-one-knapsack`: `arrayInput` (weights, default `[1, 3, 4, 5]`), `valuesInput` (values, default `[1, 4, 5, 7]`), `targetValue` (capacity `0..15`, default `7`). Traces cell dependencies `(i-1, w)` vs `(i-1, w-wt[i-1])`.
   - `longest-common-subsequence`: `textInput` (default `"ABCBDAB"`, max len `12`), `patternInput` (default `"BDCABA"`, max len `12`).
   - `edit-distance`: `textInput` (default `"HORSE"`, max len `12`), `patternInput` (default `"ROS"`, max len `12`).
3. **Backtracking (`Category 10`, `BacktrackingBoardRenderer` snapshot schema):**
   - `n-queens`: `targetValue` (`1..6`, default `4`) -> `{ board: number[][], row: number, col: number, conflicts: number[][], solutionsCount: number }`.
   - `subsets-generation`: `arrayInput` (`1..4` elements, default `[1, 2, 3]`) -> `{ candidates: number[], path: number[], index: number, solutions: number[][], action: string }`.
   - `permutations-generation`: `arrayInput` (`1..4` elements, default `[1, 2, 3]`) -> `{ candidates: number[], path: number[], used: boolean[], solutions: number[][], action: string }`.

*(Existing `TreeRenderer`, `GraphRenderer`, `LinearStructureRenderer`, `ArrayBarRenderer`, and their `30` generators remain completely unchanged.)*

### 2.3 Full 14-Category Curriculum Expansion & 209-Entry RAG Indexing
- **Structured Seed Resource (`backend/src/main/resources/curriculum/curriculum-expansion.json`):** Loaded deterministically alongside the existing `java-dsa-foundations` course/topics/lessons/challenges/quizzes in `CurriculumSeedRunner`.
- **Two Additional Progression Courses (idempotent upserts):**
  - `java-dsa-core-structures` (`INTERMEDIATE`, sortOrder `2`): topics & published lessons for Strings (`kmp-pattern-matching`), Linked Lists (`linked-list`), Stacks & Queues (`monotonic-stack`), Trees (`bst`), and Graphs (`dijkstra`), plus runnable Coding Challenges using `JavaChallengeHarnessGenerator`-supported parameter types (`int`, `long`, `double`, `boolean`, `String`, `int[]`, `long[]`, `String[]`, `List<Integer>`, `List<String>`) — e.g., `kmp-first-occurrence-java` (`int strStr(String haystack, String needle)`), `reverse-sequence-java` (`int[] reverseListValues(int[] headValues)`), `network-reachability-bfs-java` (`int shortestHopCount(int n, int[] fromNodes, int[] toNodes, int src, int dst)`) — and Topic MCQ Quizzes.
  - `java-dsa-algorithmic-paradigms` (`ADVANCED`, sortOrder `3`): topics & published lessons covering Dynamic Programming (`longest-common-subsequence`), Greedy (`activity-selection`), Backtracking (`n-queens`), Bit Manipulation (`single-number-xor`), Mathematical (`sieve-of-eratosthenes`), Computational Geometry (`graham-scan`), and Concurrency (`blocking-queue-producer-consumer`), plus runnable Coding Challenges (`lcs-length-java` `int lcsLength(String a, String b)`, `count-n-queens-java` `int countNQueens(int n)`, `single-number-xor-java` `int singleNumber(int[] nums)`, `count-primes-sieve-java` `int countPrimes(int n)`) and Topic MCQ Quizzes.
- **209-Entry RAG Grounding (`CurriculumSeedRunner`):**
  - Keep all `17` deep `curriculum/rag/*.md` docs loaded first (`seedStandaloneRagCorpus()`).
  - Inject `AlgorithmCatalogLoader` via an `@Autowired` 5-arg constructor on `CurriculumSeedRunner` (preserving the existing 4-arg constructor as delegating cleanly for unit tests) to index concise grounded RAG documents (`# <Name>`, category, sub-category, complexity, purpose, `javaNote`) for every `catalog.json` entry without an existing deep markdown file.
  - Verify `LearningServiceImpl.searchRagContext(...)` resolves grounded RAG excerpts across all categories & newly added visualizers.

---

## 3. Frontend Changes

1. **3 New Interactive Renderers (`frontend/src/features/visualizer/renderers/`):**
   - `DpGridRenderer.tsx`: accessible matrix table with row/column headers, active cell ring, dependency cell highlights, and solution/reconstruction cell highlights.
   - `StringPatternRenderer.tsx`: aligned character cells for `text` and `pattern` sliding offset, character match/mismatch highlighting, matched indices summary, and optional auxiliary array strip (`LPS` / `Z`).
   - `BacktrackingBoardRenderer.tsx`: renders chessboard grid + queen placement / conflict markers for `n-queens`, or current decision path / candidate availability / collected solutions list for `subsets-generation` / `permutations-generation`.
2. **`VisualizerPage.tsx` Dynamic Inputs & Renderer Selection:**
   - Extend `defaultInput`-driven input bar with `textInput` + `patternInput` inputs (for String / 2D DP slugs) and optional `valuesInput` (comma-separated integers paired with `arrayInput` for 0/1 Knapsack).
   - Route snapshot shape in `renderVisualizationCanvas()` cleanly:
     - `'grid' in snapshot` -> `<DpGridRenderer />`
     - `'text' in snapshot && 'pattern' in snapshot` -> `<StringPatternRenderer />`
     - `'board' in snapshot || 'solutions' in snapshot` -> `<BacktrackingBoardRenderer />`
     - Existing `TreeRenderer`, `GraphRenderer`, `LinearStructureRenderer`, and `ArrayBarRenderer` checks preserved.
3. **Route-Level Code Splitting (`App.tsx`) & Sandbox State Sync (`JavaSandboxPage.tsx`):**
   - Use `React.lazy(...)` for heavy feature pages (`/visualizer`, `/ds-lab`, `/sandbox`, `/instructor`, `/admin`, `/challenges/:slug`, `/analytics`, `/lessons/:slug`, etc.) inside a clean `<Suspense>` fallback wrapper.
   - Add a `useEffect` in `JavaSandboxPage.tsx` syncing `location.state?.sourceCode` into editor state when navigating cleanly with new code even if already mounted.

---

## 4. Verification, Live Sandbox, Benchmark & Docs

1. **Verify `_AlgoVizRunner` Supported Types Before Finalizing Challenge Signatures:** Inspect `sandbox-worker` harness parsing so every new seeded challenge compiles and grades cleanly inside real Java 21 containers (`COMPLETED` / `ACCEPTED` on reference solutions, `WRONG_ANSWER` on wrong output).
2. **Benchmark & Docs Sync:**
   - Expand `Step17EmpiricalBenchmarkTest.java` to inject/benchmark all `39` generators.
   - Update `docs/PERFORMANCE_BENCHMARK_REPORT.md`, `docs/USER_MANUAL.md` (`Browse Categories (14)`, `39` live traces, 3 courses), `docs/TEST_REPORT.md`, and `docs/API_SPECIFICATION.yaml`.
3. **Full Verification & Live Stack Smoke Check:**
   - `backend`: `.\mvnw.cmd -B spotless:check checkstyle:check test`
   - `sandbox-worker`: `.\mvnw.cmd -B spotless:check checkstyle:check test`
   - `frontend`: `npm run format:check && npm run lint && npm run typecheck && npm test && npm run build && npm run test:e2e`
   - Rebuild Docker Compose (`backend`, `frontend`, `sandbox-worker` + `algoviz-java-runtime:21` verified), run live SQL & API smoke checks (`3` courses, `209` catalog algorithms, `39` live traces, `>= 209` RAG entries, AND real freeform + coding challenge submission through `algoviz-sandbox-worker`).
