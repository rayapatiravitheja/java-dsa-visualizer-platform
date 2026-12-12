# Category-Wise DSA Algorithm Expansion — Design Specification

**Date:** 2026-12-12  
**Status:** Draft (Pending Builder Check & User Approval)  
**Scope Size:** Project  

---

## 1. Intent & Why
AlgoViz Java currently ships **16** animated algorithms across **5** flat categories (`SORTING`, `SEARCHING`, `LINEAR_DS`, `TREE`, `GRAPH`). The user wants the platform expanded with the **14 categories (~200+ Java DSA algorithms & concepts)** from their uploaded *Complete DSA Algorithms in Java — Category-Wise* guide, organized **category-wise** so students can browse the complete DSA curriculum cleanly, inspect Purpose, Best/Avg/Worst complexities, Stability (for sorting), and idiomatic Java 21 code for every item, and run interactive step-by-step trace animations on core algorithms.

---

## 2. Approaches Considered

1. **Full 14-Category Reference Catalog + Selected Live Visualizers *(Selected by User)*:**  
   Expand `AlgorithmCategory` and PostgreSQL via Flyway `V2` to represent all 14 PDF categories; seed every algorithm/technique from the PDF with Purpose, complexity metadata, stability flag, sub-category grouping, and Java 21 reference code; add a starter batch of new executable `TraceGenerator`s across high-impact categories; and redesign the frontend algorithm browser/visualizer around the 14 categories with graceful reference-code + sandbox handoff for non-animated entries.
   - *Trade-off:* Delivers 100% of the PDF's 14 categories and ~200+ items immediately while keeping animated `TraceGenerator` implementation bounded and high quality; non-animated entries show rich Java reference code, complexity, and an "Open in Java Sandbox" / "Ask AI Tutor" workflow until future phases add specialized renderers.
2. **Trace-Only Expansion *(Rejected)*:**  
   Add only ~15–30 new algorithms that have full step-by-step animations and omit the remaining ~170+ PDF topics. Rejected because the user chose full category-wise coverage of their PDF.
3. **All ~200+ Custom Trace Generators Upfront *(Rejected)*:**  
   Build custom trace engines and new UI canvas renderers (2D DP matrix, computational geometry canvas, suffix tree, concurrency simulator, etc.) for all ~200+ items in one pass. Deferred due to excessive scope (~185+ custom trace engines).

---

## 3. Goals, Non-Goals & Anti-Goals

### Goals
- Support all **14 categories** from the PDF across DB (`Flyway V2`), backend domain/API, OpenAPI spec (`docs/API_SPECIFICATION.yaml`), TypeScript types, and UI:
  1. `ARRAYS_TECHNIQUES` — Category 1: Arrays & Basic Techniques (13)
  2. `SORTING` — Category 2: Sorting Algorithms (11)
  3. `STRINGS` — Category 3: String Algorithms (11)
  4. `LINKED_LIST` — Category 4: Linked List Algorithms (12)
  5. `STACK_QUEUE` — Category 5: Stack & Queue Algorithms (14)
  6. `TREE` — Category 6: Tree Algorithms (`6.1 Binary Tree`, `6.2 Binary Search Tree (BST)`, `6.3 Advanced Trees`) (27)
  7. `GRAPH` — Category 7: Graph Algorithms (`7.1 Traversal`, `7.2 Shortest Path`, `7.3 Minimum Spanning Tree (MST)`, `7.4 Connectivity & Components`, `7.5 Topological & Others`) (28)
  8. `DYNAMIC_PROGRAMMING` — Category 8: Dynamic Programming Algorithms (`8.1 1D DP`, `8.2 2D DP`, `8.3 Advanced DP`) (28)
  9. `GREEDY` — Category 9: Greedy Algorithms (12)
  10. `BACKTRACKING` — Category 10: Backtracking Algorithms (12)
  11. `BIT_MANIPULATION` — Category 11: Bit Manipulation Algorithms (12)
  12. `MATHEMATICAL` — Category 12: Mathematical Algorithms (15)
  13. `COMPUTATIONAL_GEOMETRY` — Category 13: Computational Geometry (6)
  14. `CONCURRENCY_ADVANCED` — Category 14: Concurrency & Advanced (Bonus) (5)
- Preserve all existing `16` interactive trace URLs (`/visualizer/<slug>`) and existing `SEARCHING` / `LINEAR_DS` backward compatibility (mapped smoothly on API queries while migrating UI presentation into the 14 canonical categories).
- Organize the Visualizer & Catalog UI **category-wise**: category tabs/pills with counts, search/animated filter, grouped sub-categories (`6.1..8.3`), grouped `<optgroup>` dropdown selector, complexity badges, stability badge, and reference/interactive indicators.
- Add **new interactive `TraceGenerator`s** using the existing `TraceEvent` / `ArrayBarRenderer` pipeline for high-value array/sorting/math/1D-DP algorithms (`kadane-algorithm`, `moores-voting`, `dutch-national-flag`, `two-pointers`, `sliding-window-fixed`, `prefix-sum`, `heap-sort`, `counting-sort`, `radix-sort`, `shell-sort`, `fibonacci-dp`, `coin-change-dp`, `sieve-of-eratosthenes`, plus optional `lower-upper-bound`).
- Pass all backend (`Spotless`, `Checkstyle`, `92+` JUnit + `OpenApiContractParityTest`), sandbox, and frontend (`ESLint`, `Prettier`, `tsc`, `Vitest`, `Vite build`, `Playwright`) checks.

### Non-Goals & Anti-Goals
- **Non-Goal:** Building bespoke interactive visual renderers for 2D DP matrices, Suffix Trees, Voronoi/Convex Hull geometry diagrams, or multi-threaded Thread visualization in this iteration.
- **Non-Goal:** Seeding ~200+ separate Coding Challenges or MCQ Quizzes in `courses` / `coding_challenges`.
- **Anti-Goal:** Never let selecting a `traceSupported = false` catalog algorithm crash `VisualizerPage` or return HTTP `404` / `500`; `GET /api/v1/algorithms/{slug}` must return its full metadata + reference Java code, and `POST /api/v1/algorithms/{slug}/trace` must fail predictably (`422 TRACE_NOT_SUPPORTED`) while the UI suppresses automatic `/trace` calls for reference-only entries.
- **Anti-Goal:** Never truncate or hand-wave Java reference code with `// TODO` stubs; every seeded catalog algorithm must contain complete, idiomatic Java reference implementation code.

---

## 4. Constraints
- **Database & Flyway:** Existing `V1__init_schema.sql` must remain untouched (Flyway checksum validation); schema changes go in `backend/src/main/resources/db/migration/V2__expand_algorithm_categories.sql`. Keep `chk_algorithms_max_input CHECK (max_input_size BETWEEN 1 AND 100)` (`BR-002`: `max_input_size = 30`).
- **API & Contract Parity:** `OpenApiContractParityTest` checks every `/api/v1/*` path and method in `docs/API_SPECIFICATION.yaml`. `AlgorithmCategory`, `AlgorithmSummary`, and `AlgorithmDetailResponse` schemas in OpenAPI, Spring DTOs, and `frontend/src/types/api.ts` must stay in sync.
- **Existing Tests & DS Lab:** Existing slugs (`bubble-sort`, `selection-sort`, `insertion-sort`, `merge-sort`, `quick-sort`, `linear-search`, `binary-search`, `stack`, `queue`, `linked-list`, `bst`, `binary-heap`, `bfs`, `dfs`, `avl`, `dijkstra`) and `/api/v1/ds-lab/{structure}/step` (`stack`, `queue`, `linked-list`, `bst`, `heap`, `binary-heap`, `avl`) must remain 100% functional.
- **Trace Engine Constraints:** Every `TraceGenerator` must emit steps with `activeLine` inside `[1, codeLines]`, end with `TraceOperationType.DONE`, enforce `TraceBuilder.MAX_STEPS = 1000`, and use immutable snapshot copies (`List.copyOf` / `Map.copyOf`).
- **RAG Context Compatibility:** Keep `LearningServiceImpl.RAG_SLUG_ALIASES` intact for `binary-heap`/`heap` and `avl`/`avl-tree`, and allow general AI Tutor `EXPLAIN_ALGORITHM` prompts on any new algorithm slug via full-text search + Java `codeSnippet` context.

---

## 5. Technical Design

### 5.1 Data Model & Database (`V2__expand_algorithm_categories.sql`)
- **`AlgorithmCategory` enum (`backend` & OpenAPI & TS):**
  Add the 14 canonical PDF categories (`ARRAYS_TECHNIQUES`, `SORTING`, `STRINGS`, `LINKED_LIST`, `STACK_QUEUE`, `TREE`, `GRAPH`, `DYNAMIC_PROGRAMMING`, `GREEDY`, `BACKTRACKING`, `BIT_MANIPULATION`, `MATHEMATICAL`, `COMPUTATIONAL_GEOMETRY`, `CONCURRENCY_ADVANCED`) while retaining `SEARCHING` and `LINEAR_DS` in the enum/`CHECK` constraint for query backward compatibility.
- **Migrate existing generator categories into the 14-category taxonomy:**
  - `linear-search`, `binary-search` → `ARRAYS_TECHNIQUES`
  - `linked-list` → `LINKED_LIST`
  - `stack`, `queue` → `STACK_QUEUE`
  - `bubble-sort`, `selection-sort`, `insertion-sort`, `merge-sort`, `quick-sort` → `SORTING`
  - `bst`, `binary-heap`, `avl` → `TREE` (with `binary-heap` preserved under `6.3 Advanced Trees` alongside `Priority Queue (Heap)` in Category 5 so existing `/visualizer/binary-heap` and DS Lab routes remain untouched)
  - `bfs`, `dfs`, `dijkstra` → `GRAPH`
  - Ensure `AlgorithmServiceImpl.listAlgorithms` transparently maps `?category=SEARCHING` / `?category=LINEAR_DS` queries if an external caller still filters by legacy enum values, while `AlgorithmEntity` rows store the 14 canonical categories.
- **`algorithms` table additions (`V2` migration):**
  - Update `chk_algorithms_category` to allow all 16 values (`14` canonical + `2` legacy).
  - Add `sub_category VARCHAR(100) NULL` (e.g., `"6.1 Binary Tree"`, `"7.2 Shortest Path"`, `"8.2 2D DP"`).
  - Add `trace_supported BOOLEAN NOT NULL DEFAULT FALSE`.
  - Add `stable BOOLEAN NULL` (non-null `true`/`false` for Category 2 Sorting, `null` elsewhere).
  - Add `java_note TEXT NULL` *(Builder Call: explicit nullable column/DTO field for language notes such as Category 2's `Arrays.sort(int[])` Dual-Pivot QuickSort vs `Arrays.sort(Object[])` TimSort note).*
  - Add `display_order INTEGER NOT NULL DEFAULT 0` so each category displays algorithms in the PDF's exact logical learning order rather than alphabetical order (`Repository` orders by `displayOrder ASC, name ASC`).

### 5.2 Backend Service, Trace Inputs & Catalog Architecture
- **Expand `AlgorithmSummary` & `AlgorithmDetailResponse` (`AlgorithmModuleService.java`):**
  Add `subCategory` (`String`, nullable), `traceSupported` (`boolean`), `stable` (`Boolean`, nullable), `javaNote` (`String`, nullable, on `AlgorithmDetailResponse`), and `displayOrder` (`int`). *(Frontend TypeScript interfaces and `docs/API_SPECIFICATION.yaml` schemas updated in lockstep.)*
- **Input Contract for Multi-Parameter & Scalar Trace Generators *(Builder Call)*:**
  Keep `TraceRequest(arrayInput, targetValue, graphInput)` unchanged to avoid breaking OpenAPI compatibility or existing tests (`arrayInput` is only `@Size(min=1, max=30)` validated when non-null):
  - **`fibonacci-dp`** (`defaultInput: { "targetValue": 8 }`) and **`sieve-of-eratosthenes`** (`defaultInput: { "targetValue": 20 }`): omit `arrayInput` and use `targetValue` as bounded scalar `n` (`1..20` for Fibonacci DP, `2..30` for Sieve), emitting 1D `ArrayBarRenderer`-compatible snapshots.
  - **`sliding-window-fixed`** (`defaultInput: { "arrayInput": [2,1,5,1,3,2], "targetValue": 3 }`) and **`coin-change-dp`** (`defaultInput: { "arrayInput": [1,2,5], "targetValue": 11 }`): use `arrayInput` for elements/coin denominations and `targetValue` for window size `k` (`1..array.length`) / target amount (`0..30`).
- **Unified Catalog Source (`AlgorithmCatalogSeed` JSON/Java resource + `TraceGenerator` beans):**
  1. **Executable `TraceGenerator` beans (~30 total):** Existing 16 generators + ~14 new generators (`kadane-algorithm`, `moores-voting`, `dutch-national-flag`, `two-pointers`, `sliding-window-fixed`, `prefix-sum`, `lower-upper-bound`, `heap-sort`, `counting-sort`, `radix-sort`, `shell-sort`, `fibonacci-dp`, `coin-change-dp`, `sieve-of-eratosthenes`). Each exposes `referenceJavaCode()`, `defaultInput()`, `generate(TraceRequest)`, and sets `traceSupported = true`.
  2. **Reference Catalog Definitions (`classpath:curriculum/algorithms/catalog.json` or Java catalog pack):** Contains every PDF algorithm (~190–210 entries across Categories 1–14). For any slug backed by a `TraceGenerator`, the generator provides execution + reference code; for catalog-only slugs (`traceSupported = false`), the seed/catalog registry provides exact category, sub-category, purpose/description, time complexity (including Best/Avg/Worst string for Sorting), space complexity, `stable`, `displayOrder`, and complete Java 21 reference code.
  3. **`AlgorithmServiceImpl` updates:**
     - Maintain in-memory fallback map (`catalogBySlug`) + Spring-injected `generatorsBySlug` so both DB-seeded mode (production/dev) and unit/benchmark MockMvc mode (empty repository mock) return all ~200+ algorithms cleanly.
     - `getAlgorithm(slug)` resolves `generatorsBySlug` or `catalogBySlug` before throwing `ALGORITHM_NOT_FOUND`.
     - `generateTrace(slug, request)` checks `generatorsBySlug`: if missing but present in `catalogBySlug`, throws `ApiException.unprocessable("TRACE_NOT_SUPPORTED", "Interactive step trace is not yet available for " + slug + "; use Java Sandbox or Reference view.")`.
     - `upsertSeedAlgorithms()` upserts all catalog + generator records idempotently on startup (`Order(2)` / seed runner).

### 5.3 Frontend Category-Wise UI & Visualizer Updates
- **Category Metadata Module (`frontend/src/features/visualizer/algorithmCategories.ts`):**
  Defines the ordered 14 categories matching the PDF (title, folder/icon label, short description, recommended learning order badge `1..14`, and `categoryKey`).
- **Category-Wise Catalog Drawer / Directory (`VisualizerPage.tsx` + `AlgorithmCatalogGrid.tsx`):**
  - Default `/visualizer` or collapsible **"Browse All 14 Categories"** explorer section showing category tabs/pills (`All Categories (200+)`, `1. Arrays & Basic Techniques (13)`, ..., `14. Concurrency & Advanced (5)`), search input (matches name, slug, or purpose), and **"Interactive Trace Only"** filter toggle.
  - Inside each selected category, algorithms are grouped by `subCategory` (when present, e.g., `6.1 Binary Tree`, `6.2 BST`, `6.3 Advanced Trees` or `8.1 1D DP`, `8.2 2D DP`, `8.3 Advanced DP`), sorted by `displayOrder`, showing cards/rows with Purpose, Time Complexity (including Best/Avg/Worst for sorting), Space Complexity, Stability badge (`Stable` / `Unstable` on sorting), and `Live Trace` vs `Java Reference` badge.
  - Grouped `<select>` (`<optgroup label="Category 1: Arrays & Basic Techniques">`) in the workspace header for fast switching while viewing an algorithm.
- **Visualizer Input & Canvas Routing (`VisualizerPage.tsx`):**
  - Drive input form fields dynamically from `detail.defaultInput` keys instead of hardcoding `detail.category === 'SEARCHING'`:
    - `detail.category === 'GRAPH'` → Graph Edges & Start Node form.
    - `defaultInput.arrayInput !== undefined` → Custom Array Input (`1..30` ints) + optional labeled numeric field when `defaultInput.targetValue !== undefined` (labeled `Window Size (k)` for `sliding-window-fixed`, `Target Amount` for `coin-change-dp`, `Target Value` for search algorithms).
    - `defaultInput.arrayInput === undefined && defaultInput.targetValue !== undefined` → Single bounded integer input `n` (for `fibonacci-dp`, `sieve-of-eratosthenes`), sending `{ targetValue: n }`.
  - Support `detail?.traceSupported === false` cleanly: skip `POST /trace`, display the algorithm's Purpose, Time/Space complexities, optional `detail.javaNote` callout, full `CodeBlock` reference Java code, **"Ask AI Tutor"** button (pre-loaded with the Java code), and **"Try in Java Sandbox"** link (`/sandbox`).
  - Retain DS Lab (`/ds-lab`) strictly scoped to interactive DS structures (`isDsLab === true`).

### 5.4 Sandbox Quick-Launch Support (Optional Enhancement Left to Builder)
- If a user clicks **"Run in Java Sandbox"** from a reference-only algorithm page, passing the algorithm's `referenceJavaCode` via router location state (`navigate('/sandbox', { state: { sourceCode: ... } })`) into `JavaSandboxPage` lets learners immediately compile and execute the Java snippet inside the Docker Java 21 sandbox.

---

## 6. Verification Plan
- **Backend Tests:**
  - `AlgorithmCatalogTest` / `AlgorithmServiceTest`: verify all 14 categories are populated, exact category coverage, `getAlgorithm` works for both `traceSupported = true` and `false`, `generateTrace` returns `422 TRACE_NOT_SUPPORTED` for reference-only slugs, and legacy `?category=SEARCHING`/`LINEAR_DS` filtering still returns expected results.
  - `AlgorithmTraceEngineTest`: test all existing 16 + all new interactive `TraceGenerator`s for `[1, maxLine]` active lines, final `DONE` step, `MAX_STEPS` compliance, and custom/edge inputs.
  - `OpenApiContractParityTest` + full `.\mvnw.cmd -B spotless:check checkstyle:check test`.
- **Frontend Tests:**
  - Update `visualizer.test.tsx` & add category-browsing/filtering/reference-only fallback unit tests.
  - Run `npm run lint`, `npm run format:check`, `npm run typecheck`, `npm test`, `npm run build`, and `npm run test:e2e`.
- **Live Docker Verification:**
  - Rebuild & start local Compose (`docker compose up -d --build`) to confirm Flyway `V2` migrates cleanly on the existing PostgreSQL volume, all 14 categories and ~200+ algorithms seed cleanly, and `http://localhost:5173/visualizer` displays all categories cleanly in Chrome.

---

## 7. Calls Settled & Open Implementation Details
- **Settled Design Calls:**
  - `javaNote` is a dedicated nullable field (`java_note` DB column + `AlgorithmDetailResponse.javaNote`) rather than concatenated into `description`.
  - `TraceRequest` retains `(arrayInput, targetValue, graphInput)` unchanged; scalar (`fibonacci-dp`, `sieve-of-eratosthenes`) and 2-param (`sliding-window-fixed`, `coin-change-dp`) generators use `targetValue` + `defaultInput` key-driven UI inputs.
  - All 30 table rows present in PDF Category 7 (`3 + 6 + 3 + 6 + 12 = 30`, vs. `28` printed in the PDF's Page 11 summary) are seeded so nothing from the PDF tables is dropped, and `binary-heap` remains preserved in `TREE` (`6.3`) for backward compatibility with existing routes.
- **Left to Builder:** Exact kebab-case slug choices for new catalog entries (keeping cross-category entries distinct, e.g., `floyds-cycle-detection` vs `linked-list-floyd-cycle`, `trie` vs `tree-trie`, `dijkstra` vs `greedy-dijkstra`) and UI spacing/responsive polish of the category selector.

---

## 8. Complete 14-Category Seed Inventory (From Source PDF)

- **Category 1 — `ARRAYS_TECHNIQUES` (`13`):**
  `Linear Search` *(Trace, existing)*, `Binary Search` *(Trace, existing)*, `Lower Bound / Upper Bound` *(Trace, new)*, `Kadane's Algorithm` *(Trace, new)*, `Moore's Voting Algorithm` *(Trace, new)*, `Dutch National Flag` *(Trace, new)*, `Two Pointers` *(Trace, new)*, `Sliding Window (Fixed)` *(Trace, new)*, `Sliding Window (Variable)`, `Prefix Sum` *(Trace, new)*, `Difference Array`, `Reservoir Sampling`, `Floyd's Cycle Detection`.
- **Category 2 — `SORTING` (`11`):**
  `Bubble Sort` *(Trace, existing, Stable)*, `Selection Sort` *(Trace, existing, Unstable)*, `Insertion Sort` *(Trace, existing, Stable)*, `Merge Sort` *(Trace, existing, Stable)*, `Quick Sort` *(Trace, existing, Unstable)*, `Heap Sort` *(Trace, new, Unstable)*, `Counting Sort` *(Trace, new, Stable)*, `Radix Sort` *(Trace, new, Stable)*, `Bucket Sort` *(Stable)*, `Shell Sort` *(Trace, new, Unstable)*, `Tim Sort (Java Arrays.sort for objects)` *(Stable, `javaNote`: `Arrays.sort(int[]) -> Dual-Pivot QuickSort (primitives). Arrays.sort(Object[]) -> TimSort (stable).`)*.
- **Category 3 — `STRINGS` (`11`):**
  `Naive Pattern Matching`, `KMP (Knuth-Morris-Pratt)`, `Rabin-Karp`, `Z-Algorithm`, `Manacher's Algorithm`, `Boyer-Moore`, `Aho-Corasick`, `Suffix Array`, `Suffix Tree`, `Trie (Prefix Tree)`, `Longest Common Prefix`.
- **Category 4 — `LINKED_LIST` (`12`):**
  `Traversal`, `Insertion / Deletion` *(Trace + DS Lab, existing `linked-list`)*, `Reverse Linked List (Iterative)`, `Reverse Linked List (Recursive)`, `Reverse in K-Groups`, `Floyd's Cycle Detection`, `Find Middle (Slow/Fast)`, `Merge Two Sorted Lists`, `Merge Sort on Linked List`, `Detect & Remove Loop`, `Intersection of Two Lists`, `LRU Cache (HashMap + DLL)`.
- **Category 5 — `STACK_QUEUE` (`14`):**
  `Stack using Array/LinkedList` *(Trace + DS Lab, existing `stack`)*, `Queue using Array/LinkedList` *(Trace + DS Lab, existing `queue`)*, `Circular Queue`, `Deque (Double-ended Queue)`, `Monotonic Stack`, `Largest Rectangle in Histogram`, `Trapping Rain Water (Stack)`, `Valid Parentheses`, `Min Stack`, `Sliding Window Maximum (Deque)`, `Infix -> Postfix`, `Postfix Evaluation`, `Priority Queue (Heap)`, `Circular Tour (Gas Station)`.
- **Category 6 — `TREE` (`27` PDF rows + preserved `binary-heap`):**
  - `6.1 Binary Tree (13)`: `Inorder Traversal (Recursive/Iterative)`, `Preorder Traversal`, `Postorder Traversal`, `Level Order (BFS)`, `Morris Traversal`, `Height / Depth`, `Diameter`, `Lowest Common Ancestor (LCA)`, `Mirror / Invert Tree`, `Check Balanced`, `Vertical Order Traversal`, `Boundary Traversal`, `Serialize / Deserialize`.
  - `6.2 Binary Search Tree (BST) (7)`: `BST Insert` *(Trace + DS Lab, existing `bst`)*, `BST Delete`, `BST Search`, `Validate BST`, `Kth Smallest/Largest`, `Floor / Ceil in BST`, `Inorder Successor/Predecessor`.
  - `6.3 Advanced Trees (7 + binary-heap)`: `AVL Tree (rotations)` *(Trace + DS Lab, existing `avl`)*, `Binary Heap` *(Trace + DS Lab, existing `binary-heap`)*, `Red-Black Tree`, `Segment Tree`, `Fenwick Tree (BIT)`, `Trie`, `Splay Tree`, `B-Tree / B+ Tree`.
- **Category 7 — `GRAPH` (`30` PDF table rows):**
  - `7.1 Traversal (3)`: `BFS` *(Trace, existing `bfs`)*, `DFS` *(Trace, existing `dfs`)*, `Iterative DFS`.
  - `7.2 Shortest Path (6)`: `Dijkstra` *(Trace, existing `dijkstra`)*, `Bellman-Ford`, `Floyd-Warshall`, `0-1 BFS`, `A* Search`, `Johnson's Algorithm`.
  - `7.3 Minimum Spanning Tree (MST) (3)`: `Kruskal's`, `Prim's`, `Boruvka's`.
  - `7.4 Connectivity & Components (6)`: `Union-Find (DSU)`, `Union-Find + Path Compression + Rank`, `Connected Components (BFS/DFS)`, `Tarjan's SCC`, `Kosaraju's SCC`, `Bridges & Articulation Points`.
  - `7.5 Topological & Others (12)`: `Kahn's Algorithm`, `DFS Topological Sort`, `Cycle Detection (Directed)`, `Cycle Detection (Undirected)`, `Bipartite Check`, `Eulerian Path/Circuit`, `Hamiltonian Path (Backtracking)`, `Max Flow — Ford-Fulkerson`, `Max Flow — Edmonds-Karp`, `Max Flow — Dinic's`, `Min Cut`, `Graph Coloring`.
- **Category 8 — `DYNAMIC_PROGRAMMING` (`28`):**
  - `8.1 1D DP (8)`: `Fibonacci (DP)` *(Trace, new)*, `Climbing Stairs`, `House Robber`, `Coin Change (min coins)` *(Trace, new)*, `Coin Change (ways)`, `LIS — DP`, `LIS — Binary Search (Patience)`, `Kadane's (DP variant)`.
  - `8.2 2D DP (13)`: `0/1 Knapsack`, `Unbounded Knapsack`, `Fractional Knapsack (Greedy)`, `Subset Sum`, `Partition Equal Subset Sum`, `Longest Common Subsequence (LCS)`, `Longest Common Substring`, `Edit Distance (Levenshtein)`, `Longest Palindromic Subsequence`, `Matrix Chain Multiplication`, `Egg Dropping`, `DP on Grids (unique paths)`, `Minimum Path Sum`.
  - `8.3 Advanced DP (7)`: `Interval DP`, `Tree DP`, `Digit DP`, `Bitmask DP`, `DP with State Compression`, `Catalan Number DP`, `Palindrome Partitioning DP`.
- **Category 9 — `GREEDY` (`12`):**
  `Activity Selection`, `Fractional Knapsack`, `Huffman Coding`, `Job Sequencing with Deadlines`, `Minimum Platforms`, `Jump Game`, `Gas Station (Circular Tour)`, `Candy Distribution`, `Merge Intervals`, `Interval Scheduling`, `Prim's / Kruskal's (Greedy)`, `Dijkstra (Greedy)`.
- **Category 10 — `BACKTRACKING` (`12`):**
  `N-Queens`, `Sudoku Solver`, `Rat in a Maze`, `Permutations`, `Combinations`, `Subsets / Power Set`, `Combination Sum`, `Word Search`, `Palindrome Partitioning`, `Generate Parentheses`, `Graph Coloring (Backtracking)`, `Hamiltonian Path`.
- **Category 11 — `BIT_MANIPULATION` (`12`):**
  `Check Even/Odd`, `Set/Clear/Toggle Bit`, `Count Set Bits (Brian Kernighan)`, `Count Set Bits (Lookup Table)`, `Is Power of Two`, `XOR Swap`, `Find Single Number (XOR)`, `Two Single Numbers`, `Subset Generation (Bitmask)`, `Gray Code`, `Next Power of Two`, `Reverse Bits`.
- **Category 12 — `MATHEMATICAL` (`15`):**
  `Euclidean GCD`, `Extended Euclidean`, `LCM`, `Sieve of Eratosthenes` *(Trace, new)*, `Segmented Sieve`, `Fast Exponentiation`, `Modular Inverse`, `Chinese Remainder Theorem`, `Miller-Rabin Primality`, `Fermat's Little Theorem`, `Catalan Numbers`, `Pascal's Triangle`, `nCr mod p (Factorials)`, `Matrix Exponentiation`, `Newton's Method (sqrt)`.
- **Category 13 — `COMPUTATIONAL_GEOMETRY` (`6`):**
  `Convex Hull (Graham Scan)`, `Convex Hull (Jarvis March)`, `Line Intersection`, `Point in Polygon`, `Closest Pair of Points`, `Sweep Line Algorithm`.
- **Category 14 — `CONCURRENCY_ADVANCED` (`5`):**
  `Producer-Consumer (BlockingQueue)`, `Thread Pool (ExecutorService)`, `Fork/Join Framework`, `CompletableFuture`, `Synchronization (locks, semaphores)`.
