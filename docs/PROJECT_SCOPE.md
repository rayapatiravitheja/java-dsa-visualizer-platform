# AlgoViz Java — Project Scope & Boundaries

**Document ID:** AVJ-DOC-04  
**Version:** 1.0  
**Date:** 2026-12-05  
**Project:** AlgoViz Java – AI-Powered Interactive Java Data Structures and Algorithms Learning Platform  
**Author:** Individual Capstone Developer  

---

## 1. Scope Governance & Priority Model

Because **AlgoViz Java** is built by **one individual developer** targeting a **16-week planning objective**, all functional capabilities are classified into three explicit priority tiers:

- **P0 — Essential Working Platform:** Mandatory core required for a complete, secure, functional, and defensible capstone platform (targeted for end-to-end completion by **Week 10**, hardened and verified through **Weeks 15–16**).
- **P1 — Important Learning & AI Features:** High-value educational, AI tutoring, assessment, and management features planned immediately after P0 stability (**Weeks 11–13**).
- **P2 — Advanced Enhancements:** Value-add extensions executed in **Week 14** only if P0 and P1 pass all verification gates without consuming QA buffer.

---

## 2. Functional Scope by Priority Tier

### 2.1 P0 — Essential Working Platform (Must-Have MVP)

| Domain | P0 Capabilities |
| :--- | :--- |
| **Authentication & RBAC** | Student self-registration, secure login/logout, JWT access + Redis refresh token rotation, BCrypt hashing, role enforcement (`STUDENT`, `INSTRUCTOR`, `ADMIN`), basic profile view/update. |
| **Learning Management (LMS)** | Browse courses, topics, and lessons; view formatted explanations + synchronized reference Java code; mark lessons complete; Git-seeded initial DSA curriculum pack. |
| **Algorithm Visualization Engine (Core)** | Reusable `TraceEvent` schema & playback engine (`play`, `pause`, `stepForward`, `stepBackward`, `seek`, `speed`, `customInput`, Java line sync, variable watch panel). Validated on **Bubble Sort** first, then covering:<br>• **Sorting:** Bubble, Selection, Insertion, Merge, Quick Sort<br>• **Searching:** Linear Search, Binary Search<br>• **Linear DS:** Stack, Queue, Singly Linked List |
| **Hardened Java Execution Sandbox** | Asynchronous Redis-queued execution worker compiling & running Java 21 programs in disposable Docker containers enforcing non-root UID, `--network=none`, `--cap-drop=ALL`, `--security-opt=no-new-privileges`, seccomp, `--read-only` rootfs + bounded tmpfs, CPU/memory/PID/wall-clock limits, guaranteed cleanup, and isolated trusted grading harness boundaries. |
| **Practice & Coding Challenges (Core)** | Coding problem catalog, difficulty filter, Monaco Java editor, Run (custom stdin) & Submit (public + hidden test-case grading), submission history & verdicts. |
| **Student Dashboard (Core)** | Enrolled/active topics, lesson completion count, recent coding submissions, quick-resume links. |
| **DevOps, Testing & Docs** | GitHub Actions CI, Flyway schema migrations (starting Step 10), JUnit 5/Mockito/Testcontainers/Vitest/Playwright core tests, Dockerized HTTPS deployment, technical & capstone docs. |

### 2.2 P1 — Important Learning & AI Features (Target Full Capstone)

| Domain | P1 Capabilities |
| :--- | :--- |
| **Visualization Expansion** | Reuse existing `TraceEvent` engine to add **Trees** (Binary Search Tree insert/search/traversal, Binary Heap) and **Graphs** (BFS, DFS). |
| **Context-Aware AI Tutor** | Backend `AiTutorProvider` abstraction + Gemini API integration + RAG retrieval over verified curriculum markdown, supporting `EXPLAIN_CODE`, `EXPLAIN_ALGORITHM`, non-spoiler `HINT`, and `DEBUG_ERROR`. Includes **configurable per-user/global quotas**, **Redis response caching**, **usage tracking**, and **graceful deterministic fallback**. |
| **Assessments (MCQs)** | Topic-level multiple-choice quizzes, automatic grading, immediate review explanations, score persistence. |
| **Learning Analytics** | Topic-wise mastery percentages, coding vs. quiz performance breakdown, study activity summary. |
| **Instructor Dashboard** | Create/edit/publish courses, topics, lessons, coding challenges (with public/hidden test cases), and MCQ quizzes; view aggregate learner progress. |
| **Admin Dashboard** | Provision/promote `INSTRUCTOR` accounts, enable/disable users, monitor sandbox job health & AI quota/usage metrics, inspect audit logs. |

### 2.3 P2 — Advanced Enhancements (Week-14 Buffer / Optional)

| Domain | P2 Capabilities |
| :--- | :--- |
| **Advanced Visualizations** | **AVL Tree** rotations and **Dijkstra** weighted shortest-path visualization. |
| **AI Practice Generator** | `GENERATE_PRACTICE_QUESTION` mode creating supplemental practice MCQs/prompts from lesson context. |
| **Full Gamification** | XP points, achievement badges, daily study streaks, and opt-in cohort leaderboards. |
| **Recommendations & Exports** | Personalized next-topic recommendations based on weak mastery signals and downloadable progress/analytics summaries. |

---

## 3. Non-Functional Scope & Planning Targets

### 3.1 Verified Design Mandates (Non-Negotiable)
- **Execution Isolation:** 0 untrusted Java executions inside the Spring Boot JVM; full Docker containment verified by adversarial tests in Steps 14 & 17.
- **UI Responsiveness & Accessibility:** Responsive desktop/tablet/mobile layouts, dark/light themes, WCAG AA contrast, and keyboard-accessible playback/navigation controls.
- **API & Secret Hygiene:** Server-side-only Gemini/JWT/DB secrets; uniform validation and standardized error envelopes.
- **Process Gate Compliance:** Zero application code, project scaffolding, package installs, or `.sql` Flyway migrations in Steps 1–9; actual Flyway migrations start in Step 10.

### 3.2 Performance & Concurrency Targets *(Require Step 17 Measurement)*
> [!NOTE]
> The metrics below are **proposed planning targets requiring empirical measurement during Step 17**, not guaranteed production results.

| Metric | Proposed Planning Target | Measurement Method (Step 17) |
| :--- | :--- | :--- |
| **Demo Concurrency** | 10–25 concurrent active users | Load benchmark script against deployed stack |
| **Standard API Latency (REST/Trace Read)** | p95 < 300 ms | Automated HTTP load test (warm Redis/DB) |
| **Java Sandbox Turnaround (Compile + Test)** | p95 < 8 s under normal queue load | End-to-end timed submission benchmark |
| **AI Tutor Response (Uncached / Cached)** | p95 < 4 s uncached / < 200 ms Redis hit | Instrumented integration & load tests |

---

## 4. Explicit Out-of-Scope Features (Non-Goals & Anti-Goals)

To protect quality and solo 16-week feasibility, the following are **explicitly excluded**:
1. **Multi-Language Code Execution:** No Python, C++, JavaScript, or Go sandbox execution (Java 21 only).
2. **Arbitrary Student Code Visualization:** The visualizer animates curated reference Java implementations with custom user inputs; it does **not** attach a live JVM JDI debugger or bytecode instrumenter to trace arbitrary user-edited Java code.
3. **Full Build-Tool Projects in Sandbox:** No arbitrary Maven/Gradle builds, multi-library dependency downloads, or external network access inside student submissions.
4. **Live Collaborative Editing / Video:** No real-time multiplayer CRDT editors, WebRTC calls, or live chat rooms.
5. **Native Mobile Applications:** No iOS/Android native binaries (responsive web only).
6. **Institutional LMS & Billing:** No LTI/SCORM integration, university SSO/SAML (unless added post-capstone), or payment/subscription billing.
7. **In-JVM Execution Anti-Goal:** Never execute untrusted Java via `ProcessBuilder` inside the Spring Boot API container.

---

## 5. Unresolved Technical Decisions Carried Forward

The following technical choices are intentionally left open to be finalized at their designated architecture/implementation steps:
1. **Production Hosting Topology** *(Step 5 / Step 18)* — Single Docker-capable Linux VPS vs. split PaaS + dedicated Docker sandbox VM.
2. **Seccomp Profile Baseline** *(Step 5 / Step 14)* — Custom restrictive JVM 21 seccomp allowlist vs. Docker default seccomp + capability/privilege restrictions.
3. **Trusted Challenge Harness Boundary** *(Step 6 / Step 14)* — Per-test container execution vs. isolated untrusted child process feeding an external trusted grader.
4. **RAG Indexing & Retrieval Store** *(Step 5 / Step 15)* — PostgreSQL full-text search vs. `pgvector` vs. in-memory BM25 over Git-seeded curriculum notes.
5. **Gemini Model ID & Exact Quota Defaults** *(Step 15)* — Specific Gemini model endpoint, daily per-user token/call thresholds, and cache TTL values.
6. **Tree & Graph `TraceEvent` Layout Contract** *(Step 13)* — Backend-emitted topology vs. frontend layout coordinates (`dagre`/level-order) after Bubble Sort validation.

---

## 6. Scope & Phase Gate Control

- **Steps 1–9:** Documentation, architecture, ER/DB design (`DATABASE_DESIGN.md`, `ER_DIAGRAM.md`), OpenAPI (`API_SPECIFICATION.yaml`), and UI design (`DESIGN_SYSTEM.md`) only—**no code, no package installs, no `.sql` migrations**.
- **Step 10:** Project initialization, Docker Compose, CI, and initial Flyway `.sql` migrations.
- **Sequential Approval:** Every step requires a formal completion report and explicit user approval before advancing.
