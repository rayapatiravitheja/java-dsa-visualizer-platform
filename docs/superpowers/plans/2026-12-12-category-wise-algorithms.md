# Category-Wise DSA Algorithm Expansion Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Expand AlgoViz Java from 16 algorithms across 5 flat categories into the complete 14-category (~209-entry) DSA catalog from the user's PDF guide, organized category-wise in backend/PostgreSQL/OpenAPI/UI with 14 new interactive `TraceGenerator`s and complete Java 21 reference code + complexity metadata for all entries.

**Architecture:** Keep `AlgorithmCategory` backward-compatible for `?category=SEARCHING`/`LINEAR_DS` queries while migrating all entities and UI views to the 14 canonical PDF categories (`Flyway V2`). Store the complete ~209-entry catalog in a structured JSON resource merged with Spring `TraceGenerator` beans in `AlgorithmServiceImpl`, and organize `VisualizerPage` with a category-grouped `<optgroup>` selector, a searchable 14-category catalog browser grouped by `subCategory`, `defaultInput`-driven input controls, and a Java Reference + Sandbox quick-launch view for non-animated entries.

**Tech Stack:** Java 21, Spring Boot 3, Flyway PostgreSQL 16, OpenAPI 3.0.3 (`API_SPECIFICATION.yaml`), JUnit 5/Mockito, React 19, TypeScript, Tailwind CSS, Vitest, Playwright, Docker Compose.

**Spec:** `docs/superpowers/specs/2026-12-12-category-wise-algorithms-design.md`

## Global Constraints
- Never modify `backend/src/main/resources/db/migration/V1__init_schema.sql`; all schema additions go into `V2__expand_algorithm_categories.sql`.
- Preserve `chk_algorithms_max_input CHECK (max_input_size BETWEEN 1 AND 100)` (`BR-002`: `max_input_size = 30`).
- Preserve all 16 existing visualizer slugs and all 7 DS Lab routes (`/api/v1/ds-lab/{stack|queue|linked-list|bst|heap|binary-heap|avl}/step`).
- Every `TraceGenerator` must emit `activeLine` inside `[1, referenceJavaCode.split("\n", -1).length]`, terminate with `TraceOperationType.DONE`, enforce `TraceBuilder.MAX_STEPS = 1000`, and copy snapshot collections immutably.
- Keep `backend/pom.xml` Spotless (`importOrder`, 4-space indent, trailing newline) and `checkstyle.xml` (`0` violations) plus `frontend` ESLint, Prettier, `tsc -b` (`0` errors) passing.
- Every catalog entry must contain complete, non-stub Java 21 reference code (zero `// TODO` placeholders).

## Review Focus
1. **`ArrayIndexOutOfBounds` / negative-number handling in Counting Sort & Radix Sort:** Negative inputs in custom array (`[-5, 3, -1, 0]`) must be handled (either via min-value offset for `CountingSort` / non-negative guard or sign-bucket handling in `RadixSort` / explicit validation `ApiException.badRequest`) rather than crashing with negative array index — test both negative and duplicate inputs in Task 3.
2. **Scalar vs Array validation in `TraceRequest` & `VisualizerPage`:** `fibonacci-dp` and `sieve-of-eratosthenes` omit `arrayInput` (`null`) and use `targetValue`; `VisualizerPage` must not require `Custom Array Input` for scalar-`n` algorithms, and backend generators must clamp/validate out-of-range `targetValue` (`< 1` or `> 20` / `> 30`) cleanly with `ApiException.badRequest` — test in Task 4 and Task 5.
3. **Router-state overwrite on `"Try in Java Sandbox"`:** When navigating from a reference algorithm to `/sandbox` via `navigate('/sandbox', { state: { sourceCode } })`, `JavaSandboxPage` must not overwrite the pre-filled reference snippet when `GET /api/v1/drafts?contextType=SANDBOX` resolves — test in Task 5.
4. **Reference-only algorithm selection (`traceSupported = false`):** Selecting a non-animated algorithm must call `GET /api/v1/algorithms/{slug}`, skip `POST /trace`, render Purpose + Complexity + `javaNote` + Java Reference Code cleanly, while direct `POST /api/v1/algorithms/{slug}/trace` returns `422 TRACE_NOT_SUPPORTED` — test in Task 2 and Task 5.
5. **Cross-category concept slugs (`Floyd's Cycle Detection`, `Trie`, `Dijkstra`):** Distinct slugs must exist in each PDF category (`floyds-cycle-detection` vs `linked-list-floyd-cycle`, `trie-prefix-tree` vs `tree-trie`, `dijkstra` vs `greedy-dijkstra`) with zero duplicate slug collisions in `catalog.json` or `algorithms.uq_algorithms_slug` — assert uniqueness and exact per-category counts in Task 2.

---

### Task 1: Expand Algorithm Categories, Flyway `V2`, DTOs & OpenAPI Contract

**Files:**
- Create: `backend/src/main/resources/db/migration/V2__expand_algorithm_categories.sql`
- Modify: `backend/src/main/java/com/algoviz/algorithm/domain/AlgorithmCategory.java:1-9`
- Modify: `backend/src/main/java/com/algoviz/algorithm/domain/AlgorithmEntity.java:20-182`
- Modify: `backend/src/main/java/com/algoviz/algorithm/repository/AlgorithmRepository.java:13-31`
- Modify: `backend/src/main/java/com/algoviz/algorithm/api/AlgorithmModuleService.java:41-93`
- Modify: `backend/src/main/java/com/algoviz/algorithm/trace/TraceGenerator.java:9-38`
- Modify: `backend/src/main/java/com/algoviz/algorithm/trace/*.java` (existing 16 generators — category migration for `LinearSearch`, `BinarySearch`, `LinkedListDs`, `StackDs`, `QueueDs`, plus `stable()`/`displayOrder()` metadata on sorting/existing generators)
- Modify: `backend/src/main/java/com/algoviz/algorithm/service/AlgorithmServiceImpl.java:61-145`
- Modify: `docs/API_SPECIFICATION.yaml:1566-1570,1871-1917`
- Test: `backend/src/test/java/com/algoviz/algorithm/web/AlgorithmControllerTest.java`
- Test: `backend/src/test/java/com/algoviz/qa/OpenApiContractParityTest.java`

**Interfaces:**
- Produces:
  - `AlgorithmCategory`: `ARRAYS_TECHNIQUES`, `SORTING`, `STRINGS`, `LINKED_LIST`, `STACK_QUEUE`, `TREE`, `GRAPH`, `DYNAMIC_PROGRAMMING`, `GREEDY`, `BACKTRACKING`, `BIT_MANIPULATION`, `MATHEMATICAL`, `COMPUTATIONAL_GEOMETRY`, `CONCURRENCY_ADVANCED`, plus backward-compatible `SEARCHING`, `LINEAR_DS`.
  - `AlgorithmSummary(String slug, String name, AlgorithmCategory category, String subCategory, PriorityTier priorityTier, String timeComplexity, String spaceComplexity, boolean isDsLab, boolean traceSupported, Boolean stable, int displayOrder)`
  - `AlgorithmDetailResponse(String slug, String name, AlgorithmCategory category, String subCategory, PriorityTier priorityTier, String description, String timeComplexity, String spaceComplexity, String referenceJavaCode, Map<String, Object> defaultInput, int maxInputSize, boolean isDsLab, boolean traceSupported, Boolean stable, String javaNote, int displayOrder)`
  - `TraceGenerator` default methods: `default String subCategory() { return null; }`, `default Boolean stable() { return null; }`, `default String javaNote() { return null; }`, `default int displayOrder() { return 0; }`

- [ ] **Step 1: Update failing contract/service expectations in `AlgorithmControllerTest` and write schema/category enum assertions**
  Add a `@Test` `getAlgorithmReturnsExpandedCategoryMetadataAndTraceSupportedFlag()` in `AlgorithmControllerTest.java` asserting `GET /api/v1/algorithms/bubble-sort` returns `$.category == "SORTING"`, `$.traceSupported == true`, `$.stable == true`, and `GET /api/v1/algorithms?category=SEARCHING` still succeeds.

- [ ] **Step 2: Run targeted tests to verify RED compilation/test failure**
  Run: `Set-Location backend; .\mvnw.cmd -B test "-Dtest=AlgorithmControllerTest,OpenApiContractParityTest"`
  Expected: FAIL (missing `traceSupported`/`stable`/`subCategory`/`javaNote`/`displayOrder` fields on `AlgorithmSummary`/`AlgorithmDetailResponse`).

- [ ] **Step 3: Create `V2__expand_algorithm_categories.sql` and update domain, DTOs, `TraceGenerator`, and OpenAPI spec**
  - Write `V2__expand_algorithm_categories.sql`: drop `chk_algorithms_category`, add new `CHECK` across all 16 values (`ARRAYS_TECHNIQUES`, `SORTING`, `STRINGS`, `LINKED_LIST`, `STACK_QUEUE`, `TREE`, `GRAPH`, `DYNAMIC_PROGRAMMING`, `GREEDY`, `BACKTRACKING`, `BIT_MANIPULATION`, `MATHEMATICAL`, `COMPUTATIONAL_GEOMETRY`, `CONCURRENCY_ADVANCED`, `SEARCHING`, `LINEAR_DS`), add `sub_category VARCHAR(100) NULL`, `trace_supported BOOLEAN NOT NULL DEFAULT FALSE`, `stable BOOLEAN NULL`, `java_note TEXT NULL`, `display_order INTEGER NOT NULL DEFAULT 0`, and `CREATE INDEX idx_algorithms_cat_order ON algorithms (category, published, display_order, name);`.
  - Update `AlgorithmCategory.java`, `AlgorithmEntity.java`, `AlgorithmRepository.java` (method `findPublishedFilteredInCategories(@Param("categories") Collection<AlgorithmCategory> categories, ...)` ordering by `a.displayOrder ASC, a.name ASC`), `AlgorithmModuleService.java`, `TraceGenerator.java`, and `docs/API_SPECIFICATION.yaml`.
  - Migrate existing generator categories (`LinearSearchTraceGenerator` & `BinarySearchTraceGenerator` → `ARRAYS_TECHNIQUES`; `LinkedListDsTraceGenerator` → `LINKED_LIST`; `StackDsTraceGenerator` & `QueueDsTraceGenerator` → `STACK_QUEUE`) and populate `stable()` (`true`/`false`), `subCategory()` (`"6.1 Binary Tree"` / `"6.2 Binary Search Tree (BST)"` / `"6.3 Advanced Trees"` / `"7.1 Traversal"` / `"7.2 Shortest Path"`), and `displayOrder()` matching Spec Section 8.
  - Update `AlgorithmServiceImpl.listAlgorithms` to expand `SEARCHING` → `[SEARCHING, ARRAYS_TECHNIQUES]` and `LINEAR_DS` → `[LINEAR_DS, LINKED_LIST, STACK_QUEUE]` when filtering.

- [ ] **Step 4: Run Spotless, Checkstyle, and targeted backend tests to verify GREEN**
  Run: `Set-Location backend; .\mvnw.cmd -B spotless:apply spotless:check checkstyle:check test "-Dtest=AlgorithmControllerTest,OpenApiContractParityTest,AlgorithmTraceEngineTest,Step17EmpiricalBenchmarkTest"`
  Expected: PASS (`0` failures, `0` Checkstyle violations).

---

### Task 2: Seed Complete 14-Category (~209-Entry) Catalog & Service Support

**Files:**
- Create: `backend/src/main/resources/curriculum/algorithms/catalog.json`
- Create: `backend/src/main/java/com/algoviz/algorithm/service/AlgorithmCatalogLoader.java`
- Modify: `backend/src/main/java/com/algoviz/algorithm/service/AlgorithmServiceImpl.java`
- Create: `backend/src/test/java/com/algoviz/algorithm/service/AlgorithmCatalogAndServiceTest.java`

**Interfaces:**
- Consumes: Task 1's `AlgorithmCategory`, `AlgorithmSummary`, `AlgorithmDetailResponse`, `AlgorithmEntity`, `AlgorithmRepository`.
- Produces:
  - `AlgorithmCatalogLoader`: `record CatalogEntry(String slug, String name, AlgorithmCategory category, String subCategory, PriorityTier priorityTier, String description, String timeComplexity, String spaceComplexity, String referenceJavaCode, Map<String, Object> defaultInput, int maxInputSize, boolean isDsLab, Boolean stable, String javaNote, int displayOrder)` and `List<CatalogEntry> loadCatalog()`.
  - `AlgorithmServiceImpl`: merges Spring `TraceGenerator` beans with `catalog.json` (`traceSupported = generatorsBySlug.containsKey(slug)`), `getAlgorithm(slug)` returns reference entries, `generateTrace(slug, req)` throws `ApiException.unprocessable("TRACE_NOT_SUPPORTED", ...)` when slug exists in catalog without a generator, and `upsertSeedAlgorithms()` upserts all 209 entries idempotently.

- [ ] **Step 1: Write failing `AlgorithmCatalogAndServiceTest.java`**
  Assert:
  - `catalogLoader.loadCatalog()` + existing/planned generators cover all `14` PDF categories with exact counts matching Spec Section 8 (`ARRAYS_TECHNIQUES=13`, `SORTING=11`, `STRINGS=11`, `LINKED_LIST=12`, `STACK_QUEUE=14`, `TREE=28`, `GRAPH=30`, `DYNAMIC_PROGRAMMING=28`, `GREEDY=12`, `BACKTRACKING=12`, `BIT_MANIPULATION=12`, `MATHEMATICAL=15`, `COMPUTATIONAL_GEOMETRY=6`, `CONCURRENCY_ADVANCED=5`; `209` distinct slugs).
  - Every `CatalogEntry` has non-blank `name`, `description`, `timeComplexity`, `spaceComplexity`, `referenceJavaCode`, and contains no `"TODO"` / `"FIXME"` placeholders.
  - `service.getAlgorithm("kmp-pattern-matching")` returns `traceSupported() == false`, valid `referenceJavaCode`, and `service.getAlgorithm("tim-sort").javaNote()` contains `"Dual-Pivot QuickSort"`.
  - `service.generateTrace("kmp-pattern-matching", new TraceRequest(null, null, null))` throws `ApiException` with `422` (`"TRACE_NOT_SUPPORTED"`).
  - Legacy `service.listAlgorithms(AlgorithmCategory.SEARCHING, null, null)` and `LINEAR_DS` return expected entries.

- [ ] **Step 2: Run `AlgorithmCatalogAndServiceTest` to verify RED**
  Run: `Set-Location backend; .\mvnw.cmd -B test "-Dtest=AlgorithmCatalogAndServiceTest"`
  Expected: FAIL (`AlgorithmCatalogLoader` and `catalog.json` not yet defined).

- [ ] **Step 3: Author `catalog.json` (all 14 categories, 209 entries with complete Java 21 code & complexities), `AlgorithmCatalogLoader`, and wire `AlgorithmServiceImpl`**
  - Create `backend/src/main/resources/curriculum/algorithms/catalog.json` containing every PDF entry in exact learning order with Purpose (`description`), Time Complexity (Best/Avg/Worst formatted clearly for Sorting), Space Complexity, `stable`, `javaNote` (for `tim-sort` / PDF notes), and complete idiomatic Java 21 reference code.
  - Create `AlgorithmCatalogLoader` reading `classpath:curriculum/algorithms/catalog.json` via `ObjectMapper`.
  - Update `AlgorithmServiceImpl` with an `@Autowired` 6-arg constructor `(AlgorithmRepository, List<TraceGenerator>, DsLabEngine, ObjectMapper, StringRedisTemplate, AlgorithmCatalogLoader)` plus a delegating 5-arg constructor (preserving `Step17EmpiricalBenchmarkTest` compatibility) to merge `generatorsBySlug` + `catalogBySlug` (generator overrides `referenceJavaCode`/`defaultInput`/`traceSupported = true` for trace-enabled entries), order fallback `listAlgorithms` results by `(category order, displayOrder, name)`, and update `upsertSeedAlgorithms()`.

- [ ] **Step 4: Run `AlgorithmCatalogAndServiceTest` and Spotless/Checkstyle to verify GREEN**
  Run: `Set-Location backend; .\mvnw.cmd -B spotless:apply spotless:check checkstyle:check test "-Dtest=AlgorithmCatalogAndServiceTest"`
  Expected: PASS (`5/5` tests green, `0` violations).

---

### Task 3: Add New Category 1 (`ARRAYS_TECHNIQUES`) & Category 2 (`SORTING`) Trace Generators

**Files:**
- Create: `backend/src/main/java/com/algoviz/algorithm/trace/LowerUpperBoundTraceGenerator.java`
- Create: `backend/src/main/java/com/algoviz/algorithm/trace/KadaneTraceGenerator.java`
- Create: `backend/src/main/java/com/algoviz/algorithm/trace/MooresVotingTraceGenerator.java`
- Create: `backend/src/main/java/com/algoviz/algorithm/trace/DutchNationalFlagTraceGenerator.java`
- Create: `backend/src/main/java/com/algoviz/algorithm/trace/TwoPointersTraceGenerator.java`
- Create: `backend/src/main/java/com/algoviz/algorithm/trace/SlidingWindowFixedTraceGenerator.java`
- Create: `backend/src/main/java/com/algoviz/algorithm/trace/PrefixSumTraceGenerator.java`
- Create: `backend/src/main/java/com/algoviz/algorithm/trace/HeapSortTraceGenerator.java`
- Create: `backend/src/main/java/com/algoviz/algorithm/trace/CountingSortTraceGenerator.java`
- Create: `backend/src/main/java/com/algoviz/algorithm/trace/RadixSortTraceGenerator.java`
- Create: `backend/src/main/java/com/algoviz/algorithm/trace/ShellSortTraceGenerator.java`
- Modify: `backend/src/test/java/com/algoviz/algorithm/trace/AlgorithmTraceEngineTest.java`

**Interfaces:**
- Consumes: Task 1's `TraceGenerator`, `TraceBuilder`, `TraceInputSupport`, `AlgorithmCategory`.
- Produces: 11 Spring `@Component` `TraceGenerator` beans with canonical slugs: `lower-upper-bound`, `kadane-algorithm`, `moores-voting`, `dutch-national-flag`, `two-pointers`, `sliding-window-fixed`, `prefix-sum`, `heap-sort`, `counting-sort`, `radix-sort`, `shell-sort`. Each emits `TraceBuilder.arraySnapshot(...)` frames compatible with `ArrayBarRenderer`.

- [ ] **Step 1: Add failing tests in `AlgorithmTraceEngineTest.java`**
  Add tests verifying:
  - All 11 new slugs are present, emit `DONE` final step, have valid `[1, maxLine]` active lines, and preserve immutable `sortedIndices` snapshots.
  - `HeapSort`, `CountingSort`, `RadixSort`, and `ShellSort` sort unsorted, reverse `[9,8,...,1]`, and duplicate arrays cleanly; `CountingSort` handles negative offsets safely (`[-5, 3, -1, 0]`) without `ArrayIndexOutOfBoundsException`, and `RadixSort` handles negative numbers or rejects cleanly with `400 INVALID_INPUT` (choose sign-splitting or min-offset in `RadixSort` and assert sorted output!).
  - `SlidingWindowFixedTraceGenerator` validates/clamps window `k` (`targetValue` <= array length; throws `ApiException.badRequest` when `k < 1` or `k > arr.length`), `DutchNationalFlagTraceGenerator` rejects values outside `{0, 1, 2}` with `ApiException.badRequest`, and `TwoPointersTraceGenerator` finds pair sum `targetValue` cleanly.

- [ ] **Step 2: Run `AlgorithmTraceEngineTest` to verify RED**
  Run: `Set-Location backend; .\mvnw.cmd -B test "-Dtest=AlgorithmTraceEngineTest"`
  Expected: FAIL (new generator classes not yet implemented).

- [ ] **Step 3: Implement all 11 `TraceGenerator` classes**
  Keep each generator concise, line-numbered to its exact `CODE` text block, and reusing `TraceInputSupport` + `TraceBuilder.arraySnapshot`. Handle negative values in both `CountingSort` (min/max range shift with max range guard `max - min <= 1000` -> else `400`) and `RadixSort` (separate negatives/non-negatives by LSD base-10 passes).

- [ ] **Step 4: Run `AlgorithmTraceEngineTest`, Spotless, and Checkstyle to verify GREEN**
  Run: `Set-Location backend; .\mvnw.cmd -B spotless:apply spotless:check checkstyle:check test "-Dtest=AlgorithmTraceEngineTest"`
  Expected: PASS.

---

### Task 4: Add Category 8 (`1D DP`) & Category 12 (`MATHEMATICAL`) Trace Generators

**Files:**
- Create: `backend/src/main/java/com/algoviz/algorithm/trace/FibonacciDpTraceGenerator.java`
- Create: `backend/src/main/java/com/algoviz/algorithm/trace/CoinChangeDpTraceGenerator.java`
- Create: `backend/src/main/java/com/algoviz/algorithm/trace/SieveOfEratosthenesTraceGenerator.java`
- Modify: `backend/src/test/java/com/algoviz/algorithm/trace/AlgorithmTraceEngineTest.java`
- Modify: `backend/src/test/java/com/algoviz/qa/Step17EmpiricalBenchmarkTest.java` (include new generators or verify constructor compatibility)

**Interfaces:**
- Consumes: Task 1's `TraceGenerator`, `TraceBuilder`, `AlgorithmCategory` (`DYNAMIC_PROGRAMMING`, `MATHEMATICAL`).
- Produces: 3 `@Component` `TraceGenerator` beans:
  - `fibonacci-dp`: `defaultInput = Map.of("targetValue", 8)`, accepts scalar `n` (`1..20`, throws `400` outside `[1, 20]`). Emits `dp[]` snapshot via `TraceBuilder.arraySnapshot`.
  - `coin-change-dp`: `defaultInput = Map.of("arrayInput", List.of(1, 2, 5), "targetValue", 11)`, accepts coin array (`> 0` ints) and `amount` (`0..30`, throws `400` outside `[0, 30]` or non-positive coins).
  - `sieve-of-eratosthenes`: `defaultInput = Map.of("targetValue", 20)`, accepts `n` (`2..30`, throws `400` outside `[2, 30]`). Emits candidate array (`0` for composite/0/1, `i` for prime) + `sortedIndices` for confirmed primes.

- [ ] **Step 1: Add failing tests in `AlgorithmTraceEngineTest.java`**
  Assert:
  - `fibonacci-dp` with `targetValue = 8` ends with `dp[8] == 21` and `targetValue = 0` or `25` throws `ApiException` `400`.
  - `coin-change-dp` with `[1, 2, 5]` and `amount = 11` ends with `ans == 3`, unreachable (`coins=[2], amount=3`) reports `-1`, and `amount = 0` returns `0` cleanly.
  - `sieve-of-eratosthenes` with `n = 20` identifies `[2, 3, 5, 7, 11, 13, 17, 19]` in final `variables["primes"]` and rejects `n = 1` or `n = 31` with `400`.

- [ ] **Step 2: Run `AlgorithmTraceEngineTest` to verify RED**
  Run: `Set-Location backend; .\mvnw.cmd -B test "-Dtest=AlgorithmTraceEngineTest"`
  Expected: FAIL.

- [ ] **Step 3: Implement `FibonacciDpTraceGenerator`, `CoinChangeDpTraceGenerator`, `SieveOfEratosthenesTraceGenerator`, and sync `Step17EmpiricalBenchmarkTest`**
  Implement all 3 generators and pass `AlgorithmCatalogLoader` (or `null`/empty mock in unit construction) if needed in `Step17EmpiricalBenchmarkTest.java`.

- [ ] **Step 4: Run full backend verification suite to verify GREEN**
  Run: `Set-Location backend; .\mvnw.cmd -B spotless:apply spotless:check checkstyle:check test`
  Expected: PASS (`0` failures across all JUnit tests, `0` Spotless diffs, `0` Checkstyle violations).

---

### Task 5: Frontend 14-Category Directory UI, Dynamic Inputs & Reference View

**Files:**
- Modify: `frontend/src/types/api.ts:7,186-208`
- Create: `frontend/src/features/visualizer/algorithmCategories.ts`
- Create: `frontend/src/features/visualizer/AlgorithmCatalogBrowser.tsx`
- Modify: `frontend/src/features/visualizer/VisualizerPage.tsx`
- Modify: `frontend/src/features/sandbox/JavaSandboxPage.tsx:49-80`
- Modify: `frontend/src/features/visualizer/visualizer.test.tsx`
- Modify: `frontend/e2e/algoviz-e2e.spec.ts`

**Interfaces:**
- Consumes: Task 1–2's `AlgorithmCategory`, `AlgorithmSummary`, `AlgorithmDetailResponse`, `subCategory`, `traceSupported`, `stable`, `javaNote`, `displayOrder`.
- Produces:
  - `ALGORITHM_CATEGORIES`: ordered metadata array `[1..14]` (`category`, `number`, `title`, `shortTitle`, `learningOrderHint`).
  - `AlgorithmCatalogBrowser`: props `{ catalog: AlgorithmSummary[]; selectedSlug: string; onSelect: (slug: string) => void }`.
  - `VisualizerPage`: category-grouped `<optgroup>` selector, collapsible 14-category browser (`Browse Categories (14)` button / default panel), `defaultInput`-key-driven input form (Graph vs Array+Param vs Scalar-`n`), and Java Reference Mode (`traceSupported === false`) with *"Ask AI Tutor"* & *"Try in Java Sandbox"*.

- [ ] **Step 1: Add failing Vitest specs in `frontend/src/features/visualizer/visualizer.test.tsx`**
  Test:
  - Renders 14-category filter tabs/grouped selector (`Category 1: Arrays & Basic Techniques`, `Category 2: Sorting Algorithms`, ..., `Category 14: Concurrency & Advanced`) and filters catalog by search query + `"Live Trace Only"` toggle + `subCategory` sub-headings.
  - Renders scalar `n` input (`N`) without `Custom Array Input` when `defaultInput` has `{ targetValue: 8 }` (`fibonacci-dp`), and renders `Window Size (k)` alongside array input for `sliding-window-fixed`.
  - When selecting a `traceSupported: false` entry (`tim-sort`), skips `POST /trace`, shows `javaNote` callout, displays complete `CodeBlock` reference code, and **"Try in Java Sandbox"** navigates to `/sandbox` with router state `sourceCode` preserved (even if `/api/v1/drafts` returns an older saved draft!).

- [ ] **Step 2: Run Vitest to verify RED**
  Run: `Set-Location frontend; npm test -- src/features/visualizer/visualizer.test.tsx`
  Expected: FAIL.

- [ ] **Step 3: Implement types, category metadata, `AlgorithmCatalogBrowser`, `VisualizerPage`, and `JavaSandboxPage` router-state guard**
  - Update `frontend/src/types/api.ts` (`AlgorithmCategory` union + `AlgorithmSummary` & `AlgorithmDetailResponse` new fields).
  - Create `algorithmCategories.ts` and `AlgorithmCatalogBrowser.tsx`.
  - Update `VisualizerPage.tsx` (updating `visualizer.test.tsx` & `e2e/algoviz-e2e.spec.ts` mock fixtures to include `traceSupported: true` for animated mocks and verifying category grouping in E2E).
  - Update `JavaSandboxPage.tsx` to read `useLocation().state` (`{ sourceCode?: string }`) and preserve passed snippet if present instead of overwriting from `/api/v1/drafts`.

- [ ] **Step 4: Run full frontend checks to verify GREEN**
  Run: `Set-Location frontend; npm run lint; if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }; npm run format:check; if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }; npm run typecheck; if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }; npm test; if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }; npm run build; if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }; npm run test:e2e; exit $LASTEXITCODE`
  Expected: All commands exit `0`.

---

### Task 6: Live Docker Compose Migration, Full Verification & Browser Smoke Check

**Files:**
- Modify: `docs/TEST_REPORT.md` & `docs/USER_MANUAL.md` (sync new counts/categories cleanly)

**Interfaces:**
- Consumes: Tasks 1–5 completed and passing locally.
- Produces: Running Docker Compose stack with Flyway `V2` migrated and 209 category-wise algorithms live at `http://localhost:5173/visualizer`.

- [ ] **Step 1: Run final static & unit suites across `backend`, `sandbox-worker`, and `frontend`**
  Run `spotless:check checkstyle:check test` on `backend/` & `sandbox-worker/`, and full `frontend/` pipeline.

- [ ] **Step 2: Rebuild and restart Docker Compose stack (`COMPOSE_BAKE=false`)**
  Run: `$env:COMPOSE_BAKE = "false"; docker compose up -d --build backend frontend`
  Expected: Flyway applies `V2__expand_algorithm_categories.sql`, `CurriculumSeedRunner` upserts all 209 entries, `backend` and `frontend` healthy.

- [ ] **Step 3: Verify category counts in PostgreSQL and inspect live Chrome `/visualizer` page via `browser` subagent**
  Verify all 14 category counts match Spec Section 8, open `http://localhost:5173/visualizer` in Chrome, confirm categories & reference/trace switching render cleanly with zero console/network errors, and update [TEST_REPORT.md](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/docs/TEST_REPORT.md) + [USER_MANUAL.md](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/docs/USER_MANUAL.md).
