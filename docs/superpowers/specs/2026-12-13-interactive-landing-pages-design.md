# AlgoViz Java — Interactive Public Landing & Architecture Pages Design Spec

**Date:** 2026-12-13  
**Base Branch:** `main` (`07ef4a1`)  
**Scope:** Redesign `/` (`LandingPage`) and `/about` (`AboutPage`) to be visually distinctive, platform-grounded, and genuinely interactive through both a safe public backend API and live multi-paradigm client playgrounds.

---

## 1. Security & Public API Boundary (`/api/v1/public/**`)

Keep all authenticated endpoints (`/api/v1/algorithms/**`, `/api/v1/courses/**`, `/api/v1/challenges/**`, `/api/v1/executions/**`, `/api/v1/ai/**`, `/api/v1/admin/**`, `/api/v1/instructor/**`) strictly behind JWT auth (`401 UNAUTHORIZED` when unauthenticated).

Expose **two strictly read-only/sandboxed public endpoints** in `SecurityConfig`:
1. **`GET /api/v1/public/showcase` (`PublicShowcaseController`):**
   - Aggregates live platform metrics (`totalAlgorithms`, `liveTraceCount`, `categoryCount`, `courseCount`, `lessonCount`, `challengeCount`, `ragDocumentCount`) plus `List<AlgorithmSummary>` (`209` algorithms) and public `CourseCardSummary` (`3` published courses: `slug`, `title`, `description`, `difficulty`, `topicCount`, `lessonCount`) — exposing zero user PII, emails, audit logs, or hidden test payloads.
2. **`POST /api/v1/public/trace-preview` (`PublicShowcaseController`):**
   - Accepts `{ slug, arrayInput?, textInput?, patternInput?, valuesInput?, targetValue? }` strictly for a curated 4-slug showcase allowlist: `bubble-sort`, `kmp-pattern-matching`, `zero-one-knapsack`, `n-queens`.
   - Rejects non-allowlisted slugs cleanly with `403` / `400 INVALID_INPUT` and delegates allowlisted requests directly to `AlgorithmModuleService.generateTrace(...)`.

Sync both endpoints + DTO schemas into `docs/API_SPECIFICATION.yaml` (validated by `OpenApiContractParityTest`) and `frontend/src/types/api.ts`.

---

## 2. Shared Public Navigation & Auth-Aware UX (`PublicNavbar`)

Extract `frontend/src/features/public/PublicNavbar.tsx` shared by both `/` and `/about`:
- Brand mark (`AlgoViz Java` linking to `/`), page switcher (`Interactive Home` `/` vs `Architecture` `/about`), live `API: UP` / `DEGRADED` / `CHECKING` health badge, and `Toggle color theme` button.
- **Auth-Aware Quick Launch Bar (`useAuth()`):**
  - When unauthenticated: `Sign In` (`/login`) + `Get Started Free` (`/register`).
  - When authenticated (`isAuthenticated && user`): user chip (`user.displayName`) + direct workspace shortcuts (`Dashboard` `/dashboard`, `Visualizer` `/visualizer`, `Java Sandbox` `/sandbox`, `Courses` `/courses`).

---

## 3. `/` (`LandingPage.tsx`) — Interactive Platform Experience

Preserve crisp accessibility & test hooks (`AlgoViz Java`, heading `Interactive Java Data Structures & Algorithms Platform`, `API: UP`, `Toggle color theme`), structured around a bespoke **Compiler-Trace Blueprint** layout (clean coordinate backdrop grid without noisy gradients, `JetBrains Mono` readouts, `motion-reduce` friendly):

1. **Hero Section — Live Telemetry + Multi-Paradigm Interactive Playground:**
   - **Left Column:** Headline, concise description covering `209` algorithms across `14` categories, `39` live traces, Docker sandbox, and `212`-doc RAG tutor; auth-aware primary/secondary CTAs; live telemetry counters populated from `/api/v1/public/showcase` (with deterministic fallback stats when API showcase is offline).
   - **Right Column (`PublicTracePlayground`):** Interactive 4-tab switcher powered directly by AlgoViz's real visualizer renderers (`ArrayBarRenderer`, `StringPatternRenderer`, `DpGridRenderer`, `BacktrackingBoardRenderer`) and `/api/v1/public/trace-preview` (with built-in local fallback trace sequences when unmocked in isolated tests):
     - `Bubble Sort` (`bubble-sort`): editable comma-separated array input.
     - `KMP String` (`kmp-pattern-matching`): editable text & pattern + live LPS table strip.
     - `0/1 Knapsack` (`zero-one-knapsack`): interactive capacity (`0–15`) & 2D DP table.
     - `N-Queens` (`n-queens`): interactive board size (`4–6`) & live backtracking chessboard.
     - Built-in **Play / Pause**, **Step Back / Forward**, **Reset**, step explanation banner, synchronized active Java line bar, and **`Open Full Visualizer ->`** link (`/visualizer/${slug}`).
2. **Section 2 — Interactive 14-Category Directory Explorer:**
   - Compact filterable directory powered by `/api/v1/public/showcase` (`ALGORITHM_CATEGORIES`), offering 14 category pills with live counts, a 3-way **All / Live Trace Only / Reference Only** segmented filter, and keyword search.
   - Each algorithm card displays its `subCategory`, `timeComplexity`, `spaceComplexity`, and `stable` (`Stable` / `Unstable` when non-null) badges alongside two deep links: **`Visualize`** (`/visualizer/${slug}`, which provides per-algorithm **`Try in Java Sandbox`** pre-wrapping the algorithm's reference Java code) and **`Explore Sandbox`** (`/sandbox`, opening the standalone Java 21 sandbox — `PublicShowcaseResponse` intentionally keeps `AlgorithmSummary` compact without sending 209 full Java source strings anonymously).
3. **Section 3 — Platform Capabilities Strip:**
   - Clean 4-pillar summary linking visitors to Visualization, Isolated Sandbox, RAG AI Tutor, and Mastery Analytics.

---

## 4. `/about` (`AboutPage.tsx`) — Interactive Architecture & Security Explorer

Replace static architectural cards on `/about` with 3 interactive inspection panels sharing `PublicNavbar`:
1. **Interactive 4-Stage Architecture Pipeline:** Visitors click any subsystem (`1. React 19 Split UI` -> `2. Spring Boot 3 Modular API` -> `3. Docker Java 21 Sandbox` -> `4. Gemini + 212-Doc RAG`) to inspect real module responsibilities, key guarantees, and live metrics from `/api/v1/public/showcase`.
2. **Interactive Sandbox Threat Simulator:** Interactive scenario selector (`System.exit(0)`, `Network Exfiltration`, `Stdout Verdict Forge`, `Infinite Loop`, `Fork Bomb / Memory Exhaustion`) illustrating the exact enforced control (`_AlgoVizRunner` nonce/fd isolation, `--network=none`, `seccomp-jvm21.json`, `3000 ms` timeout, `64` PIDs / `256 MB` cap).
3. **Interactive 3-Course & 14-Category Progression Explorer:** Displays live seeded courses (`Java Data Structures & Algorithms Foundations`, `Java Core Structures & Graph Algorithms`, `Java Algorithmic Paradigms & Advanced Topics`) and links directly to `/courses`, `/challenges`, or `/register`.
