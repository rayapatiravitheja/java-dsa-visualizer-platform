# Complete Platform Upgrade Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use `superpowers:subagent-driven-development` to implement this plan task-by-task cleanly in an isolated worktree. Steps check off (`- [ ]` -> `- [x]`) as verified.

**Goal:** Upgrade AlgoViz Java across all 9 improvement areas: 3 specialized visualizers + 9 flagship trace generators (`30 -> 39`), full 14-category LMS curriculum (`3` courses + lessons + challenges + quizzes), 209-entry RAG indexing, React route code-splitting + sandbox navigation state sync, live containerized sandbox challenge verification, and full benchmark/doc alignment.

**Architecture:** Additive nullable fields on `TraceRequest` (`textInput`, `patternInput`, `valuesInput`) preserve 100% compatibility; 9 new `TraceGenerator` beans power `StringPatternRenderer`, `DpGridRenderer`, and `BacktrackingBoardRenderer`; `CurriculumSeedRunner` loads a curated JSON expansion bundle alongside `catalog.json` RAG indexing; `App.tsx` lazy-loads heavy feature pages.

---

### Task 1: Extend `TraceRequest` Contract, Cache Keys, OpenAPI & TypeScript Types

**Files:**
- Modify: `backend/src/main/java/com/algoviz/algorithm/api/AlgorithmModuleService.java`
- Modify: `backend/src/main/java/com/algoviz/algorithm/service/AlgorithmServiceImpl.java`
- Modify: `backend/src/test/java/com/algoviz/algorithm/service/AlgorithmServiceTest.java`
- Modify: `docs/API_SPECIFICATION.yaml`
- Modify: `frontend/src/types/api.ts`

- [ ] **Step 1: Extend `TraceRequest` with nullable `textInput`, `patternInput`, `valuesInput` + 3-arg delegating constructor**
  Keep 3-arg calls intact; add validation (`@Size(max = 64) String textInput`, `@Size(max = 32) String patternInput`, `@Size(min = 1, max = 30) List<@Min(0) @Max(9999) Integer> valuesInput`).
- [ ] **Step 2: Update `AlgorithmServiceImpl.buildTraceCacheKey` & `OpenAPI` / TypeScript contracts**
  Include `textInput`, `patternInput`, and `valuesInput` in cache key generation; sync `TraceRequest` in `docs/API_SPECIFICATION.yaml` and `frontend/src/types/api.ts`.
- [ ] **Step 3: Add unit test verifying 3-arg compatibility and distinct cache keys for string/values inputs**
  Run `.\mvnw.cmd -B spotless:check checkstyle:check test` in `backend/`.

---

### Task 2: Category 3 String Pattern Trace Generators (`kmp-pattern-matching`, `rabin-karp`, `z-algorithm`)

**Files:**
- Create: `backend/src/main/java/com/algoviz/algorithm/trace/StringTraceSupport.java` (shared text/pattern validation, default input helpers, immutable snapshot builder)
- Create: `backend/src/main/java/com/algoviz/algorithm/trace/KmpTraceGenerator.java`
- Create: `backend/src/main/java/com/algoviz/algorithm/trace/RabinKarpTraceGenerator.java`
- Create: `backend/src/main/java/com/algoviz/algorithm/trace/ZAlgorithmTraceGenerator.java`
- Modify: `backend/src/test/java/com/algoviz/algorithm/trace/AlgorithmTraceEngineTest.java`
- Modify: `backend/src/test/java/com/algoviz/algorithm/service/AlgorithmCatalogAndServiceTest.java` & `AlgorithmControllerTest.java` (point `422 TRACE_NOT_SUPPORTED` assertions to reference-only `tim-sort` / `aho-corasick` now that `kmp-pattern-matching` is live!)

- [ ] **Step 1: Implement shared `StringTraceSupport` and the 3 Category 3 `TraceGenerator`s**
  Emit `{ text, pattern, textIndex, patternIndex, patternOffset, matchedIndices, auxArray, auxLabel }` snapshots; validate blank/oversized `textInput`/`patternInput`.
- [ ] **Step 2: Add comprehensive `AlgorithmTraceEngineTest` cases (match, no-match, multiple occurrences, bounds, `DONE`) + update `422` tests to `tim-sort`**
  Run `.\mvnw.cmd -B spotless:check checkstyle:check test` in `backend/`.

---

### Task 3: Category 8 2D DP & Category 10 Backtracking Generators (`33 -> 39`) & Full Benchmark

**Files:**
- Create: `backend/src/main/java/com/algoviz/algorithm/trace/ZeroOneKnapsackTraceGenerator.java`
- Create: `backend/src/main/java/com/algoviz/algorithm/trace/LongestCommonSubsequenceTraceGenerator.java`
- Create: `backend/src/main/java/com/algoviz/algorithm/trace/EditDistanceTraceGenerator.java`
- Create: `backend/src/main/java/com/algoviz/algorithm/trace/NQueensTraceGenerator.java`
- Create: `backend/src/main/java/com/algoviz/algorithm/trace/SubsetsTraceGenerator.java`
- Create: `backend/src/main/java/com/algoviz/algorithm/trace/PermutationsTraceGenerator.java`
- Modify: `backend/src/test/java/com/algoviz/algorithm/trace/AlgorithmTraceEngineTest.java`
- Modify: `backend/src/test/java/com/algoviz/qa/Step17EmpiricalBenchmarkTest.java` (inject/benchmark all `39` Spring generators!)

- [ ] **Step 1: Implement the 3 Category 8 2D DP generators**
  Emit immutable `grid`, `rowLabels`, `colLabels`, `activeCell`, `dependencyCells`, `highlightedCells`, and `mode`.
- [ ] **Step 2: Implement the 3 Category 10 Backtracking generators**
  Emit `{ board, row, col, conflicts, solutionsCount }` for `n-queens` (`1..6`) and `{ candidates, path, used, solutions, action }` for `subsets-generation` (`1..4`) and `permutations-generation` (`1..4`).
- [ ] **Step 3: Add JUnit 5 trace verification + update `Step17EmpiricalBenchmarkTest` for all `39` generators**
  Run `.\mvnw.cmd -B spotless:check checkstyle:check test` in `backend/`.

---

### Task 4: Full 14-Category LMS Curriculum & 209-Entry RAG Grounding

**Files:**
- Create: `backend/src/main/resources/curriculum/curriculum-expansion.json`
- Create: `backend/src/main/java/com/algoviz/learning/seed/CurriculumExpansionLoader.java`
- Modify: `backend/src/main/java/com/algoviz/learning/seed/CurriculumSeedRunner.java`
- Modify: `backend/src/test/java/com/algoviz/learning/seed/CurriculumSeedRunnerTest.java`
- Create/Modify: Seeded challenge signature/solution harness verification test (`backend` / `sandbox-worker`)

- [ ] **Step 1: Create `curriculum-expansion.json` covering all remaining 12 categories**
  Define `java-dsa-core-structures` (`INTERMEDIATE`) and `java-dsa-algorithmic-paradigms` (`ADVANCED`) with published Topics, `12+` Lessons linked to real visualizers, `6+` Coding Challenges using strictly `JavaChallengeHarnessGenerator`-supported types (`int`, `long`, `double`, `boolean`, `String`, `int[]`, `long[]`, `String[]`, `List<Integer>`, `List<String>`), and `6+` Topic MCQ Quizzes.
- [ ] **Step 2: Wire `CurriculumExpansionLoader` + 209-entry `AlgorithmCatalogLoader` RAG indexing into `CurriculumSeedRunner`**
  Keep the `17` deep `curriculum/rag/*.md` docs first; upsert concise RAG docs for all remaining `catalog.json` entries (preserving 4-arg constructor for unit test compatibility while adding `@Autowired` 5-arg constructor).
- [ ] **Step 3: Verify `CurriculumSeedRunnerTest`, RAG coverage across all 209 slugs, and verify challenge test cases against `JavaChallengeHarnessGenerator`**
  Run `.\mvnw.cmd -B spotless:check checkstyle:check test` in both `backend/` and `sandbox-worker/`.

---

### Task 5: Frontend 3 Specialized Renderers, Dynamic Inputs, Route Splitting & Sandbox Sync

**Files:**
- Create: `frontend/src/features/visualizer/renderers/DpGridRenderer.tsx`
- Create: `frontend/src/features/visualizer/renderers/StringPatternRenderer.tsx`
- Create: `frontend/src/features/visualizer/renderers/BacktrackingBoardRenderer.tsx`
- Modify: `frontend/src/features/visualizer/renderers/renderers.test.tsx`
- Modify: `frontend/src/features/visualizer/VisualizerPage.tsx`
- Modify: `frontend/src/features/visualizer/visualizer.test.tsx`
- Modify: `frontend/src/features/sandbox/JavaSandboxPage.tsx` & `sandbox.test.tsx`
- Modify: `frontend/src/App.tsx` & `frontend/src/App.test.tsx`
- Modify: `frontend/e2e/algoviz-e2e.spec.ts` (switch reference-only E2E test from `kmp-pattern-matching` to `tim-sort` or `aho-corasick`, and exercise a new String/DP trace!)

- [ ] **Step 1: Implement `DpGridRenderer`, `StringPatternRenderer`, `BacktrackingBoardRenderer` + unit tests in `renderers.test.tsx`**
- [ ] **Step 2: Integrate snapshot-shape renderer dispatch & `textInput`/`patternInput`/`valuesInput` controls in `VisualizerPage.tsx`**
- [ ] **Step 3: Convert `App.tsx` routes to `React.lazy(...)` + `<Suspense>` and add `useEffect` `location.state.sourceCode` sync in `JavaSandboxPage.tsx`**
- [ ] **Step 4: Run complete frontend verification** (`format:check`, `lint`, `typecheck`, `vitest`, `vite build` inspecting chunk split, `test:e2e`).

---

### Task 6: Live Containerized Sandbox Verification, Benchmark & Docs Sync

**Files:**
- Modify: `.env.example` / `README.md` (note optional `BACKEND_HOST_PORT` override cleanly)
- Modify: `docs/PERFORMANCE_BENCHMARK_REPORT.md`
- Modify: `docs/USER_MANUAL.md`
- Modify: `docs/TEST_REPORT.md`

- [ ] **Step 1: Run final static & unit suites across `backend/`, `sandbox-worker/`, and `frontend/`**
- [ ] **Step 2: Rebuild Docker Compose stack (`COMPOSE_BAKE=false`) and verify live PostgreSQL + Redis + Backend + Frontend + Sandbox Worker**
  Verify `3` courses, `>= 12` additional lessons/challenges/quizzes across all `14` categories, `39` live traces, `>= 209` RAG entries, AND execute **live containerized Java execution** (freeform `Main.java` + coding challenge `two-sum-java` & new challenge submission via `algoviz-sandbox-worker` / `algoviz-java-runtime:21`).
- [ ] **Step 3: Inspect `/visualizer` & `/courses` in Chrome (if Chrome remote debugging approved) and finalize benchmark/user/test reports**
