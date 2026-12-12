# AlgoViz Java — Architecture Diagrams

**Document ID:** AVJ-DOC-10  
**Version:** 1.0  
**Date:** 2026-12-05  
**Project:** AlgoViz Java – AI-Powered Interactive Java Data Structures and Algorithms Learning Platform  
**Author:** Individual Capstone Developer  
**Status:** Approved & Implemented (Step 5 Baseline)  

---

## 1. High-Level System Architecture

```mermaid
flowchart TB
    User["Student / Instructor / Admin Browser"]

    subgraph Edge["Edge / Reverse Proxy"]
        Proxy["Caddy or Nginx (HTTPS TLS Termination)"]
    end

    subgraph AppNet["Private Application Network"]
        SPA["React 19 + TS Static Assets"]
        API["Spring Boot 3 Modular Monolith (Java 21)"]
        PG[("PostgreSQL 16 + Flyway")]
        Redis[("Redis 7 (Cache, Quotas, Queue, Pub/Sub)")]
        Worker["Isolated Java Sandbox Worker"]
    end

    subgraph Untrusted["Untrusted Execution Zone (--network=none)"]
        Docker["Disposable Hardened JDK 21 Containers"]
    end

    Gemini["Gemini API (External HTTPS)"]

    User -->|"HTTPS 443"| Proxy
    Proxy -->|"Static Bundle"| SPA
    Proxy -->|"REST / SSE (/api/v1/*)"| API
    API -->|"JDBC / JPA"| PG
    API -->|"Cache / Quotas / Queue / SSE PubSub"| Redis
    API -->|"AiTutorProvider (Server Key)"| Gemini
    Worker -->|"BRPOP Jobs / Publish Verdicts"| Redis
    Worker -->|"Record Results"| PG
    Worker -->|"Spawn & Reap Ephemeral Containers"| Docker
```

---

## 2. Frontend Architecture (`React 19 + TypeScript`)

```mermaid
flowchart TD
    Router["App Router & Auth/RBAC Guards"] --> PublicPages["Public & Auth Pages"]
    Router --> StudentPages["Student Workspace (Dashboard, Lessons, Visualizer, IDE, Practice, Analytics)"]
    Router --> InstrPages["Instructor Dashboard (P1)"]
    Router --> AdminPages["Admin Dashboard (P1)"]

    StudentPages --> VizEngine["Reusable Visualization Engine"]
    StudentPages --> CodeIDE["Monaco Java 21 IDE & Sandbox Console"]
    StudentPages --> AITutor["AI Tutor Drawer (P1)"]

    VizEngine --> Store["useTracePlayer Reducer (play/pause/step/seek/speed)"]
    Store --> Renderers["Pluggable SVG/D3 + Framer Motion Renderers"]
    Store --> LineSync["Monaco activeLine Highlighter + Variable Watch"]

    PublicPages --> ApiClient["Typed REST + SSE Client (JWT + Refresh Retry)"]
    StudentPages --> ApiClient
    InstrPages --> ApiClient
    AdminPages --> ApiClient
```

---

## 3. Backend Modular Monolith Architecture

```mermaid
flowchart LR
    Core["core (Security, Exception Envelope, Config, Correlation IDs)"]
    Auth["auth & user (JWT, Redis Refresh, RBAC, Profiles)"]
    Learning["learning (Courses, Topics, Lessons, Seed Pack)"]
    Algo["algorithm (Trace Generators, Snippet Store, Bounds Check)"]
    Exec["execution (Rate Limit, Job Dispatch, SSE/Poll)"]
    Practice["practice (Challenges, Hidden Tests, MCQs, Submissions)"]
    AI["ai (AiTutorProvider, Gemini, RAG, Quotas, Fallback)"]
    Analytics["analytics & gamification (Mastery, P2 XP/Badges)"]
    Gov["instructor & admin (CMS Facades, Role Governance, Audit Logs)"]

    Auth --> Core
    Learning --> Core
    Algo --> Core
    Exec --> Core
    Practice --> Core
    Practice --> Learning
    Practice --> Exec
    AI --> Core
    AI --> Learning
    Analytics --> Learning
    Analytics --> Practice
    Gov --> Auth
    Gov --> Learning
    Gov --> Practice
    Gov --> AI
    Gov --> Exec
```

---

## 4. AI Tutor & Resilience Architecture

```mermaid
flowchart TD
    Req["AI Tutor Request (mode, lessonId, code, error, prompt)"] --> Guard["Input Validation & Prompt-Injection Delimiters"]
    Guard --> Cache{"Redis Cache Hit (ai:cache:*)?"}
    Cache -- "Yes" --> LogCache["Log Usage (CACHE) & Return Grounded Answer"]
    Cache -- "No" --> Quota{"Configurable User & Global Daily Quotas OK?"}
    Quota -- "Exceeded" --> Fallback["FallbackAiTutorProvider (Cached/Curated Hints)"]
    Quota -- "Allowed" --> RAG["Retrieve Verified Markdown Chunks (PostgreSQL FTS)"]
    RAG --> Prompt["Build System + RAG + Non-Spoiler HINT Prompt"]
    Prompt --> Gemini["Call GeminiAiTutorProvider (Timeout + Bounded Retry)"]
    Gemini --> OK{"External Call Succeeded?"}
    OK -- "Yes" --> UpdateQuota["Increment Redis Quotas + Persist Usage Log (GEMINI)"]
    UpdateQuota --> SaveCache["Store Eligible Response in Redis Cache"]
    SaveCache --> ReturnLive["Return AI Response"]
    OK -- "No (429/5xx/Timeout)" --> LogErr["Log Degraded Event (FALLBACK)"]
    LogErr --> Fallback
    Fallback --> ReturnSafe["Return Deterministic Guidance (No 500 Crash)"]
```

---

## 5. Hardened Java Execution Sandbox & Harness Isolation

```mermaid
flowchart TB
    Submit["Backend Enqueues Execution Job (Redis)"] --> Worker["sandbox-worker Consumer Pool"]
    Worker --> TempDir["Create Ephemeral Host Workdir (/tmp/jobs/jobId)"]
    TempDir --> Launch["Launch Disposable Container (--user 10001, --network=none, --cap-drop=ALL, --security-opt=no-new-privileges, seccomp, --read-only, --tmpfs /work, --cpus=0.5, --memory=256m, --pids-limit=64)"]

    subgraph Container["Untrusted Container Boundary"]
        Compile["javac Java 21 (Compile Timeout <= 5s)"]
        Run["java Untrusted Runner (Wall-Clock Timeout <= 3s)"]
        Compile --> Run
    end

    Launch --> Compile
    Run -->|"Write Bounded Output / Result File (Separate from System.out)"| OutputChannel["Read-Only Captured Result Artifacts"]
    OutputChannel --> Grader["Trusted Evaluator in sandbox-worker (Outside Untrusted JVM)"]
    Grader -->|"Check Missing Result / System.exit / Assertion Match"| Verdict["Assign ACCEPTED / WRONG_ANSWER / TIMEOUT / RUNTIME_ERROR / SECURITY_VIOLATION"]
    Verdict --> Cleanup["Finally: docker rm -f + Delete Ephemeral Host Dir"]
    Cleanup --> Publish["Publish Status to Redis Pub/Sub & Persist Result"]
```

---

## 6. Redis Cache & Background Job Flow

```mermaid
sequenceDiagram
    participant Client as "React Client"
    participant API as "Spring Boot API"
    participant Redis as "Redis 7"
    participant Worker as "sandbox-worker"
    participant DB as "PostgreSQL 16"

    Client->>API: POST /api/v1/executions (or /challenges/{id}/submit)
    API->>Redis: Check rl:exec:{userId} rate limit
    API->>DB: Insert ExecutionJob(QUEUED)
    API->>Redis: LPUSH queue:sandbox:jobs {jobId}
    API-->>Client: 202 Accepted {jobId}
    Client->>API: GET /api/v1/executions/{jobId}/events (SSE)

    Worker->>Redis: BRPOP queue:sandbox:jobs
    Worker->>Redis: HSET exec:job:{jobId} status=RUNNING
    Worker->>Redis: PUBLISH exec:events:{jobId} RUNNING
    API-->>Client: SSE event: RUNNING

    Worker->>Worker: Run hardened Docker compile + execute + cleanup
    Worker->>DB: Update ExecutionJob + Submission verdict
    Worker->>Redis: HSET exec:job:{jobId} status=COMPLETED & PUBLISH
    API-->>Client: SSE event: COMPLETED (with public results only)
```

---

## 7. Production Deployment Architecture (Docker-Capable Linux VPS)

```mermaid
flowchart TB
    Internet["Public Internet (HTTPS :443)"] --> Caddy["Caddy / Nginx Reverse Proxy"]

    subgraph VPS["Docker-Capable Linux VPS"]
        subgraph WebNet["docker network: algoviz-edge"]
            Caddy
            Frontend["Static React Bundle"]
            Backend["Spring Boot 3 API Container (No Docker Socket)"]
        end

        subgraph DataNet["docker network: algoviz-internal (internal: true)"]
            Backend
            Postgres[("PostgreSQL 16 + Persistent Volume")]
            Redis[("Redis 7 + Persistent Volume")]
            Worker["sandbox-worker (Scoped Docker Socket Access)"]
        end

        subgraph SandboxNet["--network=none"]
            Ephemeral["Ephemeral JDK 21 Sandbox Containers"]
        end

        Backup["Cron pg_dump -> Off-Host Encrypted Backup"]
    end

    Caddy --> Frontend
    Caddy --> Backend
    Backend --> Postgres
    Backend --> Redis
    Worker --> Redis
    Worker --> Postgres
    Worker --> Ephemeral
    Postgres --> Backup
```
