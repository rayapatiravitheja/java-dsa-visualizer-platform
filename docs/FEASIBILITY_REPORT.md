# AlgoViz Java — Feasibility Report

**Document ID:** AVJ-DOC-03  
**Version:** 1.0  
**Date:** 2026-12-05  
**Project:** AlgoViz Java – AI-Powered Interactive Java Data Structures and Algorithms Learning Platform  
**Author:** Individual Capstone Developer  

---

## 1. Purpose and Methodology

This report evaluates whether **AlgoViz Java** can be realistically designed, engineered, verified, and deployed by **one individual developer** within a **16-week academic capstone planning objective** using the fixed technology stack. Feasibility is assessed across five dimensions—Technical, Schedule/Resource, Operational/Infrastructure, Economic, and Legal/Ethical—paired with an explicit risk register and Go/No-Go conditions.

---

## 2. Technical Feasibility

### 2.1 Core Application Stack
- **Frontend (`React 19 + TypeScript + Vite + Tailwind + shadcn/ui + D3.js/SVG + Framer Motion + Monaco`):** Mature, well-documented ecosystem. Splitting visualization logic into a pure state-machine player (`TraceEvent` consumer) plus pluggable SVG/D3 renderers prevents per-algorithm UI duplication.
- **Backend (`Java 21 + Spring Boot 3 Modular Monolith + PostgreSQL + Flyway + Redis`):** High developer productivity for a solo engineer. A modular monolith eliminates distributed-service RPC, distributed transaction, and multi-pipeline CI overhead while preserving strict internal package boundaries.

### 2.2 Algorithm Visualization Trace Strategy
- **Feasible Design:** Generating deterministic `TraceEvent` sequences on the backend over **curated reference Java implementations** with **user-supplied custom inputs** avoids the high complexity and instability of attaching a live JVM Debug Interface (JDI) or bytecode instrumenter to arbitrary student-edited code.
- **Constraint Check:** Keeping reference Java snippet line numbers aligned with emitted `activeLine` values requires automated unit validation (Step 13 & Step 17), which is straightforward to automate with JUnit 5.

### 2.3 Hardened Docker Java Execution Sandbox
- **Feasible With Strict Host Prerequisites:** Running untrusted Java inside disposable Docker containers managed by a separate worker process (`sandbox-worker`) via Redis is technically proven and cleanly isolates the Spring Boot JVM.
- **Hardening Requirements:** To resist fork bombs, infinite loops, memory exhaustion, privilege escalation, container breakouts, and challenge verdict spoofing, the sandbox must implement:
  - Unprivileged non-root UID/GID execution.
  - Complete network disablement (`--network=none`).
  - Strict CPU (`--cpus`), memory (`--memory` / `--memory-swap`), PID (`--pids-limit`), and wall-clock timeouts with forced kill and deterministic cleanup.
  - Restricted filesystem (`--read-only` rootfs + bounded `nosuid`/`nodev` ephemeral workspace).
  - Dropped kernel capabilities (`--cap-drop=ALL`), `--security-opt=no-new-privileges`, and explicit **seccomp** syscall filtering.
  - **Trusted Harness Boundary:** Separating the untrusted student execution boundary from the trusted test evaluator so `System.exit()`, reflection, or `stdout` forging cannot terminate or spoof grading results.
- **Risk Note:** Standard container PaaS hosts (e.g., Railway, Render, Cloud Run) typically block nested container spawning via `/var/run/docker.sock`; deployment requires a **Docker-capable Linux VM/VPS** (or split PaaS + Docker VM).

### 2.4 Gemini API Integration & Uncertain Free-Tier Assumptions
- **Uncertain External Dependency:** Gemini API **free-tier availability, RPM/RPD rate caps, model lifecycle changes, and billing policies are treated as uncertain external assumptions**, not guaranteed production capacity.
- **Technical Mitigation:**
  1. **Provider Abstraction (`AiTutorProvider`):** Decouples application logic from Gemini HTTP/SDK calls and enables deterministic mock responses in tests and offline dev.
  2. **Configurable Quotas & Usage Tracking:** Per-user and global daily request/token caps stored in Redis/PostgreSQL and tunable via configuration without redeployment.
  3. **Redis Response Caching:** Caches recurring algorithm/lesson explanations to cut redundant API calls dramatically.
  4. **Graceful Fallback:** When Gemini is unreachable, throttled (`429`), or over quota, the backend returns cached explanations or curated deterministic study/debugging hints with zero `500` crashes.

---

## 3. Schedule and Resource Feasibility (Solo Developer, 16-Week Target)

### 3.1 Capacity Model
- **Developer Headcount:** **1 individual developer** owning all four work categories sequentially:
  - *Category A:* Backend Core, Auth & Practice
  - *Category B:* Visualization Engine & Frontend
  - *Category C:* Hardened Java Sandbox & DevOps
  - *Category D:* AI Tutor, Content, QA & Docs
- **Estimated Effort Budget:** ~20–30 focused hours/week × 16 weeks = **320–480 total engineering hours**.

### 3.2 Workload & Pacing Assessment
Attempting every nice-to-have feature (14+ algorithms, full gamification, AI question generation, multi-role dashboards, and full QA) at equal priority as a solo developer carries a **High** risk of incomplete integration by Week 16.

To make the 16-week target realistic and defensible, execution uses **strict P0 -> P1 -> P2 priority gating**:
- **Weeks 1–5 (Phases 1–5):** Planning, SRS, Architecture, DB/API/UI Specs, and Repo/CI/Flyway Skeleton (~90–110 hrs).
- **Weeks 6–10 (P0 Core Platform):** Core Backend (01–06), Core Frontend, Viz Engine (Bubble Sort -> P0 Sort/Search/Linear DS), and Hardened Docker Sandbox (**Week-10 P0 Checkpoint**, ~110–140 hrs).
- **Weeks 11–13 (P1 Learning & AI):** Trees/Graphs (BST, Heap, BFS, DFS), Gemini AI Tutor + Fallback, MCQs, Analytics, Instructor & Admin Dashboards (~70–95 hrs).
- **Week 14 (P2 Buffer Gate):** Advanced enhancements (AVL, Dijkstra, AI question gen, full gamification) executed **only** if P0 + P1 are verified green (~20–30 hrs).
- **Weeks 15–16 (QA, Measurement & Deployment):** Integration, Playwright E2E, adversarial sandbox tests, empirical Step 17 load/latency measurement, HTTPS deployment & defense prep (~40–65 hrs).

**Schedule Verdict:** **Feasible** *only* if P0->P1->P2 gating and contract-first sequencing (Steps 7–9) are strictly respected.

---

## 4. Operational and Infrastructure Feasibility

- **Local Development Parity:** Docker Compose can run PostgreSQL, Redis, Spring Boot, Vite/Nginx, and the Sandbox Worker identically on a standard developer workstation with Docker Engine/Desktop.
- **Deployment Operations:** Deploying a modular monolith + Redis + PostgreSQL + Sandbox Worker on one Docker-capable Linux VPS behind Caddy/Nginx (auto-HTTPS) keeps solo operational overhead minimal, with scheduled `pg_dump` backups and container health checks.
- **Content Operations:** Maintaining initial DSA lessons, reference Java snippets, coding test cases, MCQs, and RAG notes as Git-tracked seed files eliminates manual UI bootstrapping bottlenecks during development and testing.

---

## 5. Economic Feasibility

| Resource | Estimated Cost | Notes |
| :--- | :--- | :--- |
| **Core Frameworks & Tools** | \$0 | Java 21, Spring Boot, React, Vite, PostgreSQL, Redis, Docker Engine, JUnit, Vitest, Playwright, GitHub Actions (free tier for public/student repos). |
| **Gemini API** | \$0 – Low (Uncertain) | Free tier may have strict or changing RPM/RPD caps; configurable quotas, caching, and fallback ensure the platform remains usable even at \$0 API spend. |
| **Cloud Hosting (Step 18)** | \$0 – \$20/month | Local Docker Compose defense costs \$0; single student-credit/low-cost Linux VPS (2–4 vCPU, 4–8 GB RAM) supports Docker sandbox execution cleanly. |

---

## 6. Legal, Ethical, and Academic Integrity Feasibility

- **Open-Source Licensing:** All selected frameworks and libraries use permissive/standard OSS licenses (Apache 2.0, MIT, PostgreSQL, BSD).
- **Academic Integrity in AI:** `HINT` mode is explicitly prompt-engineered and grounded to guide learners rather than dump complete challenge solutions; instructors retain curated problem/test authoring control.
- **Privacy & Data Minimization:** Collects only essential learner account fields (name/username, email, hashed password, learning telemetry); no payment or sensitive PII stored.

---

## 7. Risk Register and Mitigation Matrix

| ID | Risk | Category | Likelihood | Impact | Mitigation & Contingency |
| :--- | :--- | :--- | :---: | :---: | :--- |
| **R-01** | Solo developer schedule slippage across 18 steps | Schedule | High | High | Enforce strict P0 -> P1 -> P2 gating; Week-10 P0 checkpoint; Week-14 P2 cutline buffer. |
| **R-02** | Sandbox container breakout, DoS, or challenge verdict spoofing | Security | Medium | Critical | Defense-in-depth Docker flags (non-root, `--network=none`, `--cap-drop=ALL`, seccomp, `no-new-privileges`, `--read-only`, CPU/mem/PID/timeouts) + external trusted harness boundary + adversarial test suite in Step 14/17. |
| **R-03** | Gemini free-tier quota depletion, `429` throttling, or API changes | External API | High | Medium | Treat free tier as uncertain; use `AiTutorProvider` abstraction, Redis response caching, configurable quotas, usage tracking, and deterministic graceful fallback. |
| **R-04** | PaaS host blocks `/var/run/docker.sock` for sandbox worker | Infrastructure | Medium | High | Target Docker-capable Linux VPS (or split PaaS + Docker VM) decided in Step 5; verify local Docker parity from Step 10. |
| **R-05** | Visualization `activeLine` desync from Java reference snippets | Correctness | Medium | Medium | Single source of truth for snippets + automated JUnit bounds/mapping validation in Step 13. |
| **R-06** | Unverified performance assumptions fail under demo concurrency | Performance | Medium | Medium | Explicitly mark targets as planning estimates; benchmark early in Step 17 and tune Redis caching / worker queue concurrency. |
| **R-07** | Scope creep before Phase 5 implementation | Process | Medium | High | Enforce zero code/migrations in Steps 1–9 and mandatory user approval gate at every roadmap step. |

---

## 8. Feasibility Conclusion & Recommendation

**Verdict: FEASIBLE WITH CONDITIONS.**  
AlgoViz Java is technically, operationally, and economically feasible for **one individual developer** targeting a **16-week planning objective**, provided three conditions are maintained throughout execution:
1. Strict adherence to **P0 -> P1 -> P2** scope prioritization (protecting Week-10 P0 completion).
2. Treating **Gemini free-tier quotas as uncertain** via caching, configurable limits, and graceful fallback.
3. Deploying the **Sandbox Worker on a Docker-capable host** with all defense-in-depth containment controls verified before release.
