# AlgoViz Java — Project Plan and Risk Management

**Document ID:** AVJ-DOC-08  
**Version:** 1.0  
**Date:** 2026-12-05  
**Project:** AlgoViz Java – AI-Powered Interactive Java Data Structures and Algorithms Learning Platform  
**Author / Owner:** Individual Capstone Developer *(Single Developer)*  
**Status:** Approved & Implemented (Steps 1–18 Complete)  

---

## 1. Planning Governance & Resource Assumptions

### 1.1 Single-Developer Ownership Model
All 18 roadmap steps are planned and executed sequentially by **one individual developer**. The four development tracks from the project baseline are retained strictly as **logical work categories** rather than parallel teams:
- **Cat-A — Backend Core, Auth & Practice:** Java 21 / Spring Boot 3 modular monolith, security/RBAC, LMS, algorithm trace API, practice/assessments, analytics & admin APIs.
- **Cat-B — Visualization Engine & Frontend:** React 19 + TypeScript + Vite UI, Tailwind/shadcn design system, `TraceEvent` playback state machine, D3/SVG + Framer Motion renderers, Monaco IDE integration.
- **Cat-C — Hardened Java Sandbox & DevOps:** Isolated `sandbox-worker`, Docker/seccomp/non-root hardening, externalized trusted challenge harness, CI/CD, and HTTPS VPS deployment.
- **Cat-D — AI Tutor, Content, QA & Docs:** `AiTutorProvider` + Gemini + RAG + caching/quotas/fallback, Git-seeded curriculum pack, E2E/security/benchmark verification, and capstone documentation.

### 1.2 Capacity & Priority Rules
- **Planning Objective:** 16 weeks at **~20–30 focused hours/week** (**320–480 total hours**).
- **Priority Tiers (per [PROJECT_SCOPE.md](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/docs/PROJECT_SCOPE.md)):**
  - **P0 (Essential Working Platform):** Non-negotiable core required for capstone defense.
  - **P1 (Important Learning & AI Features):** Target full-featured academic platform built after P0 stability.
  - **P2 (Advanced Enhancements):** Executed only inside Week 14 buffer margin if P0 and P1 pass verification.
- **Sequential Gate Rule:** Never execute multiple roadmap steps in one operation; report completion and obtain user approval before advancing. Zero application code, package installations, or Flyway `.sql` files before Step 10.

---

## 2. Work Breakdown Structure (WBS)

### 2.1 Phase 1 — Project Planning & Requirement Engineering (Weeks 1–2)

| WBS ID | Roadmap Step / Task | Category | Priority | Dependencies | Est. Hours | Deliverable / Exit Gate |
| :--- | :--- | :---: | :---: | :--- | :---: | :--- |
| **WBS-1.1** | Step 1: Project definition, abstract, feasibility & scope | Cat-D | P0 | None | 8–10 h | `PROJECT_DEFINITION.md`, `PROJECT_ABSTRACT.md`, `FEASIBILITY_REPORT.md`, `PROJECT_SCOPE.md` *(Approved)* |
| **WBS-1.2** | Step 2: IEEE-style SRS, workflows, stories & RTM | Cat-D | P0 | WBS-1.1 | 10–12 h | `docs/SRS.md` *(Approved)* |
| **WBS-1.3** | Step 3: Use cases & 8 Mermaid workflow diagrams | Cat-D | P0 | WBS-1.2 | 8–10 h | `docs/USE_CASES.md`, `docs/WORKFLOWS.md` *(Approved)* |
| **WBS-1.4** | Step 4: WBS, solo 16-week schedule & risk register | Cat-D | P0 | WBS-1.1..1.3 | 6–8 h | `docs/PROJECT_PLAN.md` *(Current Step)* |

### 2.2 Phase 2, 3 & 4 — Architecture, DB Design, API & UI/UX Specs (Weeks 3–4)

| WBS ID | Roadmap Step / Task | Category | Priority | Dependencies | Est. Hours | Deliverable / Exit Gate |
| :--- | :--- | :---: | :---: | :--- | :---: | :--- |
| **WBS-2.1** | Step 5: System architecture, diagrams & ADRs (hosting, seccomp, RAG) | Cat-A/C/D | P0 | WBS-1.4 | 12–16 h | `docs/ARCHITECTURE.md`, `ARCHITECTURE_DIAGRAMS.md`, `TECHNICAL_DECISIONS.md` |
| **WBS-2.2** | Step 6: Detailed module specs (15 modules + harness boundary) | Cat-A | P0 | WBS-2.1 | 12–16 h | `docs/MODULE_SPECIFICATIONS.md` |
| **WBS-3.1** | Step 7: Database design & ER diagram *(docs only — no `.sql`)* | Cat-A | P0 | WBS-2.2 | 10–14 h | `docs/DATABASE_DESIGN.md`, `docs/ER_DIAGRAM.md` |
| **WBS-3.2** | Step 8: OpenAPI 3.1 REST & SSE contract specification | Cat-A | P0 | WBS-2.2, WBS-3.1 | 12–16 h | `docs/API_SPECIFICATION.yaml` (lint-clean) |
| **WBS-4.1** | Step 9: Design system, screen layouts & accessibility spec | Cat-B | P0 | WBS-1.3, WBS-3.2 | 14–18 h | `docs/DESIGN_SYSTEM.md`, `docs/SCREEN_SPECIFICATIONS.md` |

### 2.3 Phase 5 — Development Environment & Infrastructure (Week 5)

| WBS ID | Roadmap Step / Task | Category | Priority | Dependencies | Est. Hours | Deliverable / Exit Gate |
| :--- | :--- | :---: | :---: | :--- | :---: | :--- |
| **WBS-5.1** | Step 10: Git repo, React/Spring Boot/Sandbox skeletons, Docker Compose, Flyway `V1__init_schema.sql`, CI | Cat-C/A/B | P0 | WBS-3.1..4.1 | 16–22 h | Running local skeleton, green Flyway migration & CI checks |

### 2.4 Phase 6 & 7 — Core P0 Implementation (Weeks 6–10)

| WBS ID | Roadmap Step / Task | Category | Priority | Dependencies | Est. Hours | Deliverable / Exit Gate |
| :--- | :--- | :---: | :---: | :--- | :---: | :--- |
| **WBS-6.1** | Step 11 (01–06): Core, Auth/RBAC, Learning (+ Git seed pack), Algorithm trace API, Execution gateway, Practice backend | Cat-A | P0 | WBS-5.1 | 38–52 h | Tested P0 REST/SSE APIs (`mvn verify` green) |
| **WBS-6.2** | Step 12 (P0): Design system components, routing/RBAC, Auth, Student Dashboard, Course/Lesson, Viz shell, Monaco Challenge UI | Cat-B | P0 | WBS-4.1, WBS-6.1 | 30–42 h | P0 React screens connected to live APIs (`vitest` + build green) |
| **WBS-7.1** | Step 13 (P0): `TraceEvent` engine validated on **Bubble Sort**, plus Selection/Insertion/Merge/Quick Sort, Linear/Binary Search, Stack/Queue/LinkedList + Java line sync | Cat-B | P0 | WBS-6.1, WBS-6.2 | 26–36 h | Reusable viz engine + trace bounds/invariant tests |
| **WBS-7.2** | Step 14: Hardened Docker Java 21 sandbox worker (non-root, `--network=none`, cgroups, `--read-only`, `--cap-drop=ALL`, seccomp, `no-new-privileges`, cleanup, isolated trusted harness) | Cat-C | P0 | WBS-6.1 | 24–34 h | Adversarial sandbox security suite 100% pass (**Week-10 P0 MVP Gate**) |

### 2.5 Phase 6, 7 & 8 — P1 Features & P2 Buffer (Weeks 11–14)

| WBS ID | Roadmap Step / Task | Category | Priority | Dependencies | Est. Hours | Deliverable / Exit Gate |
| :--- | :--- | :---: | :---: | :--- | :---: | :--- |
| **WBS-7.3** | Step 13 (P1): Tree & Graph visualizers (BST, Binary Heap, BFS, DFS) on shared engine | Cat-B | P1 | WBS-7.1 | 16–22 h | P1 visualizers + trace/UI tests |
| **WBS-7.4** | Step 15 (P1): `AiTutorProvider`, Gemini client, RAG retriever over curriculum notes, configurable quotas, Redis caching, usage tracking, deterministic fallback (`EXPLAIN_*`, `HINT`, `DEBUG`) | Cat-D/A | P1 | WBS-6.1 | 22–30 h | Quota, cache, RAG, prompt-guard & fallback tests green |
| **WBS-8.1** | Step 11 (07–08) & Step 12 (P1) & Step 16 (P1): MCQ assessments, topic mastery analytics, Instructor & Admin dashboards | Cat-A/B | P1 | WBS-6.1, WBS-6.2 | 26–36 h | P1 full-stack feature tests green |
| **WBS-8.2** | Step 13/15/16 (P2 Buffer): AVL rotations, Dijkstra, AI question generator, XP/badges/streaks/leaderboards, recommendations *(Only if P0+P1 green)* | Cat-A/B/D | P2 | WBS-7.3, WBS-7.4, WBS-8.1 | 0–30 h | Optional enhancements or stabilization buffer |

### 2.6 Phase 8 — QA, Measurement, Deployment & Defense (Weeks 15–16)

| WBS ID | Roadmap Step / Task | Category | Priority | Dependencies | Est. Hours | Deliverable / Exit Gate |
| :--- | :--- | :---: | :---: | :--- | :---: | :--- |
| **WBS-8.3** | Step 17: E2E Playwright suite, RBAC/IDOR checks, sandbox pen-tests, API contract checks, **empirical performance/concurrency target measurement** | Cat-D/C | P0 | WBS-7.2, WBS-8.1 | 24–32 h | `TEST_REPORT.md`, `SECURITY_VALIDATION_REPORT.md`, `PERFORMANCE_BENCHMARK_REPORT.md` |
| **WBS-8.4** | Step 18: Dockerized HTTPS VPS deploy, DB backups, monitoring, smoke tests, User Manual, Technical Docs, Capstone Report & Presentation | Cat-C/D | P0 | WBS-8.3 | 20–28 h | Live HTTPS deployment + final capstone deliverables |

**Total Estimated Effort:** **334 – 486 hours** *(P0+P1 core = ~334–456 h; P2 = up to 30 h optional within Week 14 buffer)*.

---

## 3. 16-Week Individual-Developer Schedule

```mermaid
flowchart LR
    W1_2["Weeks 1-2: Phase 1 Steps 1-4 (Docs)"] --> W3["Week 3: Phase 2 Steps 5-6 (Architecture)"]
    W3 --> W4["Week 4: Phases 3-4 Steps 7-9 (DB/API/UI Specs)"]
    W4 --> W5["Week 5: Phase 5 Step 10 (Skeleton and Flyway SQL)"]
    W5 --> W6_7["Weeks 6-7: Step 11 P0 Backend (01-06)"]
    W6_7 --> W8_9["Weeks 8-9: Step 12 P0 UI + Step 13 Viz Engine (Bubble Sort -> P0)"]
    W8_9 --> W10["Week 10: Step 14 Hardened Java Sandbox [P0 MVP GATE]"]
    W10 --> W11_12["Weeks 11-12: Step 13 P1 (Trees/Graphs) + Step 15 AI Tutor"]
    W11_12 --> W13["Week 13: Step 11/12/16 P1 (MCQ, Analytics, Instr/Admin)"]
    W13 --> W14["Week 14: P2 Buffer Gate (Gamification/AVL/Dijkstra OR Stabilize)"]
    W14 --> W15["Week 15: Step 17 QA, Security Audit and Benchmark Measurement"]
    W15 --> W16["Week 16: Step 18 HTTPS Deploy, Docs and Defense Prep"]
```

### Weekly Focus & Work Category Allocation

| Week | Target Milestone / Steps | Work Category | Priority | Key Output |
| :---: | :--- | :---: | :---: | :--- |
| **W1** | Steps 1–2 (`PROJECT_*` 4 files, `SRS.md`) | Cat-D | P0 | Approved project identity, feasibility, P0/P1/P2 scope & SRS |
| **W2** | Steps 3–4 (`USE_CASES.md`, `WORKFLOWS.md`, `PROJECT_PLAN.md`) | Cat-D | P0 | Phase 1 Planning Baseline complete (`M1`) |
| **W3** | Steps 5–6 (`ARCHITECTURE*.md`, `TECHNICAL_DECISIONS.md`, `MODULE_SPECIFICATIONS.md`) | Cat-A/C/D | P0 | System architecture, ADRs, 15 module contracts |
| **W4** | Steps 7–9 (`DATABASE_DESIGN.md`, `ER_DIAGRAM.md`, `API_SPECIFICATION.yaml`, `DESIGN_SYSTEM.md`) | Cat-A/B | P0 | Locked DB/API/UI specs (`M2`, zero SQL/code yet) |
| **W5** | Step 10 (Init React/Spring/Sandbox, Docker Compose, Flyway `V1`, CI) | Cat-C/A/B | P0 | Running skeleton + verified Flyway migration (`M3`) |
| **W6** | Step 11 Part 1 (Modules 01–04: Core, Auth/RBAC, Learning + seeds, Algorithm) | Cat-A | P0 | Auth, LMS & trace APIs tested |
| **W7** | Step 11 Part 2 (Modules 05–06: Execution gateway & Practice coding challenges) | Cat-A | P0 | P0 Backend API complete (`mvn verify` green) |
| **W8** | Step 12 Part 1 (Design system UI, Auth, Dashboard, Lessons, Monaco IDE) | Cat-B | P0 | Core Student UI wired to backend |
| **W9** | Step 13 Part 1 (Bubble Sort first -> P0 Sort/Search/Linear DS + code sync) | Cat-B | P0 | Reusable Visualization Engine verified on P0 DS/Algos |
| **W10** | Step 14 (Hardened Docker worker + trusted challenge harness + security tests) | Cat-C | P0 | **P0 Essential Platform Complete (`M4` Defense Floor)** |
| **W11** | Step 13 Part 2 (BST, Heap, BFS, DFS) + Step 15 Part 1 (`AiTutorProvider`, RAG, cache) | Cat-B/D | P1 | Tree/Graph visualizers + RAG/cache core |
| **W12** | Step 15 Part 2 (Gemini + configurable quotas + usage tracking + fallback + AI UI) | Cat-D/B | P1 | Quota-resilient AI Tutor verified |
| **W13** | Step 11 (07–08) + Step 12 (P1) + Step 16 (P1): MCQs, Analytics, Instructor & Admin UIs | Cat-A/B | P1 | **P1 Full Capstone Feature Complete (`M5`)** |
| **W14** | Buffer Gate (`M6`): P2 (AVL, Dijkstra, AI Quiz Gen, Gamification) *or* bug-burn | Cat-A/B/D | P2 | Feature freeze at end of Week 14 |
| **W15** | Step 17 (Playwright E2E, RBAC/sandbox pen-test, empirical Step 17 load benchmark) | Cat-D/C | P0 | `TEST_REPORT.md`, `SECURITY_VALIDATION_REPORT.md`, `PERFORMANCE_BENCHMARK_REPORT.md` (`M7`) |
| **W16** | Step 18 (HTTPS VPS deploy, backups, monitoring, smoke tests, capstone report & deck) | Cat-C/D | P0 | **Live Production Demo & Final Capstone Submission (`M8`)** |

---

## 4. Critical Path & Milestones

**Critical Path (Sequential Solo Chain):**  
`Step 1–4 (Phase 1) -> Step 5–6 (Arch) -> Step 7–8 (DB/OpenAPI) -> Step 9 (UI) -> Step 10 (Skeleton + Flyway) -> Step 11 P0 (Backend 01–06) -> Step 12 P0 (Frontend) -> Step 13 P0 (Viz Engine) -> Step 14 (Hardened Sandbox) -> Step 17 (QA/Security/Measurement) -> Step 18 (Deploy/Docs)`.

| Milestone | Target Week | Entry Criteria | Exit / Approval Criteria |
| :--- | :---: | :--- | :--- |
| **M1 — Phase 1 Approved** | Week 2 | Steps 1–4 authored | All Phase 1 docs approved sequentially |
| **M2 — Design Contracts Locked** | Week 4 | Steps 5–9 authored | Architecture, ER, OpenAPI lint, and UI specs approved (no code/SQL yet) |
| **M3 — Dev Environment & Flyway Live** | Week 5 | Step 10 initialized | CI green, Flyway `V1` runs on Postgres, Docker Compose healthy |
| **M4 — P0 Essential Platform Gate** | Week 10 | Steps 11–14 P0 complete | End-to-end Student Auth -> Lesson -> P0 Viz -> Hardened Sandbox -> Challenge grading passes tests |
| **M5 — P1 Feature Freeze** | Week 13 | Steps 13(P1), 15, 16(P1) complete | Trees/Graphs, Gemini Tutor w/ fallback, MCQs, Analytics, Instructor & Admin dashboards pass tests |
| **M6 — P2 Buffer Decision Gate** | Week 14 | `M5` signed off | Either P2 enhancements merged cleanly OR buffer used to harden P0/P1 before QA |
| **M7 — QA, Security & Benchmark Sign-off** | Week 15 | Step 17 complete | E2E, adversarial sandbox tests, and measured performance/concurrency reports approved |
| **M8 — Capstone Delivery** | Week 16 | Step 18 complete | HTTPS deployment verified via smoke tests; final report & presentation ready |

---

## 5. Comprehensive Risk Register

| Risk ID | Risk Description | Likelihood | Impact | Priority Impacted | Preventive Mitigation | Contingency / Fallback Plan |
| :--- | :--- | :---: | :---: | :---: | :--- | :--- |
| **RK-01** | **Solo Developer Bandwidth / Schedule Slip:** Single developer falls behind during Steps 11–14, threatening Week-16 defense. | High | High | P0/P1/P2 | Enforce P0->P1->P2 order, contract-first design (Steps 7–9), and Week-10 P0 checkpoint. | Freeze/drop **P2** at Week-14 gate (`M6`)—and if needed trim P1 Admin extras—to guarantee tested P0 + core AI/analytics ship on time. |
| **RK-02** | **Java Sandbox Escape, DoS, or Harness Verdict Spoofing:** Untrusted student code crashes worker, escapes container, or calls `System.exit(0)` / prints fake `PASS`. | Medium | Critical | P0 | Enforce non-root UID, `--network=none`, `--cap-drop=ALL`, seccomp, `no-new-privileges`, `--read-only` + bounded tmpfs, CPU/mem/PID/time limits, guaranteed cleanup, and externalized trusted grader outside untrusted JVM. | Disable challenge submissions in production until adversarial Step 14/17 suite passes 100%; fall back to `Main` stdin/stdout isolation per test case if custom `Driver` protocol hits edge cases. |
| **RK-03** | **Gemini Free-Tier Quota Exhaustion / Unavailability:** External API rate limits (`429`), quota caps, or policy changes break AI Tutor during development or live demo. | High | Medium | P1/P2 | Treat Gemini free tier as uncertain: abstract behind `AiTutorProvider`, cache common queries in Redis, enforce configurable quotas, log usage, and build deterministic `FallbackAiTutorProvider`. | Seamlessly switch to cached + curated deterministic study/debug hints so 100% of P0 and P1 non-AI flows remain unaffected during live defense. |
| **RK-04** | **Hosting Environment Lacks Docker Socket Access:** PaaS provider forbids spawning sibling/nested containers for `sandbox-worker`. | Medium | High | P0 | Decide hosting topology explicitly in Step 5 (`TECHNICAL_DECISIONS.md`) targeting a Docker-capable Linux VPS (or PaaS + dedicated sandbox VM). | Run full Docker Compose stack on a dedicated Linux VPS or local defense machine as pre-tested fallback. |
| **RK-05** | **Visualization Engine Complexity Explosion:** Tree/Graph layout or custom-input edge cases consume disproportionate frontend time. | Medium | Medium | P0/P1 | Validate `TraceEvent` schema & player on **Bubble Sort** first; enforce strict input bounds (`BR-002`) and automated `activeLine` JUnit validation. | Ship P0 algorithms (`Sort`/`Search`/`Linear DS`) cleanly first; defer P2 `AVL`/`Dijkstra` to Week-14 buffer. |
| **RK-06** | **Unverified Concurrency & Latency Targets Miss Under Load:** Single VPS bottlenecks at 15–25 concurrent users during sandbox compilation bursts. | Medium | Medium | P0 | Label metrics explicitly as planning targets; queue execution jobs in Redis with bounded worker concurrency; cache read-heavy lessons/traces in Redis. | Tune worker concurrency limits, increase Redis cache coverage, and document observed ceiling transparently in Step 17 `PERFORMANCE_BENCHMARK_REPORT.md`. |
| **RK-07** | **Scope Creep / Premature Coding:** Jumping into React/Spring code before contracts are finalized causes rework. | Medium | High | All | Enforce zero code/installs/migrations in Steps 1–9 and user approval gate after every roadmap step. | Reject unapproved feature additions outside `docs/PROJECT_SCOPE.md` until post-capstone. |

---

## 6. Next Step Upon Approval

Upon user approval of Step 4 (`docs/PROJECT_PLAN.md`), Phase 1 is complete (`M1`), and execution advances strictly to **Step 5: System Architecture Design** (`docs/ARCHITECTURE.md`, `docs/ARCHITECTURE_DIAGRAMS.md`, `docs/TECHNICAL_DECISIONS.md`)—still with zero application code, package installations, or Flyway migrations.
