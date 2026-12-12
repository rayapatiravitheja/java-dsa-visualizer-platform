# AlgoViz Java — System Architecture

**Document ID:** AVJ-DOC-09  
**Version:** 1.0  
**Date:** 2026-12-05  
**Project:** AlgoViz Java – AI-Powered Interactive Java Data Structures and Algorithms Learning Platform  
**Author:** Individual Capstone Developer  
**Status:** Approved & Implemented (Step 5 Baseline)  

---

## 1. Purpose & Scope

This document defines the complete technical architecture of **AlgoViz Java** across all eight required architectural views, establishing component boundaries, communication protocols, security trust zones, caching, asynchronous job processing, and deployment topology before detailed module design (Step 6), database design (Step 7), and OpenAPI contracts (Step 8).

---

## 2. High-Level System Architecture

AlgoViz Java uses a **three-zone trust architecture** managed under a modular monolith + isolated worker pattern:

1. **Client Zone (Browser SPA):** React 19 + TypeScript application executing solely in the browser; never holds external API keys, database credentials, or hidden challenge test suites.
2. **Trusted Application Zone (Spring Boot 3 Modular Monolith + PostgreSQL + Redis):** Handles authentication/RBAC, curriculum delivery, deterministic `TraceEvent` generation, practice/assessment grading orchestration, analytics, admin governance, and server-side Gemini AI calls.
3. **Untrusted Execution Zone (`sandbox-worker` + Disposable Docker Containers):** Consumes queued Java execution jobs from Redis and launches ephemeral, network-isolated, non-root, seccomp-confined containers (`--network=none`, `--cap-drop=ALL`, `--read-only`). Untrusted student bytecode never runs inside the Spring Boot JVM.

### Cross-Component Communication Summary

| Source | Target | Protocol / Mechanism | Security / Contract |
| :--- | :--- | :--- | :--- |
| React 19 SPA | Spring Boot API | HTTPS REST (`JSON`) | JWT Bearer access token; refresh token cookie/body; standardized error envelope |
| React 19 SPA | Spring Boot Execution Gateway | HTTPS `SSE` (with HTTP polling fallback) | Per-user job ownership verified via JWT before streaming status |
| Spring Boot API | PostgreSQL 16 | JDBC / JPA + Flyway *(migrations created Step 10+)* | Parameterized queries; least-privilege DB credentials |
| Spring Boot API | Redis 7 | Lettuce / Spring Data Redis | Namespaced keys for sessions, cache, rate limits, quotas, and job queue |
| Spring Boot Execution | `sandbox-worker` | Redis Queue + Result Pub/Sub/Hash | Job payload contains source + bounded inputs; hidden tests resolved worker/server-side |
| `sandbox-worker` | Disposable JDK 21 Container | Docker Engine CLI/API | Non-root UID, `--network=none`, seccomp, `--cap-drop=ALL`, `no-new-privileges`, `--read-only`, cgroup limits |
| Spring Boot AI Module | Gemini API | HTTPS REST (`AiTutorProvider`) | Server-side API key only; configurable quota gate + Redis cache + deterministic fallback |

---

## 3. Frontend Architecture (`React 19 + TypeScript + Vite`)

### 3.1 Structural Organization (Feature-Sliced SPA)
- `src/app/` — App shell, router, global providers (Auth, Theme dark/light, Query client, Toast/Error boundary).
- `src/shared/` — Tailwind + `shadcn/ui` primitives, accessible layout shells, typed API client (`fetch` wrapper with automatic 401 refresh retry), error parser.
- `src/features/auth/` — Login, Registration, Profile, RBAC route guards (`Student`, `Instructor`, `Admin`).
- `src/features/learning/` — Course catalog, Topic tree, Markdown lesson viewer, completion toggle.
- `src/features/visualizer/` — **Reusable Visualization Engine** (`TraceEvent` player state machine + pluggable renderers + Monaco line-sync bridge).
- `src/features/sandbox/` & `src/features/practice/` — Monaco Java 21 IDE, custom `stdin` runner, SSE/polling execution console, Coding Challenge solver, MCQ runner.
- `src/features/ai-tutor/` — Contextual AI drawer (`EXPLAIN_CODE`, `EXPLAIN_ALGORITHM`, `HINT`, `DEBUG_ERROR`, P2 `GENERATE_PRACTICE_QUESTION`), quota indicator, fallback badge.
- `src/features/analytics/`, `src/features/instructor/`, `src/features/admin/` — Role-specific dashboards and P1/P2 management views.

### 3.2 Visualization Engine Architecture
The visualization engine is strictly decoupled from individual algorithms:
- **Playback State Machine (`useTracePlayer`):** Pure reducer managing `steps: TraceStep[]`, `currentIndex`, `isPlaying`, `speedMultiplier` (`0.25x`–`4x`), `play()`, `pause()`, `next()`, `prev()`, `seek(index)`, and `reset()`.
- **Renderer Registry:** Maps `algorithmCategory` (`ARRAY_SORT`, `ARRAY_SEARCH`, `LINEAR_DS`, `TREE`, `GRAPH`) to dedicated D3.js/SVG + Framer Motion renderers (`ArrayBarRenderer`, `LinearStructureRenderer`, `TreeRenderer`, `GraphRenderer`).
- **Synchronized Code & Watch Panel:** Reads `steps[currentIndex].activeLine` to highlight the exact line in read-only Monaco, renders `variables` watch map, and displays `explanation` + `metrics` (`comparisons`, `swaps`, `steps`).

---

## 4. Backend Modular Monolith Architecture (`Java 21 + Spring Boot 3`)

### 4.1 Package & Dependency Rules
All backend code resides under `com.algoviz` in isolated vertical modules. Cross-module calls occur **only** through explicit `@Service` interfaces and immutable Java `record` DTOs—never by importing another module's JPA `@Entity` or `Repository` directly:
- `com.algoviz.core` — Security filter chain, global `@RestControllerAdvice` (`ProblemDetail` / standard envelope), correlation ID MDC filter, pagination/validation utilities, Redis/Postgres configuration.
- `com.algoviz.auth` & `com.algoviz.user` — Registration (`STUDENT` enforced), BCrypt hashing, JWT signing/verification, Redis refresh token rotation/revocation, profile APIs.
- `com.algoviz.learning` — Courses, topics, lessons, completion records, idempotent Git-seeded curriculum loader.
- `com.algoviz.algorithm` — Algorithm registry, curated Java 21 snippet store, input validators, deterministic `TraceGenerator` implementations, `activeLine` invariant verifier.
- `com.algoviz.execution` — Job validation, Redis rate limiting, job state persistence, Redis queue producer, SSE/polling status controller.
- `com.algoviz.practice` — Coding challenges, public/hidden test-case storage, challenge submission grading orchestration, MCQ quizzes & scoring.
- `com.algoviz.ai` — `AiTutorProvider` interface, `GeminiAiTutorProvider`, `FallbackAiTutorProvider`, RAG retriever, quota/cache/usage service.
- `com.algoviz.analytics` & `com.algoviz.gamification` — Topic mastery aggregation, activity summaries, P2 XP/badges/streaks/recommendations.
- `com.algoviz.instructor` & `com.algoviz.admin` — Authoring facades, user/role governance, quota configuration, audit log service, system telemetry.

---

## 5. AI Service Architecture (`Gemini API + RAG + Fallback`)

Because Gemini free-tier availability and quotas are uncertain external assumptions (`FEASIBILITY_REPORT.md` §2.4), the AI module follows a **resilience-first pipeline**:

1. **Input Guard & Sanitizer:** Enforces max prompt/code lengths, strips control/injection delimiters, and isolates user prompt text inside structured user turns beneath immutable system instructions (explicitly forbidding full spoiler solutions in `HINT` mode).
2. **Response Cache Lookup (Redis):** For deterministic/semi-static queries (`EXPLAIN_ALGORITHM`, common lesson concepts keyed by `lessonId + mode + normalizedQueryHash`), returns cached grounded answers immediately without consuming external quota.
3. **Configurable Quota Gate:** Checks configurable per-user daily request/token limit and global daily safety cap (stored in DB config + enforced atomically in Redis).
4. **Grounded Context Retrieval (RAG):** Queries PostgreSQL full-text search + metadata filtering over chunked, verified curriculum Markdown notes (`curriculum/rag/`), injecting top relevant snippets plus active lesson/code/error context.
5. **Provider Abstraction (`AiTutorProvider`):**
   - `GeminiAiTutorProvider`: Invokes Gemini REST/SDK endpoint with strict connect/read timeouts and circuit-breaker/retry limits.
   - `FallbackAiTutorProvider`: Triggered automatically when quota is exhausted, Gemini returns `429`/5xx/timeout, or in test/offline profiles—returning cached lesson explanations or deterministic rule-based DSA debugging hints without HTTP `500` failures.
6. **Usage Telemetry:** Persists `ai_usage_logs` (`userId`, `mode`, `providerUsed` [`GEMINI`/`CACHE`/`FALLBACK`], `tokensEstimated`, `latencyMs`, `status`) for Admin observability.

---

## 6. Java Sandbox Architecture (Defense-in-Depth)

Untrusted Java 21 code execution runs strictly inside **`sandbox-worker`** (a standalone Java/worker service outside the Spring Boot API process):

### 6.1 Container Hardening Controls (`NFR-003`)
Every job launches a fresh, disposable container (minimal JDK 21 image) with all of the following flags applied simultaneously:
- **Non-Root User:** `--user 10001:10001` (dedicated unprivileged UID/GID with no shell login).
- **Network Isolation:** `--network=none` (zero outbound or inbound sockets).
- **Capabilities & Privilege Lock:** `--cap-drop=ALL` and `--security-opt=no-new-privileges:true`.
- **Syscall Filtering:** `--security-opt=seccomp=<jvm21-sandbox-profile.json>` (blocking dangerous syscalls such as `ptrace`, `mount`, `kexec_load`, `clone` namespace creation, raw sockets, and module loading while permitting standard JVM 21 execution).
- **Restricted Filesystem:** `--read-only` root filesystem paired with a size-bounded `--tmpfs /work:rw,nosuid,nodev,size=32m` (plus `noexec` on user output paths; source/class files strictly inside `/work`).
- **Resource & Process Ceilings:** `--memory=256m --memory-swap=256m` (disables swap), `--cpus=0.5`, `--pids-limit=64` (mitigates fork bombs).
- **Hard Timeouts & Cleanup:** Separate wall-clock deadlines (e.g., 5 s compile, 3 s execution per run) enforced by worker watchdog thread issuing `docker rm -f <containerId>` and deleting host temp workspaces in a `finally` block plus startup orphan-container sweeper.

### 6.2 Protection Against Harness Termination or Verdict Spoofing
To ensure untrusted student `Solution` code cannot call `System.exit(0)`, tamper with memory via reflection, or print fake pass markers to `stdout`:
- **Process/Boundary Separation:** The trusted challenge evaluator **does not trust `stdout` or process exit codes generated directly by student code as a pass signal**.
- Student code runs inside the untrusted container via a minimal invocation wrapper writing structured serialized return values to a dedicated result channel/file isolated from `System.out`, while the **trusted evaluator outside the untrusted container** (in `sandbox-worker`) deserializes, checks assertions against expected outputs, and assigns `ACCEPTED`/`WRONG_ANSWER`.
- Any premature exit (`System.exit`), missing/malformed result channel, timeout, or OOM is unconditionally classified as `RUNTIME_ERROR` or `TIMEOUT` (never `ACCEPTED`).

---

## 7. Cache Architecture (`Redis 7`)

| Namespace Prefix | Purpose | TTL / Eviction Policy |
| :--- | :--- | :--- |
| `auth:refresh:{tokenId}` | Active refresh token metadata (allows instant rotation & revocation) | Refresh TTL (e.g., 7 days); deleted on rotation/logout |
| `rl:exec:{userId}` | Sliding/fixed window rate limit for sandbox submissions | 1 minute / 1 hour windows |
| `rl:auth:{ip}` | Login/register brute-force throttling | 15 minutes |
| `ai:quota:user:{userId}:{yyyyMMdd}` | Daily AI request & token counters (configurable limits) | 25 hours |
| `ai:quota:global:{yyyyMMdd}` | Global daily AI safety cap counter | 25 hours |
| `ai:cache:{hash}` | Cached grounded AI explanations for common lesson/algorithm queries | 24 hours (evicted/invalidated on lesson publish) |
| `lms:course:{slug}` / `viz:trace:{algo}:{hash}` | Read-through cache for published lessons and deterministic traces | 1–6 hours (invalidated on Instructor publish/update) |
| `exec:job:{jobId}` | Transient execution job status & SSE notification channel | 15 minutes after terminal state |

---

## 8. Background Job Architecture

1. **Enqueue:** Spring Boot `execution` service persists `ExecutionJob(QUEUED)` in PostgreSQL, pushes `{jobId}` onto Redis queue (`queue:sandbox:jobs`), and returns `202 Accepted`.
2. **Consume:** `sandbox-worker` runs a bounded consumer pool (`BRPOP` / Redis Stream consumer group with configurable max concurrent containers, e.g., 2–4 on a single VPS) to prevent CPU/RAM thrashing.
3. **State Updates:** Worker transitions status `QUEUED -> COMPILING -> RUNNING -> COMPLETED | COMPILE_ERROR | WRONG_ANSWER | RUNTIME_ERROR | TIMEOUT | SECURITY_VIOLATION`, updating Redis job hash + publishing to Redis Pub/Sub channel `exec:events:{jobId}` and persisting final results back via PostgreSQL/internal status update.
4. **Client Delivery:** Spring Boot streams updates over **SSE** (`GET /api/v1/executions/{jobId}/events`) with automatic fallback to `GET /api/v1/executions/{jobId}` polling if SSE drops.
5. **Reaper & Recovery:** Startup sweep and periodic watchdog clean up any orphaned `algoviz-sandbox-*` containers or stale `RUNNING` jobs exceeding max wall-clock ceiling.

---

## 9. Deployment Architecture

- **Local Development & Defense Parity (`docker-compose.yml`):** Orchestrates `frontend` (Vite/Nginx), `backend` (Spring Boot 3), `sandbox-worker` (mounted Docker socket to spawn sibling containers—**not** mounted on `backend`), `postgres`, and `redis` on isolated internal Docker networks.
- **Production Topology (Docker-Capable Linux VPS):**
  - **Reverse Proxy (`Caddy` or `Nginx`):** Terminates **TLS/HTTPS** (ports 80/443), proxies `/api/*` to `backend:8080`, and serves built static React SPA assets (with SPA fallback).
  - **Network Segmentation:** Only the reverse proxy exposes 80/443 publicly; `postgres`, `redis`, `backend`, and `sandbox-worker` reside on private internal bridge networks; spawned JDK 21 sandbox containers attach to `--network=none`.
  - **Backups & Monitoring:** Scheduled daily `pg_dump` backups to encrypted/off-host storage, structured JSON logs with correlation IDs, Spring Actuator `/actuator/health` probes, and worker container-count/queue-depth metrics exposed to the Admin Dashboard.

---

## 10. Traceability to Next Steps

- **Step 6 (`MODULE_SPECIFICATIONS.md`):** Expands each Spring Boot & Sandbox module's internal services, DTOs, permissions, and error cases.
- **Step 7 (`DATABASE_DESIGN.md`, `ER_DIAGRAM.md`):** Maps persistent entities (`users`, `courses`, `lessons`, `challenges`, `execution_jobs`, `ai_usage_logs`, `audit_logs`, etc.) without generating `.sql` files until Step 10.
- **Step 8 (`API_SPECIFICATION.yaml`):** Locks exact REST and SSE endpoints between React and Spring Boot.
