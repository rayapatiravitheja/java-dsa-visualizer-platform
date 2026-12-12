# AlgoViz Java — Use Case Specifications

**Document ID:** AVJ-DOC-06  
**Version:** 1.0  
**Date:** 2026-12-05  
**Project:** AlgoViz Java – AI-Powered Interactive Java Data Structures and Algorithms Learning Platform  
**Author:** Individual Capstone Developer  
**Status:** Approved & Implemented (Step 3 Baseline)  

---

## 1. Purpose & Actors

This document details all system use cases derived from [SRS.md](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/docs/SRS.md) (`UC-01` through `UC-09`), establishing preconditions, postconditions, main success scenarios, alternate flows, and security/error exception flows.

### 1.1 System Actors

| Actor | Role Code | Description |
| :--- | :--- | :--- |
| **Visitor (Unauthenticated)** | `ANON` | Prospective learner browsing public landing pages, registering a `STUDENT` account, or authenticating. |
| **Student** | `STUDENT` | Primary learner browsing DSA lessons, running synchronized visualizations, executing Java 21 programs, solving challenges/MCQs, consulting the AI Tutor, and tracking progress. |
| **Instructor** | `INSTRUCTOR` | Educator managing courses, topics, lessons, coding challenges, test cases, and MCQs, and inspecting cohort learning outcomes. |
| **Administrator** | `ADMIN` | Platform operator provisioning/promoting Instructors, managing users, configuring AI/sandbox quotas, and monitoring health/audit logs. |
| **Java Sandbox Worker** *(System Actor)* | `SYSTEM_SANDBOX` | External worker executing untrusted Java 21 code in hardened, disposable Docker containers and grading challenges in an isolated trust boundary. |
| **Gemini AI Service** *(External Actor)* | `EXT_GEMINI` | External LLM API invoked strictly server-side behind `AiTutorProvider` with caching, quotas, and deterministic fallback. |

---

## 2. Detailed Use Case Specifications

### UC-01: Register, Login & Manage Session (`P0`)
- **Mapped Requirements:** `FR-001`, `FR-002`, `FR-008`, `FR-009`, `NFR-001`, `BR-001`
- **Primary Actor:** Visitor / Student / Instructor / Admin
- **Preconditions:** System is running; database and Redis are healthy.
- **Postconditions:** User account exists with BCrypt-hashed password (`STUDENT` for public signup) and valid JWT access + Redis-backed refresh token session is established (or revoked on logout).
- **Main Success Flow (Registration & Login):**
  1. Visitor submits registration form (`email`, `username`, `displayName`, `password`).
  2. System validates field formats, password strength, and uniqueness; ignores/rejects any client-supplied role field (`BR-001`).
  3. System hashes password with BCrypt, persists user with role `STUDENT`, and returns `201 Created`.
  4. User submits credentials on login screen; system verifies BCrypt hash, generates short-lived JWT access token and opaque Redis-stored refresh token, and redirects to role dashboard.
- **Alternate Flows:**
  - **A1 (Token Refresh):** Client sends active refresh token -> system validates in Redis, rotates refresh token (invalidating old token), and issues new access + refresh tokens.
  - **A2 (Profile Update):** Authenticated user views/updates permitted profile fields (`displayName`, `bio`, preferences) without changing assigned role.
- **Exception Flows:**
  - **E1 (Duplicate Email/Username):** Returns `409 Conflict` with structured JSON error envelope.
  - **E2 (Invalid Credentials / Suspended Account):** Returns `401 Unauthorized` or `403 Forbidden` without leaking whether email or password failed.
  - **E3 (Unauthorized Role Route):** Calling an `INSTRUCTOR` or `ADMIN` endpoint with a `STUDENT` token returns `403 Forbidden`.

---

### UC-02: Browse DSA Curriculum & Track Lesson Completion (`P0`)
- **Mapped Requirements:** `FR-003`, `FR-007`, `FR-010`, `FR-011`, `BR-006`
- **Primary Actor:** Student
- **Preconditions:** Student is authenticated; Git-seeded or instructor-published courses/topics/lessons exist.
- **Postconditions:** Lesson content is rendered and completion record (if triggered) is persisted in PostgreSQL.
- **Main Success Flow:**
  1. Student opens the Student Dashboard or Course Catalog.
  2. System fetches published courses (`BR-006`) and topic hierarchies with the student's completion percentages.
  3. Student selects a topic and opens a lesson.
  4. System renders Markdown explanations, time/space complexity notes, and read-only/starter Java 21 reference code, plus quick-launch links to the Algorithm Visualizer and Practice Challenges.
  5. Student clicks **Mark Lesson Complete**; backend upserts completion timestamp and updates dashboard progress counters.
- **Alternate Flows:**
  - **A1 (Revisit Completed Lesson):** Lesson displays completed badge; clicking mark-complete is idempotent.
- **Exception Flows:**
  - **E1 (Unpublished or Missing Lesson):** System returns `404 Not Found` (students cannot view draft lessons).

---

### UC-03: Run Synchronized Algorithm Visualization (`P0` / `P1` / `P2`)
- **Mapped Requirements:** `FR-004` (P0 Sorting), `FR-012` (P0 Code Sync), `FR-013` (P0 Controls/Custom Input), `FR-014` (P0 Search/Linear DS), `FR-015` (P1 Trees/Graphs), `FR-016` (P2 AVL/Dijkstra), `BR-002`
- **Primary Actor:** Student
- **Preconditions:** Student is authenticated and opens a supported algorithm visualizer (validated first on **Bubble Sort**).
- **Postconditions:** Deterministic `TraceEvent` sequence is rendered step-by-step synchronized with Java code lines and live variable watch state.
- **Main Success Flow:**
  1. Student selects an algorithm (e.g., Bubble Sort, Binary Search, Stack, BST, BFS) or accepts default sample input.
  2. Optionally, student enters custom data input (e.g., `[5, 1, 4, 2]`, search key, or graph edges).
  3. Frontend requests `TraceEvent` sequence from backend `algorithm` service.
  4. Backend validates input constraints (`BR-002`, e.g., `1 <= n <= 30`), executes deterministic Java trace generator over the curated reference snippet, verifies `activeLine` bounds, and returns ordered `TraceStep[]` + reference Java snippet + complexity metadata.
  5. Visualization Engine initializes playback state at step `0` and displays the rendered structure alongside Monaco highlighting `activeLine` and live variables.
  6. Student controls execution via **Play**, **Pause**, **Next Step**, **Previous Step**, **Timeline Seek**, and **Speed (`0.25x`–`4x`)** controls.
- **Alternate Flows:**
  - **A1 (P1/P2 Structure Selection):** Trees (`BST`, `Heap`, optional `AVL`) and Graphs (`BFS`, `DFS`, optional `Dijkstra`) render through the same playback controller using `TreeRenderer` / `GraphRenderer` plugins.
- **Exception Flows:**
  - **E1 (Invalid/Oversized Custom Input):** Empty array, non-integer value, or `n > 30` triggers `400 Bad Request` with inline validation guidance.

---

### UC-04: Execute Custom Java 21 Program in Isolated Sandbox (`P0`)
- **Mapped Requirements:** `FR-005`, `FR-018`, `NFR-003`, `NFR-006`, `BR-004`
- **Primary Actor:** Student
- **Secondary Actor:** Java Sandbox Worker (`SYSTEM_SANDBOX`)
- **Preconditions:** Student is authenticated and within Redis execution rate limits.
- **Postconditions:** Execution job reaches terminal state (`COMPLETED`, `COMPILE_ERROR`, `RUNTIME_ERROR`, `TIMEOUT`, `SECURITY_VIOLATION`); all containers and temp files are removed.
- **Main Success Flow:**
  1. Student writes/edits a Java 21 `Main` class in Monaco and optionally enters `stdin`.
  2. Student clicks **Run Code**; frontend submits payload to backend `execution` API.
  3. Backend validates source length (`BR-004`), enforces per-user Redis rate limit, persists `ExecutionJob(QUEUED)`, enqueues job ID in Redis, and returns `jobId`.
  4. Frontend subscribes via SSE (or polls) for job status.
  5. `sandbox-worker` pops job, creates ephemeral workspace, and spawns a disposable Docker container (`--user nonroot`, `--network=none`, `--cap-drop=ALL`, `--security-opt=no-new-privileges`, seccomp, `--read-only` + bounded `tmpfs`, CPU/memory/PID limits).
  6. Worker runs `javac` (compile timeout) then `java Main` (runtime timeout) against bounded `stdin`, capturing capped `stdout`/`stderr`.
  7. Worker destroys container and temp workspace in `finally`, publishes result to Redis/DB, and UI renders output, exit code, and execution time.
- **Exception Flows:**
  - **E1 (Rate Limit Exceeded):** Backend rejects submission with `429 Too Many Requests` and retry-after guidance.
  - **E2 (Compile Error):** Returns `COMPILE_ERROR` with `javac` diagnostics; execution phase skipped.
  - **E3 (Infinite Loop / Fork Bomb / OOM / Network Attempt):** Container hits wall-clock timeout, `--pids-limit`, `--memory`, or `--network=none` block; worker force-kills container, cleans up workspace, and returns `TIMEOUT` or `RUNTIME_ERROR`.

---

### UC-05: Solve & Submit Coding Challenge (`P0`)
- **Mapped Requirements:** `FR-017`, `FR-022`, `FR-007`, `NFR-003`, `BR-003`, `BR-004`
- **Primary Actor:** Student
- **Secondary Actor:** Java Sandbox Worker (`SYSTEM_SANDBOX`)
- **Preconditions:** Student is authenticated and viewing a published coding challenge.
- **Postconditions:** Submission record and per-test-case pass/fail summary (without hidden input/output exposure) are saved; student progress updates if accepted.
- **Main Success Flow:**
  1. Student opens a challenge from the filtered problem catalog; backend returns problem statement, starter `Solution` signature, and **public sample test cases only** (`BR-003`).
  2. Student implements `Solution` in Monaco and optionally tests against public samples.
  3. Student clicks **Submit**; backend creates submission + execution job and queues it with public + hidden test suite metadata.
  4. `sandbox-worker` compiles student code in an isolated container and runs each test case inside the untrusted execution boundary while keeping the **trusted challenge evaluator outside the untrusted JVM's exit/stdout trust boundary** (preventing `System.exit(0)`, reflection, or forged `stdout` tokens from faking `PASS`).
  5. Worker records verdicts (`ACCEPTED`, `WRONG_ANSWER`, `COMPILE_ERROR`, `RUNTIME_ERROR`, `TIMEOUT`, `SECURITY_VIOLATION`) and aggregate pass count (e.g., `4/5 passed`), revealing details only for public tests.
  6. Backend updates submission status and student solved-problem progress.
- **Exception Flows:**
  - **E1 (Student Code Calls `System.exit(0)` or Spoofs Verdict Output):** External trusted grader detects missing/corrupted trusted boundary outcome and marks the test `RUNTIME_ERROR` / `SECURITY_VIOLATION`—never `ACCEPTED`.
  - **E2 (Hidden Test Failure):** Response returns `WRONG_ANSWER` and failing hidden test count without leaking hidden input/expected output (`BR-003`).

---

### UC-06: Consult Context-Aware AI Tutor (`P1` / `P2`)
- **Mapped Requirements:** `FR-006`, `FR-019`, `FR-020`, `FR-021` (P2), `NFR-005`, `BR-005`
- **Primary Actor:** Student
- **Secondary Actor:** Gemini AI Service (`EXT_GEMINI`)
- **Preconditions:** Student is authenticated inside a lesson, visualizer, or coding challenge.
- **Postconditions:** Pedagogical response (live Gemini, Redis cache hit, or deterministic fallback) is returned and AI usage telemetry is logged.
- **Main Success Flow:**
  1. Student selects an AI Tutor mode (`EXPLAIN_CODE`, `EXPLAIN_ALGORITHM`, `HINT`, or `DEBUG_ERROR`) and submits a prompt (auto-enriched with active lesson/code/error/step context).
  2. Backend validates input length/sanitization and checks Redis response cache (`BR-005`) for cacheable algorithm/lesson queries.
  3. On cache miss, backend checks configurable per-user and global daily quotas in Redis.
  4. Backend RAG retriever fetches relevant verified markdown chunks from the curriculum store.
  5. `AiTutorProvider` calls `GeminiAiTutorProvider` with strict system instructions (including non-spoiler rules for `HINT`).
  6. Backend stores usage telemetry, caches eligible responses in Redis, and streams/returns formatted explanation to UI.
- **Alternate Flows:**
  - **A1 (Redis Cache Hit):** Cached grounded response returns immediately (`< 200 ms` target) without consuming external Gemini quota.
  - **A2 (P2 Question Generation):** Subject to Week-14 buffer, `GENERATE_PRACTICE_QUESTION` produces supplemental topic review prompts.
- **Exception Flows:**
  - **E1 (Quota Exhausted, `429`, or Gemini Unavailable):** Backend invokes deterministic `FallbackAiTutorProvider` returning cached lesson summaries or curated troubleshooting hints + transparent fallback notice (never an unhandled `500`).
  - **E2 (Prompt Injection Attempt in `HINT` Mode):** System prompt isolation keeps response focused on Socratic hints rather than full solution code.

---

### UC-07: Complete Topic MCQ Assessment & View Analytics (`P1` / `P2`)
- **Mapped Requirements:** `FR-023`, `FR-024`, `FR-025` (P2), `FR-007`
- **Primary Actor:** Student
- **Preconditions:** Student is authenticated and topic contains published MCQs.
- **Postconditions:** Quiz attempt and score are persisted; topic mastery analytics (and P2 XP/badges/streaks if enabled) recalculate.
- **Main Success Flow:**
  1. Student starts a topic MCQ assessment; backend returns randomized/ordered questions without answer keys.
  2. Student selects answers and submits quiz.
  3. Backend grades answers against stored keys, saves attempt, and returns score, correct choices, and per-question explanations.
  4. Student opens Analytics view to inspect topic-wise mastery percentages combining lessons, coding challenges, and MCQ performance.
- **Alternate Flows:**
  - **A1 (P2 Gamification & Recommendations):** If Week-14 P2 buffer is implemented, system awards XP/badges/streak increments and surfaces weakest-topic recommendations.
- **Exception Flows:**
  - **E1 (Duplicate Submission / Incomplete Payload):** Validated with `400 Bad Request` or idempotent handling.

---

### UC-08: Instructor Content & Assessment Management (`P1`)
- **Mapped Requirements:** `FR-026`, `FR-008`, `NFR-001`, `BR-006`
- **Primary Actor:** Instructor
- **Preconditions:** User has `INSTRUCTOR` (or `ADMIN`) role.
- **Postconditions:** Course/lesson/challenge/MCQ changes are persisted and published updates become visible to Students.
- **Main Success Flow:**
  1. Instructor opens Instructor Dashboard.
  2. Instructor creates or edits a Course, Topic, Lesson (Markdown + reference Java 21 snippet), Coding Challenge (starter code + public/hidden test cases), or MCQ question set.
  3. Content defaults to `DRAFT` until Instructor explicitly toggles `PUBLISHED` (`BR-006`).
  4. Instructor reviews aggregate cohort progress, lesson completion rates, challenge pass ratios, and quiz averages.
- **Exception Flows:**
  - **E1 (Student Attempts Instructor Action):** Returns `403 Forbidden`.
  - **E2 (Invalid Challenge Configuration):** Challenge cannot publish without at least one public and one executable test case (`400 Bad Request`).

---

### UC-09: Administrator User, Quota & System Governance (`P1`)
- **Mapped Requirements:** `FR-027`, `FR-008`, `NFR-001`, `NFR-008`
- **Primary Actor:** Administrator
- **Preconditions:** User holds `ADMIN` role (bootstrapped via secure environment configuration).
- **Postconditions:** User roles/statuses or configurable AI/sandbox quota settings are updated and logged in the audit trail.
- **Main Success Flow:**
  1. Admin opens Admin Dashboard.
  2. Admin inspects system health (API, PostgreSQL, Redis, `sandbox-worker`), sandbox queue/timeout metrics, and AI quota/cache/fallback statistics.
  3. Admin promotes an existing user to `INSTRUCTOR` (or creates/suspends/reactivates accounts).
  4. Admin adjusts configurable AI daily user/global quotas or sandbox rate limits.
  5. System persists changes and writes an immutable audit log entry (`actorId`, `action`, `targetId`, `timestamp`).
- **Exception Flows:**
  - **E1 (Non-Admin Access):** Returns `403 Forbidden`.
  - **E2 (Admin Self-Demotion / Last-Admin Lockout):** Blocked with `409 Conflict` to preserve platform governance.

---

## 3. Use Case to Requirements Cross-Reference

| Use Case | Priority | Functional Requirements | Non-Functional & Business Rules |
| :--- | :---: | :--- | :--- |
| **UC-01** | P0 | `FR-001`, `FR-002`, `FR-008`, `FR-009` | `NFR-001`, `NFR-004`, `BR-001` |
| **UC-02** | P0 | `FR-003`, `FR-007`, `FR-010`, `FR-011` | `NFR-002`, `BR-006` |
| **UC-03** | P0/P1/P2 | `FR-004`, `FR-012`, `FR-013`, `FR-014`, `FR-015`, `FR-016` | `NFR-002`, `NFR-006`, `BR-002` |
| **UC-04** | P0 | `FR-005`, `FR-018` | `NFR-003`, `NFR-006`, `NFR-008`, `BR-004` |
| **UC-05** | P0 | `FR-017`, `FR-022`, `FR-007` | `NFR-003`, `NFR-006`, `BR-003`, `BR-004` |
| **UC-06** | P1/P2 | `FR-006`, `FR-019`, `FR-020`, `FR-021` | `NFR-005`, `NFR-006`, `NFR-008`, `BR-005` |
| **UC-07** | P1/P2 | `FR-023`, `FR-024`, `FR-025`, `FR-007` | `NFR-002`, `NFR-007` |
| **UC-08** | P1 | `FR-026`, `FR-008` | `NFR-001`, `NFR-007`, `BR-006` |
| **UC-09** | P1 | `FR-027`, `FR-008` | `NFR-001`, `NFR-008` |
