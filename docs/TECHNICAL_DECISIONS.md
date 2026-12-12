# AlgoViz Java — Technical Decisions & Architecture Decision Records (ADRs)

**Document ID:** AVJ-DOC-11  
**Version:** 1.0  
**Date:** 2026-12-05  
**Project:** AlgoViz Java – AI-Powered Interactive Java Data Structures and Algorithms Learning Platform  
**Author:** Individual Capstone Developer  
**Status:** Approved & Implemented (Step 5 Baseline)  

---

## 1. Purpose

This document records the core Architecture Decision Records (**ADRs**) for **AlgoViz Java**, resolving the architectural choices carried forward from Phase 1 (hosting topology, seccomp baseline, RAG storage, modular monolith boundaries, trace ownership, and AI/sandbox resilience) while documenting trade-offs and downstream consequences.

---

## 2. ADR Summary Index

| ADR ID | Decision Title | Status | Resolves Open Decision |
| :--- | :--- | :--- | :--- |
| **ADR-001** | Modular Monolith (`Spring Boot 3`) + Single External Worker | Accepted | Backend architecture |
| **ADR-002** | Docker-Capable Linux VPS Deployment Topology | Accepted | Unresolved Decision #1 (Hosting) |
| **ADR-003** | Backend-Generated Deterministic `TraceEvent` Engine | Accepted | Visualization trace ownership |
| **ADR-004** | Multi-Layer Docker Sandbox + Custom JVM 21 Seccomp Profile | Accepted | Unresolved Decision #2 (Seccomp) |
| **ADR-005** | Externalized Trusted Challenge Evaluator Boundary | Accepted | Unresolved Decision #3 (Harness boundary) |
| **ADR-006** | `AiTutorProvider` Abstraction, PostgreSQL FTS RAG & Fallback | Accepted | Unresolved Decision #4 (RAG store) & AI resilience |
| **ADR-007** | SSE with Polling Fallback for Execution Job Status | Accepted | Async client communication |
| **ADR-008** | Stateless JWT Access + Redis Refresh Token Rotation | Accepted | Auth & RBAC session model |
| **ADR-009** | Git-Seeded Curriculum & RAG Corpus Pack | Accepted | Content bootstrapping |

---

## 3. Detailed Architecture Decision Records

### ADR-001: Spring Boot 3 Modular Monolith + One Isolated Execution Worker
- **Context:** One individual developer must deliver Auth, LMS, Trace Generation, Execution Gateway, Practice, AI Tutor, Analytics, and Admin over a 16-week planning objective.
- **Decision:** Build the main backend as a single **Spring Boot 3 modular monolith** with strict package-level module boundaries (`controller -> service -> repository`, DTOs only), paired with **one external process (`sandbox-worker`)** strictly for untrusted Java execution.
- **Alternatives Rejected:** Multi-service microservices architecture (excessive solo DevOps, distributed transaction, and RPC boilerplate overhead); single-process monolith running `javac`/`java` via `ProcessBuilder` (unacceptable security risk).
- **Consequences:** Enables rapid solo refactoring, ACID PostgreSQL transactions across LMS/Practice/Analytics, and strict isolation of untrusted code without microservice tax.

### ADR-002: Production Hosting on a Docker-Capable Linux VPS
- **Context:** `sandbox-worker` must launch ephemeral `--network=none`, `--cap-drop=ALL`, seccomp-confined JDK 21 containers. Standard PaaS platforms (Railway, Render, Cloud Run) disallow `/var/run/docker.sock` or privileged container spawning.
- **Decision:** Target a **single Docker-capable Linux VPS** (e.g., 2–4 vCPU, 4–8 GB RAM) running Docker Compose behind Caddy/Nginx auto-HTTPS for capstone deployment—with an optional split architecture (managed web/DB + dedicated small Docker VM for `sandbox-worker`) if cloud credits dictate. Local developer Docker Compose maintains 100% parity.
- **Alternatives Rejected:** PaaS-only deployment (incompatible with isolated Docker sandbox); Kubernetes + gVisor cluster (over-engineered for a solo 16-week capstone).
- **Consequences:** Straightforward solo deployment, predictable cost, and full control over seccomp/cgroup flags; requires basic Linux VPS hardening (firewall, non-root Docker configuration, automated `pg_dump` backups).

### ADR-003: Backend-Generated Deterministic `TraceEvent` Sequences
- **Context:** Visualizing Java algorithms requires step-by-step state mutations synchronized to exact Java source lines (`activeLine`).
- **Decision:** Generate `TraceEvent[]` sequences deterministically in the backend `algorithm` module over **curated reference Java 21 snippets** using **validated custom user data inputs** (`1 <= n <= 30`). Arbitrary student-edited Java code executes in the Docker sandbox rather than the visualizer.
- **Alternatives Rejected:** Live JVM JDI/bytecode tracing of arbitrary student code (high engineering risk, slow startup, fragile line mapping); duplicating algorithm logic separately in TypeScript (risks drift between Java snippet and JS execution).
- **Consequences:** Guarantees deterministic, testable traces whose `activeLine` indices are verified against the canonical Java snippets in JUnit; Tree/Graph snapshot schemas will be finalized in Step 13 after Bubble Sort validation.

### ADR-004: Multi-Layer Docker Hardening + Custom JVM 21 Seccomp Profile
- **Context:** Untrusted student Java submissions could attempt fork bombs, memory bombs, network scanning, filesystem tampering, or kernel syscall exploits.
- **Decision:** Enforce defense-in-depth flags on every sandbox container: non-root UID (`10001`), `--network=none`, `--cap-drop=ALL`, `--security-opt=no-new-privileges:true`, `--read-only` rootfs with bounded `nosuid`/`nodev` `--tmpfs /work`, strict `--cpus`, `--memory`/`--memory-swap`, `--pids-limit`, wall-clock timeouts, and a **tailored restrictive seccomp profile** derived from Docker's baseline with unnecessary networking/namespace/kernel syscalls removed once tested against JDK 21 `javac`/`java` in Step 14.
- **Alternatives Rejected:** `ProcessBuilder` with Java `SecurityManager` (deprecated/removed in modern Java and insufficient against native/resource attacks); Docker defaults without `--cap-drop=ALL`/`--network=none`/`no-new-privileges`.
- **Consequences:** Strongest practical isolation available on standard Linux Docker hosts; Step 14 must explicitly validate the custom seccomp profile against JDK 21 thread/GC syscalls so legitimate Java programs do not fail with `SIGSYS`.

### ADR-005: Externalized Trusted Challenge Evaluator Boundary
- **Context:** If a trusted JUnit or `Driver` harness runs inside the same JVM as student `Solution` code, student code can call `System.exit(0)`, hijack `System.out`, mutate harness state via reflection, or print fake pass strings.
- **Decision:** Separate the untrusted execution phase from the trusted grading verdict phase. Untrusted student code executes inside the isolated container via a minimal runner that writes serialized return outputs/exceptions to a dedicated output file/stream separate from `System.out`. The **trusted grader inside `sandbox-worker` (outside the untrusted container/JVM)** evaluates assertions against expected outputs and rejects any missing/corrupted output, premature `System.exit`, or timeout as `RUNTIME_ERROR` / `SECURITY_VIOLATION` / `TIMEOUT`.
- **Alternatives Rejected:** Running JUnit inside the same untrusted JVM and trusting `stdout` markers (`PASS`/`FAIL`).
- **Consequences:** Prevents verdict spoofing and premature exit bypasses cleanly without bundling heavy test frameworks inside the untrusted runtime container.

### ADR-006: `AiTutorProvider` Abstraction, PostgreSQL FTS RAG, Quotas & Fallback
- **Context:** Gemini free-tier availability, RPM/RPD limits, and pricing are uncertain external assumptions; AI features must also stay grounded in verified DSA lessons without spoiling challenge solutions.
- **Decision:**
  1. Access Gemini solely via a backend `AiTutorProvider` interface (`GeminiAiTutorProvider` + deterministic `FallbackAiTutorProvider`).
  2. Implement RAG using **PostgreSQL full-text search (`tsvector`/GIN) + topic/lesson metadata filtering** over chunked Git-seeded curriculum Markdown notes (no separate vector database or embedding cost required for solo capstone).
  3. Enforce configurable per-user and global daily quotas in Redis, cache recurring explanations in Redis, persist AI usage logs in PostgreSQL, and degrade gracefully to cached/deterministic hints on `429`/timeout/quota exhaustion.
- **Alternatives Rejected:** Calling Gemini from React (exposes API keys); introducing Qdrant/Pinecone/Milvus (unnecessary ops overhead); hard-failing with HTTP `500` when Gemini quotas exhaust.
- **Consequences:** Zero extra vector infrastructure to operate, complete resilience to Gemini free-tier instability, and predictable cost control. Exact Gemini model ID and numeric quota defaults are finalized in Step 15.

### ADR-007: Server-Sent Events (SSE) with HTTP Polling Fallback
- **Context:** Sandbox compilation and test execution are asynchronous (`2–8 s` target turnaround).
- **Decision:** Expose an authenticated **SSE** endpoint (`GET /api/v1/executions/{jobId}/events`) backed by Redis Pub/Sub for real-time job state updates, paired with a standard `GET /api/v1/executions/{jobId}` polling endpoint as a resilient fallback.
- **Alternatives Rejected:** Full STOMP/WebSocket broker (unnecessary complexity for unidirectional job updates); synchronous HTTP blocking on `/run` (risks reverse-proxy timeouts and thread starvation).
- **Consequences:** Keeps Spring Boot request threads non-blocking and responsive while remaining proxy-friendly and simple to test.

### ADR-008: Short-Lived JWT Access Tokens + Redis Refresh Token Rotation
- **Context:** Need stateless API authentication with immediate logout/revocation and suspension enforcement.
- **Decision:** Issue short-lived JWT access tokens (e.g., 15 min) carrying user ID and role, paired with opaque **Redis-stored refresh tokens** supporting single-use rotation on `/refresh` and immediate deletion on logout/account suspension.
- **Alternatives Rejected:** Long-lived non-revocable JWTs (cannot revoke compromised sessions); sticky HTTP server sessions (less clean for SPA + SSE API contracts).
- **Consequences:** Balances stateless request verification with instant session revocation control.

### ADR-009: Git-Seeded Curriculum & RAG Corpus Pack
- **Context:** A solo developer cannot afford manual UI data entry every time a local database or Testcontainers environment resets.
- **Decision:** Store initial P0/P1 DSA courses, topics, lessons, reference Java 21 snippets, public/hidden coding challenge suites, MCQs, and RAG Markdown notes as version-controlled seed manifests under `backend/src/main/resources/curriculum/`, loaded idempotently on startup.
- **Alternatives Rejected:** Manual-only SQL dumps or manual Instructor UI entry before tests can run.
- **Consequences:** Ensures reproducible dev, CI, Testcontainers, and Playwright environments from Day 1 of Phase 6 while still allowing Instructors to author additional live content in the UI.
