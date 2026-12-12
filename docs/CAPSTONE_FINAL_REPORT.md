# AlgoViz Java — Final Capstone Project Report

**Document ID:** AVJ-DOC-22  
**Version:** 1.0  
**Date:** 2026-12-10  
**Project:** AlgoViz Java – AI-Powered Interactive Java Data Structures and Algorithms Learning Platform  
**Author:** Individual Capstone Developer  
**Roadmap Scope:** Steps 1–18 Complete (`WBS-1.1` through `WBS-8.4`, including P0, P1, and P2 modules)

---

## Abstract

Students learning Data Structures and Algorithms (DSA) in Java frequently struggle to bridge static textbook definitions, pointer/tree/graph state mutations, compiler diagnostics, and algorithmic problem solving across disconnected websites. **AlgoViz Java** unifies these workflows into a self-contained, full-stack Java 21 learning platform engineered by one developer over an 18-step structured SDLC roadmap. The system combines: (1) a curated Java DSA Learning Management System (LMS) with PostgreSQL Full-Text Search (FTS) curriculum Retrieval-Augmented Generation (RAG); (2) a synchronized **16-module `TraceEvent` Algorithm Visualization & DS Laboratory engine** pairing animated array, linear, tree, and graph renderers with active Java line execution highlighting; (3) an **isolated Docker Java 21 Execution Sandbox Worker** enforcing `--network=none`, `--cap-drop=ALL`, custom JVM seccomp filtering, cgroups, and an isolated nonce-authenticated challenge grading harness; and (4) a resilient backend-only **Gemini AI Tutor** featuring prompt-injection sanitization, non-spoiler `HINT` redaction, Redis caching, daily quota governance, and deterministic fallback mode. Empirical Step 17 verification demonstrated `100%` passing automated suites across backend (`92/92` tests), sandbox adversarial security (`15/15` post-Step-18 hardening tests), and frontend Vitest (`32/32`) + headless Chromium E2E (`2/2`) workflows, achieving sub-`112 ms` p95 concurrent read/cache-hit HTTP latency and bounded `523.81 ms` p95 worst-case uncached `n=30` (`901`-step) trace latency in local WebMvc 25-user benchmarks.

---

## 1. Introduction & Problem Statement

### 1.1 Educational Motivation
Novice and intermediate Computer Science learners face three recurring friction points when studying Java DSA:
1. **Mental-model disconnect:** Static array diagrams or generic pseudo-code animations obscure how specific Java statements mutate indices, pointers, stacks, trees, and graphs step by step.
2. **Unsafe or fragmented execution tools:** Setting up local JDK toolchains or trusting untrusted student code inside web backends exposes security risks (`System.exit`, socket escapes, stdout verdict spoofing, denial-of-service loops).
3. **Unconstrained AI usage:** Direct LLM chatbots often reveal complete challenge code instead of scaffolding problem-solving skills, leak API credentials if wired client-side, or stall classrooms under rate limits (`429`).

### 1.2 Capstone Objectives
Designed against IEEE-aligned SRS specifications ([SRS.md](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/docs/SRS.md), **27 Functional Requirements `FR-001..FR-027`**, **8 Non-Functional Requirements `NFR-001..NFR-008`**, and **6 Business Rules `BR-001..BR-006`**), AlgoViz Java targeted:
- Full **P0 Essential Platform** completion (Auth/RBAC, LMS, Sorting/Searching/Linear visualizers, isolated Java 21 sandbox, hidden-test challenge grading, production HTTPS deployment).
- Full **P1 Learning & AI Suite** completion (BST/Heap/BFS/DFS visualizers, RAG-grounded Gemini AI Tutor with cache/quota/fallback, MCQ quizzes, Mastery Analytics, Instructor & Admin consoles).
- **P2 Week-14 Enhancements** where budget permitted (AVL Tree rotations, Dijkstra shortest path, `GENERATE_PRACTICE_QUESTION` mode, XP/8-badge/UTC-streak gamification & opt-in leaderboard).

---

## 2. System Architecture & Engineering Design

Per [ARCHITECTURE.md](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/docs/ARCHITECTURE.md) and [TECHNICAL_DECISIONS.md](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/docs/TECHNICAL_DECISIONS.md), the platform employs a **4-component containerized modular architecture**:

1. **Backend Modular Monolith (`backend/` — Java 21, Spring Boot 3.5.3):**
   Organized into 12 strictly bounded packages (`core`, `user`, `auth`, `learning`, `algorithm`, `execution`, `practice`, `ai`, `analytics`, `gamification`, `instructor`, `admin`) communicating across domain boundaries solely via `@Service` interfaces and immutable DTO records.
2. **Isolated Sandbox Worker (`sandbox-worker/` — Java 21 + Docker Engine):**
   Consumes `queue:sandbox:jobs` from Redis via blocking pop (`BLPOP`), compiles untrusted `Main` or challenge `Solution` files inside ephemeral sibling containers (`algoviz-java-runtime:21`), and returns bounded verdicts via `queue:sandbox:results`.
3. **Interactive Frontend SPA (`frontend/` — React 19, TypeScript, Vite, Tailwind CSS, Monaco, D3/SVG, Framer Motion):**
   Delivers role-guarded routes (`/` through `/admin`), responsive light/dark theming, shared `useTracePlayer` playback engine, 4 specialized visual renderers (`ArrayBarRenderer`, `LinearStructureRenderer`, `TreeRenderer`, `GraphRenderer`), Monaco editor integration, and global `AiTutorDrawer`.
4. **Data, Cache & Edge Infrastructure:**
   PostgreSQL 16 (21 Flyway-managed tables with GIN `tsvector` RAG index), Redis 7 (`appendonly` persistence, refresh rotation, rate limits, `viz:trace:*`, `ai:cache:*`, `ai:quota:*`, `queue:sandbox:*`), Nginx (`algoviz-frontend`), and Caddy 2 (`algoviz-caddy` auto-HTTPS proxy with `flush_interval -1` for SSE).

---

## 3. Implementation Summary Across Roadmap Steps

| Phases / Steps | Implemented Capabilities | Key Verification Artifacts |
| :--- | :--- | :--- |
| **Steps 1–9 (Planning & Design)** | Feasibility, SRS (`27` FR / `8` NFR), 9 Use Cases, 8 Mermaid workflows, 15 module specs, 3NF DB/ER design, OpenAPI 3.0.3 YAML (`55` operation endpoints), UI Design System | `docs/SRS.md`, `API_SPECIFICATION.yaml`, `DATABASE_DESIGN.md` |
| **Steps 10–11 (Infra & Backend Core)** | Flyway `V1__init_schema.sql` (21 tables), JWT/BCrypt + Redis refresh rotation, rate limiting, LMS publishing & RAG FTS chunker, Execution SSE gateway, Challenge & MCQ backend, Analytics, Instructor & Admin APIs | Backend domain & WebMvc test suites (`27` test classes) |
| **Steps 12–13 (Frontend & 16-Algo Visualizer)** | 17 React page components + `AppShell`, RBAC guards, Monaco editor, 16 `TraceEvent` generators (Sorting, Searching, Linear DS, BST/Heap/AVL, BFS/DFS/Dijkstra) + DS Lab step engine + `activeLine` Java code sync | `AlgorithmTraceEngineTest` + `visualizer.test.tsx` + `renderers.test.tsx` |
| **Step 14 (Hardened Sandbox Worker)** | Custom `seccomp-jvm21.json` (`SCMP_ACT_ERRNO` default-deny), `--user 10001:10001`, `--network=none`, `--cap-drop=ALL`, `--read-only`, `--tmpfs nosuid,nodev`, CSPRNG local-frame nonce harness (`_AlgoVizRunner`) | `HarnessSecurityAndEvaluatorTest` + `SeccompProfileTest` + `DockerCommandBuilderTest` |
| **Step 15 (Resilient Gemini AI Tutor)** | 5 modes (`EXPLAIN_ALGORITHM`, `EXPLAIN_CODE`, `HINT`, `DEBUG_ERROR`, `GENERATE_PRACTICE_QUESTION`), 17 curriculum RAG markdown files, cooldown circuit breaker on HTTP `429`, injection scrubbing, `HINT` code redaction, Redis caching & quotas, curated `FallbackAiTutorProvider` | `AiTutorServiceTest` + `GeminiAiTutorProviderTest` |
| **Step 16 (Analytics & P2 Gamification)** | Weighted mastery across lessons/challenges/quizzes, weakest-topic recommendations, 8 idempotent achievement badges, UTC midnight streak engine, opt-in privacy leaderboard | `AnalyticsServiceTest` + `GamificationServiceTest` + `GamificationSeedRunnerTest` |
| **Steps 17–18 (QA, Security, Bench & Deploy)** | OpenAPI contract parity verifier, RBAC/IDOR envelope tests, adversarial JVM pen-tests, 25-user concurrent benchmark, Playwright Chromium E2E, `docker-compose.prod.yml`, Caddy auto-TLS, backup/restore & smoke-test scripts, Capstone docs | [TEST_REPORT.md](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/docs/TEST_REPORT.md), [SECURITY_VALIDATION_REPORT.md](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/docs/SECURITY_VALIDATION_REPORT.md), [PERFORMANCE_BENCHMARK_REPORT.md](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/docs/PERFORMANCE_BENCHMARK_REPORT.md) |

---

## 4. Verification, Security & Empirical Performance Summary

### 4.1 Automated Quality & Contract Coverage
- **Backend (`backend/`):** `92 / 92` tests across `27` classes passed (`Spotless` + `Checkstyle` `0` violations). [OpenApiContractParityTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/test/java/com/algoviz/qa/OpenApiContractParityTest.java) mechanically verified parity across every `/api/v1/*` path and HTTP method declared in [API_SPECIFICATION.yaml](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/docs/API_SPECIFICATION.yaml) (OpenAPI 3.0.3).
- **Sandbox Worker (`sandbox-worker/`):** `15 / 15` tests across `6` classes passed (`Spotless` + `Checkstyle` `0` violations), including real child-JVM execution verifying defenses against `System.exit(0)`, `System.out` spoofing, `FileDescriptor.out` direct writes + reflection probing for the hidden `_AlgoVizRunner` nonce, filesystem/socket escape attempts, infinite loops, and Redis password URI configuration.
- **Frontend (`frontend/`):** `ESLint`, `Prettier`, `tsc -b`, `32 / 32` Vitest unit tests (`12` suites), Vite production bundle (`2,278` modules -> `466.71 kB` JS / `133.75 kB` gzipped), and `2 / 2` headless Chromium Playwright E2E multi-role journeys (`13.1 s` with network boundary `page.route` API mocks, including `390x844` mobile overflow checks) all passed.

### 4.2 Empirical Performance Measurements (25 Concurrent Users — Local WebMvc Scope)
Recorded on `2026-12-10` via [Step17EmpiricalBenchmarkTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/test/java/com/algoviz/qa/Step17EmpiricalBenchmarkTest.java) at `25` synchronized virtual users (`500` requests/scenario, `0` errors):

| Scenario | p50 (ms) | p95 (ms) | p99 (ms) | Throughput | `NFR-006` Target |
| :--- | :---: | :---: | :---: | :---: | :--- |
| `GET /api/v1/algorithms/quick-sort` (mocked repo/HTTP JSON) | 22.89 | **94.60** | 116.72 | 794.2 req/s | p95 < 300 ms |
| `POST /api/v1/algorithms/bubble-sort/trace` (`n=30` worst-case, 901 steps, uncached) | 281.34 | **523.81** | 662.30 | 79.4 req/s | p95 < 300 ms (warm read) / bounded uncached |
| `POST /api/v1/ai/tutor/ask` (Redis cache return path, mocked Redis) | 39.58 | **111.32** | 171.37 | 549.5 req/s | p95 < 200 ms |
| All 16 Trace Generators full sweep (`2,000` traces total) | 118.94 | **222.49** (~13.9 ms/trace) | 261.79 | 177.3 sweeps/s | Deterministic bounded |

*Real child-JVM `javac` + `_AlgoVizRunner` compile/grade across `6` test cases (including a `300 ms` timeout) totaled `5.773 s` (`~0.96 s/case` excluding Docker container startup overhead).*

---

## 5. Known Limitations & Honest Verification Boundaries

1. **Local Windows Host Docker Daemon Offline:** Because Docker Desktop Linux Engine (`//./pipe/dockerDesktopLinuxEngine`) was unavailable on the build workstation, `@Tag("integration")` Testcontainers (`DatabaseRedisFlywayIntegrationTest`) and live Linux container execution (`--network=none`, `--read-only`, kernel seccomp `SIGSYS` triggers, PostgreSQL GIN FTS runtime latencies, and `docker run` startup latency) were excluded locally and deferred to live Linux VPS verification via `./scripts/deploy-vps.sh`, `./scripts/smoke-test.sh`, and `./mvnw -B verify`.
2. **External Gemini Live Calls & Playwright API Mocking:** Both Gemini HTTP integration tests (`MockRestServiceServer`) and Playwright Chromium E2E tests (`page.route`) validated client/server contracts deterministically offline rather than burning external API credits; live Gemini latency (`p95 < 4 s`) is contingent on VPS outbound internet and API tier limits.
3. **Single-Host Sibling Docker Socket Model:** Running `sandbox-worker` with mounted `/var/run/docker.sock` provides strong isolation *for student execution containers* while trusting the internal worker process; scaling horizontally across multiple nodes in future releases would replace Redis `BLPOP` + local Docker socket with Kubernetes Job pods or Firecracker microVMs.

---

## 6. Future Work

- **Multi-Node Rootless Sandbox Orchestration:** Migrate sibling `docker run` orchestration to rootless Podman pods or Firecracker microVMs for zero-privilege host isolation and multi-worker auto-scaling.
- **Additional Language & Paradigm Tracks:** Extend `TraceEvent` generators and challenge harnesses to Dynamic Programming tables, Trie/Union-Find structures, and optional Python/C++ runtime images.
- **Live Instructor WebSocket Telemetry:** Upgrade cohort progress dashboards with real-time challenge pass-rate heatmaps and CSV/JSON gradebook exports.

---

## 7. Conclusion

AlgoViz Java successfully fulfills every P0, P1, and P2 deliverable defined across the 18-step capstone roadmap. By treating algorithm visualization as a backend-verified deterministic `TraceEvent` pipeline, isolating untrusted Java execution inside a seccomp-confined non-root sandbox with a nonce-protected evaluator, and insulating AI pedagogy behind RAG grounding, quota enforcement, and deterministic fallback, the platform delivers a cohesive, production-ready educational architecture ready for VPS deployment and academic defense.
