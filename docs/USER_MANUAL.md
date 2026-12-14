# AlgoViz Java — User Manual

**Document ID:** AVJ-DOC-20  
**Version:** 1.2  
**Date:** 2026-12-14  
**Project:** AlgoViz Java – AI-Powered Interactive Java Data Structures and Algorithms Learning Platform  
**Audience:** Students, Instructors, and Platform Administrators

---

## 1. Getting Started & Navigation Overview

AlgoViz Java opens at two interactive public entry pages backed by live platform showcase data (`GET /api/v1/public/showcase`):
- **Interactive Home (`/`):** Features a live multi-paradigm **Trace Playground** (`Bubble Sort`, `KMP String`, `0/1 Knapsack`, and `N-Queens` powered by `POST /api/v1/public/trace-preview` with offline fallback), a filterable **14-Category Directory Explorer** across all `209` seeded algorithms with direct deep links to `/visualizer/:slug` and `/sandbox`, and live platform telemetry counters.
- **System Architecture (`/about`):** Features an interactive **4-Stage Architecture Pipeline Explorer**, a **Sandbox Threat Defense Simulator** illustrating real Docker/JVM isolation guards (`--network=none`, `seccomp-jvm21.json` `SCMP_ACT_ERRNO`, `SANDBOX_RUN_TIMEOUT_MS=3000`, `_AlgoVizRunner` nonce verification), and the `3` seeded progression courses.

From the shared navigation bar (`PublicNavbar`), visitors can switch between **Light** and **Dark** themes, inspect live platform health (`API: UP`), sign in (`/login`), or register a new learner account (`/register`). Once signed in, the public header automatically displays quick-launch shortcuts to `Dashboard`, `Visualizer`, `Sandbox`, and `Courses`, and protected deep links clicked while signed out resume cleanly after login.

> [!NOTE]
> Self-registration always provisions a **Student (`STUDENT`)** account. **Instructor** accounts are created or promoted by a platform **Administrator**.

### Workspace Sidebar (`AppShell`)
Once signed in, the left navigation rail gives role-appropriate access:
- **Learning:**
  - `Dashboard` (`/dashboard`): Personalized learning summary, XP/streak progress, recent activity timeline, and quick resume actions.
  - `Courses & Lessons` (`/courses`): Published Java DSA courses, topics, structured lessons, and topic MCQ assessments.
  - `Algorithm Visualizer` (`/visualizer` or `/visualizer/:slug`): Interactive step-by-step algorithm visualization workspace.
  - `DS Laboratory` (`/ds-lab`): Interactive Stack, Queue, Linked List, BST, Binary Heap, and AVL Tree manipulation workspace.
  - `Java Sandbox` (`/sandbox`): Freeform Java 21 editor & `stdin` runner powered by the isolated Docker sandbox.
  - `Coding Challenges` (`/challenges`): Filterable algorithmic coding problems with public sample tests and automated hidden-test grading.
  - `Mastery Analytics` (`/analytics`): Topic mastery percentages, XP & earned badge showcase, personalized weakest-topic recommendations, and opt-in leaderboard controls.
- **Account Settings:** Available via `/settings/profile` (display name, bio, theme preference, daily study goal minutes, opt-in leaderboard flag, and password change).
- **Authoring (`INSTRUCTOR` / `ADMIN`):** `Instructor Studio` (`/instructor`).
- **Governance (`ADMIN`):** `Admin Console` (`/admin`).

---

## 2. Student Guide

### 2.1 Browsing Courses, Lessons & Completion Tracking
1. Open **Courses & Lessons** (`/courses`) and browse the `3` seeded progression courses (*Java Data Structures & Algorithms Foundations*, *Java Core Structures & Graph Algorithms*, and *Java Algorithmic Paradigms & Advanced Topics*).
2. Expand any of the `8` published topics spanning all `14` DSA categories to launch a lesson (`/lessons/:slug`), linked visualizer, coding challenge, or topic MCQ assessment (`/assessments/:slug`).
3. Inside a lesson, review the Markdown concept breakdown, Big-O time/space complexity notes, and reference Java 21 code snippet. Click **Mark Completed** (idempotent per lesson) to record your progress and trigger XP/streak updates.

### 2.2 Algorithm Visualizer & DS Laboratory
- **Category-Wise Catalog (`209` Algorithms across `14` Categories, including `39` Live Interactive Visualizers):**
  - Click **Browse Categories (14)** inside `/visualizer` (or use the category-grouped dropdown) to browse all `14` DSA categories in curriculum order, filter by category pills or keyword search, and launch any module:
    1. *Arrays & Basic Techniques (`13`):* `9` live traces (`linear-search`, `binary-search`, `lower-upper-bound`, `kadane-algorithm`, `moores-voting`, `dutch-national-flag`, `two-pointers`, `sliding-window-fixed`, `prefix-sum`) + reference modules.
    2. *Sorting Algorithms (`11`):* `9` live traces (`bubble-sort`, `selection-sort`, `insertion-sort`, `merge-sort`, `quick-sort`, `heap-sort`, `counting-sort`, `radix-sort`, `shell-sort`) + reference modules.
    3. *String Algorithms (`11`):* `3` live traces (`kmp-pattern-matching`, `rabin-karp`, `z-algorithm`) rendered via **String Pattern Matcher** + reference modules.
    4. *Linked List Algorithms (`12`)* (`linked-list` live), *Stack & Queue Algorithms (`14`)* (`stack`, `queue` live), *Tree Algorithms (`28`)* (`bst`, `binary-heap`, `avl` live), *Graph Algorithms (`30`)* (`bfs`, `dfs`, `dijkstra` live).
    5. *Dynamic Programming (`28`):* `5` live traces (`fibonacci-dp`, `coin-change-dp` + 2D grid traces `zero-one-knapsack`, `longest-common-subsequence`, `edit-distance`) + reference modules.
    6. *Greedy (`12`)*, *Backtracking (`12`)* (`3` live traces: `n-queens`, `subsets-power-set`, `permutations`), *Bit Manipulation (`12`)*, *Mathematical (`15`)* (`sieve-of-eratosthenes` live), *Computational Geometry (`6`)*, *Concurrency & Advanced (`5`)*.
- **Interactive Traces vs Reference-Only Modules:**
  - Algorithms marked **Live Trace** (`39` modules) render animated visual diffs across specialized canvases (**Array/Bars**, **Graph/Tree**, **String Pattern Matcher** with LPS/Z-Array strips, **2D DP Grid**, and **Backtracking Board & Paths**) with dynamic inputs (`textInput`/`patternInput`, `Weights` + `Values` + `Capacity W`, `Board Size N`, or integer arrays up to `30` elements per `BR-002`).
  - **Reference-Only** modules (`170` modules) display complexity analysis, stability & Java implementation notes (`javaNote`), and full Java 21 source code without calling `/trace`. Click **Try in Java Sandbox** to open `/sandbox` pre-loaded with a compilable `public class Main` wrapper around the module's reference Java code.
- **Synchronized Code & Playback Controls:**
  - Use the transport controls (**Play / Pause**, **Previous Step**, **Next Step**, **Reset**, step scrubber, and speed selector from `0.25x` to `4x`) or focus the player and use keyboard shortcuts:
    `Space` (Play / Pause) · `ArrowRight` (Next step) · `ArrowLeft` (Previous step) · `Home` (First step) · `End` (Last step).
  - Watch the highlighted `activeLine` inside the Java 21 panel update in lockstep with live variable states, comparison/swap counters, and natural-language step narration.
- **Custom Input Validation:**
  - Enter comma-separated integers (up to `30` elements) or target keys and click **Apply Input** (arrays above 30 elements are rejected with a clear validation banner per `BR-002`).
- **DS Laboratory (`/ds-lab`):**
  - Select Stack, Queue, Linked List, BST, Heap, or AVL, then execute interactive operations (`PUSH`, `POP`, `ENQUEUE`, `DEQUEUE`, `INSERT_HEAD`, `INSERT_TAIL`, `DELETE_VALUE`, `INSERT_NODE`, `EXTRACT_ROOT`, `SEARCH`) with animated structural diffs.

### 2.3 Java 21 Sandbox & Coding Challenges
- **Freeform Java Sandbox (`/sandbox`):**
  1. Write Java 21 code inside the Monaco editor (public class `Main` with `public static void main(String[] args)`).
  2. Supply optional `stdin` input and click **Run Java**.
  3. Watch real-time execution status transitions (`QUEUED` -> `COMPILING` -> `RUNNING` -> `COMPLETED` / `COMPILE_ERROR` / `RUNTIME_ERROR` / `TIMEOUT`) streamed via SSE with bounded `stdout`, `stderr`, exit code, and timing telemetry. Drafts save automatically or on demand per context.
- **Coding Challenges (`/challenges` & `/challenges/:slug`):**
  1. Inspect the problem description, method signature starter code, constraints, and **Public Sample Tests**.
  2. **Save Draft** preserves your unfinished code in PostgreSQL (`code_drafts`).
  3. **Submit Solution** grades your `Solution` inside the hardened sandbox against both public and hidden test cases. Hidden test payloads and expected outputs are never exposed to browsers (`BR-003`), returning pass counts (e.g., `3/3`) and final verdict (`ACCEPTED`, `WRONG_ANSWER`, `COMPILE_ERROR`, `RUNTIME_ERROR`, `TIMEOUT`, or `SECURITY_VIOLATION`).

### 2.4 Context-Aware AI Tutor Drawer
Click **Ask AI Tutor** from the header bar or directly inside Lessons, Visualizers, Sandbox, or Coding Challenges:
- **Five Structured Modes:**
  1. `Explain Algorithm` (`EXPLAIN_ALGORITHM`): Concept invariants, complexity trade-offs, and intuition.
  2. `Explain Code` (`EXPLAIN_CODE`): Walkthrough of your current code or reference implementation.
  3. `Get Hint` (`HINT`): Socratic next-step guidance — full solution code is automatically withheld/redacted so hints never spoil coding challenges.
  4. `Debug Error` (`DEBUG_ERROR`): Explains Java compiler or runtime errors using your code and bounded compiler output.
  5. `Practice Q (P2)` (`GENERATE_PRACTICE_QUESTION`): Generates a topic-aligned supplemental Java DSA practice prompt.
- **Quota & Graceful Fallback:**
  - The drawer displays remaining daily AI requests. Repeated normalized questions return instantly from Redis cache (`CACHE` badge), while quota exhaustion or upstream API unavailability cleanly switches to **Fallback Mode**, serving curated curriculum-grounded guidance.

### 2.5 MCQ Assessments, Mastery Analytics & Gamification
- **Topic MCQ Assessments (`/assessments/:slug`):** Answer multiple-choice questions and submit for immediate percentage scoring, pass/fail status, and per-question answer explanations (hidden prior to submission).
- **Mastery Analytics (`/analytics`):**
  - Reviews overall mastery percentage combining lesson completions, challenge pass rates, and quiz attempts.
  - Highlights weakest topics with direct links back to target lessons, visualizers, challenges, or quizzes.
  - Displays **Earned Badges** (`8` platform badges spanning lesson completion, challenge solves, 100% quiz mastery, 3-day & 7-day UTC study streaks, and `250+` XP) alongside the opt-in leaderboard (managed in `/settings/profile`).

---

## 3. Instructor Guide (`/instructor`)

Accessible to `INSTRUCTOR` and `ADMIN` roles via **Instructor Studio** (`Instructor Content Studio`):
1. **Courses & Topics:** Create draft courses (`Create Draft Course`) and ordered topics, or publish/unpublish existing items (students only see `PUBLISHED` items per `BR-006`).
2. **Lessons:** Author lesson Markdown explanations, Big-O complexity strings, Java 21 reference code, and optional linked algorithm slugs (`Create Draft Lesson`). Publishing a lesson automatically indexes curriculum Markdown chunks for RAG search and clears stale course/AI caches.
3. **Coding Challenges & Test Suites:** Create draft challenges with method signatures, starter code, and JSON lists of public/hidden test cases (publishing requires at least one non-hidden sample test case).
4. **MCQ Assessments:** Create topic-linked quizzes with multiple options and explanations, then publish when ready for learners.

---

## 4. Administrator Guide (`/admin`)

Accessible strictly to `ADMIN` accounts via **Admin Console** (`Admin Governance Console`):
1. **User Management & Instructor Provisioning:** Search/filter users by role (`STUDENT`, `INSTRUCTOR`, `ADMIN`), provision new Instructor accounts (`POST /api/v1/admin/users/instructors`), mutate roles, or suspend/reactivate accounts (immediately revoking refresh tokens). Self-demotion or suspending the last remaining Admin is blocked (`409 Conflict`).
2. **AI Quota & Sandbox Governance:** Inspect live daily AI usage, cache hit metrics, and sandbox queue/failure counts; adjust configurable per-user daily limits, global daily limits, or toggle Gemini access (`Save Quota Configuration`).
3. **Audit Logs:** Review immutable administrative audit trail entries recording actor IDs, target actions, metadata, and UTC timestamps.
