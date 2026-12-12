# AlgoViz Java — Screen Specifications & UI Wireframes

**Document ID:** AVJ-DOC-16  
**Version:** 1.0  
**Date:** 2026-12-05  
**Project:** AlgoViz Java – AI-Powered Interactive Java Data Structures and Algorithms Learning Platform  
**Author:** Individual Capstone Developer  
**Status:** Approved & Implemented (Step 9 Baseline)  

---

## 1. Purpose & Navigation Architecture

This document defines the screen-by-screen layouts, component structures, API bindings ([API_SPECIFICATION.yaml](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/docs/API_SPECIFICATION.yaml)), state handling (Loading, Empty, Error, Degraded Fallback), and Figma handoff structure across all **9 screen categories** prior to Step 10 project initialization.

### Global Application Shell (Authenticated)
- **Top Bar (`56px`):** Brand logo, breadcrumb / current topic context, AI Tutor quick toggle (`P1`), Theme Switch (`Light`/`Dark`/`System`), and User Profile menu (`Logout`, `Profile`).
- **Left Sidebar (`240px` collapsible on desktop, drawer on mobile):**
  - **Student Links:** Dashboard (`P0`), Courses & Lessons (`P0`), Algorithm Visualizer (`P0`/`P1`), DS Lab (`P0`/`P1`), Java Sandbox (`P0`), Coding Challenges (`P0`), Topic Analytics (`P1`).
  - **Instructor Links (`INSTRUCTOR`/`ADMIN`):** Content Studio (`P1`), Cohort Metrics (`P1`).
  - **Admin Links (`ADMIN`):** User & Role Governance (`P1`), Quotas & System Health (`P1`).

---

## 2. Screen Category Specifications (1–9)

### Category 1: Public Screens (`[P0]`)

#### 1.1 Landing Page (`/`)
- **Layout:** Hero section (value proposition + primary `Get Started` / `Sign In` CTAs + interactive non-auth Bubble Sort preview card), 4-pillar Feature Grid (Synchronized Viz, Hardened Java Sandbox, Grounded AI Tutor, Mastery Analytics), Technology & Security Trust Strip, and Footer.
- **API Binding:** Optional `GET /api/v1/health` status pill.

#### 1.2 About / Platform Architecture Page (`/about`)
- **Layout:** Academic overview of AlgoViz Java, supported Java 21 DSA coverage (`P0`/`P1`/`P2` badge legend), sandbox security guarantees overview, and quick links to Register/Login.

---

### Category 2: Authentication Screens (`[P0]`)

#### 2.1 Login (`/login`) & 2.2 Register (`/register`)
- **Layout:** Centered `420px` card over calm background with Theme toggle in corner.
- **Fields (`Register`):** `displayName`, `username`, `email`, `password` (with inline complexity meter + show/hide toggle). Displays clear notice that public signup registers a `STUDENT` account (`BR-001`).
- **API Binding:** `POST /api/v1/auth/login`, `POST /api/v1/auth/register`.
- **States:** Field-level `400` errors, `409` duplicate email/username banner, `429` rate-limit countdown notice.

#### 2.3 Password & Profile Settings (`/settings/profile`)
- **Layout:** Two stacked cards: Profile Info (`displayName`, `bio`, `themePreference`, `dailyGoalMinutes`, optional P2 `leaderboardOptIn`) and Change Password (`currentPassword`, `newPassword`).
- **API Binding:** `GET/PATCH /api/v1/users/me`, `POST /api/v1/auth/change-password`.

---

### Category 3: Student Learning Screens (`[P0]`)

#### 3.1 Student Dashboard (`/dashboard`)
```text
+-------------------------------------------------------------------+
| Welcome back, [Display Name]                [Resume Last Lesson]  |
+-------------------+-------------------+---------------------------+
| Lessons Completed | Challenges Solved | P1 Mastery / P2 Streak    |
|     8 / 24        |      5 / 18       |       68%  |  4 days      |
+-------------------+-------------------+---------------------------+
| Active Courses (Progress Bars)   | Recent Activity Feed           |
| - Java Sorting & Searching [60%] | - Solved: Two Sum (ACCEPTED)   |
| - Linear Data Structures   [40%] | - Completed: Bubble Sort       |
+----------------------------------+--------------------------------+
```
- **API Binding:** `GET /api/v1/analytics/me/summary`, `GET /api/v1/courses`, plus `P1` `GET /api/v1/analytics/me/topics` and `P2` `GET /api/v1/gamification/me`.

#### 3.2 Course Catalog & Course Detail (`/courses`, `/courses/:slug`)
- **Catalog:** Filterable by difficulty (`BEGINNER`/`INTERMEDIATE`/`ADVANCED`); cards show title, difficulty badge, topic/lesson count, and completion progress bar.
- **Course Detail:** Accordion/ordered Topic list showing Lessons (with completion checkmark + linked Visualizer pill) and topic Coding Challenges / MCQ Quiz links.
- **API Binding:** `GET /api/v1/courses`, `GET /api/v1/courses/{slug}`.

#### 3.3 Lesson Viewer (`/lessons/:slug`)
- **Layout:** Left/main column: Rendered Markdown lesson + Time/Space complexity badges + `Mark Lesson Complete` button + action bar (`Open in Visualizer`, `Ask AI Tutor`). Right column: Read-only Monaco Java 21 reference snippet with Copy button.
- **API Binding:** `GET /api/v1/lessons/{slug}`, `POST /api/v1/lessons/{lessonId}/complete`.

---

### Category 4: Algorithm Visualization & DS Lab Screens (`[P0` / `P1` / `P2]`)

#### 4.1 Algorithm Visualizer Workspace (`/visualizer/:slug`)
```text
+-----------------------------------------------------------------------------+
| [Algo Selector: Bubble Sort v]  Input: [ 5, 1, 4, 2, 8 ]  [Apply] [Reset]   |
+---------------------------------------+-------------------------------------+
|   Animated SVG / D3 Canvas            |  Synchronized Java 21 (Monaco)      |
|   [5]   [1]   [4]   [2]   [8]         |  1  void bubbleSort(int[] a) {      |
|    ^compare^                          |  2    for (int i=0; i<n-1; i++)     |
|                                       |->3      if (a[j] > a[j+1]) {  <SYNC |
|   Metrics: Comp: 3 | Swaps: 1 | 4/18  |  4        swap(a, j, j+1);          |
|   Narration: "Compare index 0 and 1"  +-------------------------------------+
|                                       |  Variables: i=0, j=0, swapped=true  |
+---------------------------------------+-------------------------------------+
|  [|<]  [<]  [Play/Pause]  [>]  [>|]   ===o=========== Step 4/18  Speed: 1x  |
+-----------------------------------------------------------------------------+
```
- **Supported Renderers (`P0`->`P2`):**
  - `ArrayBarRenderer` (`P0`): Bubble, Selection, Insertion, Merge, Quick Sort; Linear & Binary Search.
  - `LinearStructureRenderer` (`P0`): Stack, Queue, Singly Linked List (DS Lab operation bar: `Push`/`Pop`/`Enqueue`/`Dequeue`/`Insert`/`Delete`).
  - `TreeRenderer` (`P1`/`P2`): BST, Binary Heap, and P2 AVL Tree rotations.
  - `GraphRenderer` (`P1`/`P2`): BFS, DFS, and P2 Dijkstra (edge weights + visited queue/stack display).
- **API Binding:** `GET /api/v1/algorithms`, `GET /api/v1/algorithms/{slug}`, `POST /api/v1/algorithms/{slug}/trace`, `POST /api/v1/ds-lab/{structure}/step`.
- **States:** `400` inline validation banner for empty/oversized inputs (`> 30` elements); keyboard navigation (`Space`, `Left`, `Right`, `Home`, `End`).

---

### Category 5: Java Code Editor & Sandbox Screens (`[P0]`)

#### 5.1 Freeform Java 21 Sandbox (`/sandbox`)
- **Layout:** Left/top toolbar (Template reset, Draft saved indicator, **`Run Java`** primary button). Split workspace: Monaco Java 21 Editor (`Main.java`) on left; right column stacked into **Custom Stdin Input** + **Execution Console** (status pill `QUEUED`/`COMPILING`/`RUNNING`/`COMPLETED`/`TIMEOUT`, `stdout`, `stderr`, `javac` error badges linked to editor lines, runtime `ms`).
- **API Binding:** `GET/PUT /api/v1/drafts`, `POST /api/v1/executions`, `GET /api/v1/executions/{jobId}/events` (SSE with `GET /api/v1/executions/{jobId}` fallback).

---

### Category 6: AI Tutor Interface (`[P1` / `P2]`)

#### 6.1 Contextual AI Tutor Drawer (Accessible inside Lesson, Visualizer, Sandbox & Challenge)
- **Header:** Mode selector pills (`Explain Algorithm`, `Explain Code`, `Get Hint`, `Debug Error`, plus `P2 Generate Question`), remaining daily quota pill (`18/25 left today`), and active context badge (`Lesson: Bubble Sort` or `Challenge: Two Sum`).
- **Response Feed:** Markdown + syntax-highlighted Java snippets + subtle provider tag (`Gemini`, `Cached`, or `Fallback Guidance` amber notice if quota/API degraded).
- **Guardrail UI:** `Hint` mode visually reminds learners that full spoiler solutions are withheld; never sends hidden test case data.
- **API Binding:** `POST /api/v1/ai/tutor/ask`, `GET /api/v1/ai/tutor/quota`.

---

### Category 7: Practice & Assessment Screens (`[P0` / `P1]`)

#### 7.1 Challenge Catalog (`/challenges`)
- **Layout:** Filter bar (topic dropdown, difficulty chips `EASY`/`MEDIUM`/`HARD`, solved status filter) + paginated challenge table/cards.
- **API Binding:** `GET /api/v1/challenges`.

#### 7.2 Coding Challenge Workspace (`/challenges/:slug`)
- **Layout:** 2-column IDE split:
  - **Left Pane (Tabs):** `Problem` (Markdown statement + public sample test cases only) | `Submissions` (own attempt history + verdicts).
  - **Right Pane:** Monaco `Solution.java` editor + `Run Sample` / `Submit Solution` buttons + Verdict Console (per-public-test diff + aggregate `X/Y tests passed` for hidden suite without leaking hidden inputs) + AI Tutor drawer trigger (`P1`).
- **API Binding:** `GET /api/v1/challenges/{slug}`, `POST /api/v1/challenges/{slug}/submit`, `GET /api/v1/challenges/{slug}/submissions`, `GET /api/v1/executions/{jobId}/events`.

#### 7.3 Topic MCQ Assessment (`/assessments/:slug`) `[P1]`
- **Layout:** Question progress bar (`Question 3 of 10`), clean radio card list, submit button with confirmation if unanswered questions remain, and post-submission graded review showing score, pass/fail badge, and per-question explanations.
- **API Binding:** `GET /api/v1/assessments/{slug}`, `POST /api/v1/assessments/{slug}/submit`, `GET /api/v1/assessments/{slug}/attempts`.

#### 7.4 Analytics & P2 Gamification (`/analytics`) `[P1` / `P2]`
- **Layout:** Topic Mastery breakdown bars/table (`lessonsPct`, `challengesPct`, `quizBestPct`, overall `masteryPct`), plus `P2` Earned Badges grid, Streak counter, Weakest-Topic Recommendation cards, and Opt-In Leaderboard.
- **API Binding:** `GET /api/v1/analytics/me/topics`, plus `P2` `GET /api/v1/analytics/me/recommendations`, `GET /api/v1/gamification/me`, `GET /api/v1/gamification/leaderboard`.

---

### Category 8: Instructor Dashboard Screens (`[P1]`)

#### 8.1 Instructor Content Studio (`/instructor`)
- **Layout:** Role-guarded (`INSTRUCTOR`/`ADMIN`) tabbed workspace:
  - `Courses & Topics`: Create/edit courses & topics, toggle `DRAFT` / `PUBLISHED`.
  - `Lessons`: Split Markdown editor + Java 21 reference snippet editor + algorithm link selector + publish toggle.
  - `Challenges`: Statement editor + `Solution` template + dynamic public/hidden test-case builder (`isHidden` switch).
  - `Assessments`: MCQ builder with choices, answer key selector, and explanation editor.
  - `Cohort Analytics`: Aggregate KPI cards (total students, avg lesson completion, challenge acceptance rate, avg quiz score).
- **API Binding:** All `/api/v1/instructor/**` endpoints.

---

### Category 9: Admin Dashboard Screens (`[P1]`)

#### 9.1 Admin Governance & Telemetry Console (`/admin`)
- **Layout:** Role-guarded (`ADMIN` only) 3-tab console:
  - `Users & Roles`: Searchable user table, `Provision Instructor` modal, `Change Role` & `Suspend/Activate` actions (with confirmation dialog and `409` self-demotion protection messaging).
  - `System & Quotas`: Service health badges (`API`, `Postgres`, `Redis`, `Sandbox Queue Depth`), AI today calls vs. fallback count, and editable `AI Quota Configuration` form (`dailyUserLimit`, `dailyGlobalLimit`, `maxPromptChars`, `cacheTtlSeconds`, `aiEnabled` master toggle).
  - `Audit Logs`: Filterable immutable audit log table (`action`, `actor`, `target`, `timestamp`, expandable `detailsJson`).
- **API Binding:** All `/api/v1/admin/**` endpoints.

---

## 3. Figma File Organization & Pre-Code Approval Checklist

When transferring these specifications into the Figma design workspace:
1. **Pages Structure:** `00_Tokens_Light_Dark` -> `01_UI_Primitives` -> `02_Public_Auth` -> `03_Student_Learning` -> `04_Visualizer_DSLab` -> `05_Sandbox_Challenges_AI` -> `06_Instructor_Admin` -> `07_Mobile_Responsive`.
2. **Pre-Implementation Verification:**
   - [x] Every OpenAPI path in `docs/API_SPECIFICATION.yaml` maps to an explicit screen/action above.
   - [x] Dark & Light theme CSS tokens, typography, spacing, buttons, cards, forms, modals, breakpoints, and WCAG 2.1 AA rules are defined in `docs/DESIGN_SYSTEM.md`.
   - [x] Zero application source code, package installs, or `.sql` Flyway files exist prior to Step 10 approval.
