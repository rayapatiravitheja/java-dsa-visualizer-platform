# AlgoViz Java — Capstone Defense Presentation Outline & Live Demo Script

**Document ID:** AVJ-DOC-23  
**Version:** 1.0  
**Date:** 2026-12-10  
**Estimated Duration:** 12 Minutes (7 min Presentation + 5 min Live Demo)

---

## 1. Slide Deck Outline (12 Slides)

1. **Title Slide:** *AlgoViz Java — AI-Powered Interactive Java DSA Learning Platform* (Individual Capstone Project, Java 21 + Spring Boot 3 + React 19 + Docker Sandbox).
2. **Problem Statement & Pedagogical Gap:** Disconnected DSA theory, un-synchronized animations, insecure/missing Java execution in web LMS tools, and spoiler-prone AI chatbots.
3. **Requirements & Scope Summary:** `27` Functional Requirements (`FR-001..FR-027`), `8` Non-Functional Requirements (`NFR-001..NFR-008`), P0/P1/P2 phased delivery across an 18-step SDLC plan.
4. **System Architecture (`ADR-001..009`):** Modular Monolith (`12` backend packages) + Redis async queue + external `sandbox-worker` + PostgreSQL 16 (`21` Flyway tables) + Caddy 2 auto-HTTPS edge proxy.
5. **Deterministic Visualization & Code-Sync Engine:** Unified `TraceEvent` JSON model (`activeLine`, `stateSnapshot`, `variables`, `metrics`) driving 16 algorithms & DS Lab renderers (Sorting, Searching, Linear, BST/Heap/AVL, BFS/DFS/Dijkstra).
6. **Hardened Java 21 Sandbox Defense-in-Depth:** `--user 10001:10001`, `--network=none`, `--cap-drop=ALL`, `--read-only`, custom `seccomp-jvm21.json` (`SCMP_ACT_ERRNO`), and `_AlgoVizRunner` local-frame CSPRNG nonce evaluator.
7. **Resilient RAG-Grounded AI Tutor:** Server-side Gemini client (`AiHttpConfig` timeouts + `429` cooldown circuit breaker), PostgreSQL GIN FTS over 17 RAG docs, `HINT` non-spoiler code filter, Redis caching, daily quotas, and `FallbackAiTutorProvider`.
8. **Practice, Mastery Analytics & Gamification:** Hidden-test challenge confidentiality (`BR-003`), MCQ assessments, weighted topic mastery, weakest-topic study links, 8 idempotent badges, and UTC streak tracking.
9. **Verification & Security Validation Results:** `92/92` backend tests (OpenAPI 3.0.3 contract parity across all endpoints + RBAC/IDOR + benchmark), `15/15` sandbox pen-tests, `32/32` Vitest + `2/2` Chromium E2E tests (`0` Checkstyle/ESLint/TS errors).
10. **Empirical 25-User Performance Benchmark:** `94.60 ms` p95 catalog read (`794.2 req/s`), `523.81 ms` p95 uncached worst-case `n=30` (901-step) Bubble Sort trace (`79.4 req/s`), `111.32 ms` p95 AI cache hit path (`549.5 req/s`).
11. **Production DevOps, Backups & Verification Honesty:** `docker-compose.prod.yml`, Caddy auto-TLS, automated `pg_dump` + SHA-256 + `BGSAVE` backups, smoke suite, and honest boundary between local Windows build verification vs. live Linux Docker host validation.
12. **Future Work & Q&A:** Rootless Podman/Firecracker horizontal workers, multi-language visualizers, and live cohort gradebook analytics.

---

## 2. Live Capstone Demo Walkthrough (5 Minutes)

1. **[0:00–0:45] Public Entry, Auth & LMS:** Open `/`, toggle Dark Theme, verify live `/api/v1/health` indicator, sign in as Student (`/login`), inspect `/dashboard` XP/streak telemetry, and mark *Bubble Sort Essentials* completed under `/courses`.
2. **[0:45–1:45] Synchronized Visualizer & DS Lab:** Open `/visualizer/bubble-sort`, run custom array `[5, 1, 4, 2]`, step through `COMPARE`/`SWAP`/`DONE` highlighting synced Java lines + metrics, trigger `BR-002` `> 30` bound guard, then jump to `/visualizer/dijkstra` graph view and `/ds-lab` AVL rotations.
3. **[1:45–3:00] Isolated Sandbox & Challenge Grading:** Execute a Java snippet in `/sandbox` showing SSE terminal status updates, then open **Two Sum** (`/challenges/two-sum-java`), point out public sample visibility vs. hidden test confidentiality, and submit a passing `Solution` returning `ACCEPTED (3/3)`.
4. **[3:00–3:50] AI Tutor Modes & Fallback Resilience:** Open the **Ask AI Tutor** drawer in `Get Hint` mode (showing non-spoiler guidance) and `Practice Q (P2)` mode (demonstrating cached / `Fallback Mode` continuity when rate-limited).
5. **[3:50–4:30] MCQ Assessment & Mastery Analytics:** Complete a quick topic MCQ (`/assessments/sorting-and-searching-quiz`), view `/analytics` showing updated topic mastery %, **First Byte Mastered** / **Sandbox Solver** / **Quiz Achiever** badges, and follow a recommended next step.
6. **[4:30–5:00] RBAC Security, Instructor Studio & Admin Governance:** Confirm Student navigation to `/admin` displays **Insufficient Permissions** (`403` backend block), then sign in as Admin/Instructor to inspect `/instructor` publish drafts and `/admin` quota/audit logs.
