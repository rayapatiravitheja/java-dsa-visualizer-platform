# AlgoViz Java — Detailed Module Specifications

**Document ID:** AVJ-DOC-12  
**Version:** 1.0  
**Date:** 2026-12-05  
**Project:** AlgoViz Java – AI-Powered Interactive Java Data Structures and Algorithms Learning Platform  
**Author:** Individual Capstone Developer  
**Status:** Approved & Implemented (Step 6 Baseline)  

---

## 1. Purpose & Modular Monolith Rules

This document specifies the internal structure, responsibilities, business logic, dependencies, permissions, error handling, and testing requirements for all **15 application modules** spanning the Spring Boot 3 backend (`com.algoviz.*`), the external `sandbox-worker`, and paired React 19 frontend feature modules.

### Binding Architectural Rules
1. **Strict Acyclic Package Boundaries:** Cross-module communication uses explicit Java `@Service` interfaces and immutable DTOs (`record` types) only—never direct repository or JPA entity access across module boundaries.
2. **Priority Alignment:** Every module carries its priority tier (`P0`, `P1`, `P2`) per [PROJECT_SCOPE.md](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/docs/PROJECT_SCOPE.md) and [SRS.md](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/docs/SRS.md).
3. **Standard Error Envelope (`core`):** All modules throw typed domain exceptions mapped centrally by `@RestControllerAdvice` into a uniform JSON error envelope (`code`, `message`, `timestamp`, `correlationId`, `fieldErrors`).

---

## 2. Module Specifications (1–15)

### Module 1: Authentication (`com.algoviz.auth` + `frontend/src/features/auth`) — `[P0]`
- **Mapped Requirements:** `FR-001`, `FR-002`, `FR-008`, `NFR-001`, `BR-001`
- **Responsibilities:** Student self-registration, credential verification, short-lived JWT access token issuance, Redis-backed refresh token rotation/revocation, logout, and password change.
- **Business Logic:**
  - Public registration strictly sets `role = STUDENT` regardless of client payload (`BR-001`).
  - Passwords hashed with BCrypt (cost >= 10) and validated for minimum length/complexity.
  - Refresh tokens are opaque random tokens stored in Redis (`auth:refresh:{tokenId}`) with user ID and expiry; refreshing rotates the token and deletes the prior token ID atomically.
  - Suspended/disabled accounts (`active = false`) fail login and refresh with `403`.
  - IP-based rate limit (`rl:auth:{ip}`) protects login/registration endpoints against brute-force attempts.
- **API Dependencies:** Consumes no internal business APIs; exposes `/api/v1/auth/register`, `/login`, `/refresh`, `/logout`, `/change-password`.
- **Database Dependencies:** Logical read/write access via `UserModuleService` (`users` table) and Redis (`auth:refresh:*`, `rl:auth:*`).
- **Permissions:** `register`, `login`, `refresh` are `PUBLIC`; `logout`, `change-password` require `AUTHENTICATED`.
- **Error Handling:** `400` validation errors, `401` invalid credentials / expired or reused refresh token, `403` account suspended, `409` duplicate email/username, `429` auth rate-limit exceeded.
- **Testing Requirements:** JUnit 5 unit tests (token rotation, BCrypt verification, role-forcing); Testcontainers integration tests (register -> login -> refresh reuse rejection -> logout -> suspended user blocked); Vitest auth guard/interceptor tests.

---

### Module 2: User Management (`com.algoviz.user` + `frontend/src/features/auth/profile`) — `[P0]`
- **Mapped Requirements:** `FR-008`, `FR-009`, `NFR-001`
- **Responsibilities:** Canonical user identity persistence, authenticated profile retrieval/updates, and internal user-lookup/role-update facade consumed by `auth` and `admin`.
- **Business Logic:**
  - Users can view and update only permitted fields (`displayName`, `bio`, `themePreference`, `dailyGoalMinutes`).
  - Role mutations (`STUDENT` <-> `INSTRUCTOR` / `ADMIN`) and activation flags are exposed only via internal service methods callable by `admin` (never self-service).
  - Never returns `passwordHash` in any DTO.
- **API Dependencies:** None externally; exposes `/api/v1/users/me` (`GET`, `PATCH`).
- **Database Dependencies:** Owns `users` entity/table (logical schema defined in Step 7).
- **Permissions:** `AUTHENTICATED` (strictly scoped to `principal.userId` to prevent IDOR).
- **Error Handling:** `400` invalid profile field constraints, `401` unauthenticated, `404` user not found.
- **Testing Requirements:** Unit tests for DTO sanitization (no `passwordHash` leakage); integration tests proving `PATCH /users/me` cannot escalate `role` or modify another user's profile.

---

### Module 3: Course Management (`com.algoviz.learning.course` + `frontend/src/features/learning`) — `[P0]`
- **Mapped Requirements:** `FR-003`, `FR-011`, `BR-006`
- **Responsibilities:** Course and Topic catalog management, ordering, publish/draft lifecycle, and course-level progress aggregation for students.
- **Business Logic:**
  - Courses contain ordered Topics; both support `DRAFT` and `PUBLISHED` status (`BR-006`).
  - Student endpoints filter strictly to `PUBLISHED` courses/topics; Instructors/Admins can view drafts.
  - Seed loader idempotently upserts Git-tracked starter courses/topics on startup (`FR-011`).
  - Redis read-through caching (`lms:course:*`) invalidated whenever a course or topic is created, updated, or published.
- **API Dependencies:** Queries `LessonService` for per-topic completion counts; exposes `/api/v1/courses` and `/api/v1/courses/{slug}`.
- **Database Dependencies:** Owns `courses`, `topics`; Redis cache (`lms:course:*`).
- **Permissions:** Read published courses: `AUTHENTICATED` (and optional public preview metadata); create/update/publish: `INSTRUCTOR`, `ADMIN` (via Module 14).
- **Error Handling:** `400` invalid slug/order, `403` role/draft restriction, `404` unknown course/topic, `409` duplicate slug.
- **Testing Requirements:** Unit tests for draft filtering and cache invalidation; Testcontainers tests verifying students never receive `DRAFT` courses and seed loader is idempotent across restarts.

---

### Module 4: Lesson Management (`com.algoviz.learning.lesson` + `frontend/src/features/learning`) — `[P0]`
- **Mapped Requirements:** `FR-003`, `FR-010`, `FR-011`, `BR-006`
- **Responsibilities:** Lesson content delivery (Markdown explanation, time/space complexity metadata, curated Java 21 reference snippet, linked algorithm/challenge IDs) and student lesson completion tracking.
- **Business Logic:**
  - Completing a lesson (`POST /lessons/{id}/complete`) is idempotent (preserves initial `completedAt` timestamp).
  - Stores verified RAG Markdown chunks indexed for full-text retrieval by Module 9 (`ai`).
  - Draft lessons return `404` to `STUDENT` callers (`BR-006`).
- **API Dependencies:** Consumes `CourseService` for parent topic validation; exposes `/api/v1/lessons/{slug}`, `/api/v1/lessons/{id}/complete`.
- **Database Dependencies:** Owns `lessons`, `lesson_completions`, `rag_knowledge_chunks`.
- **Permissions:** Read published lessons & mark completion: `AUTHENTICATED`; manage lessons: `INSTRUCTOR`, `ADMIN`.
- **Error Handling:** `404` missing or unpublished lesson, `409` duplicate lesson slug.
- **Testing Requirements:** Integration tests for idempotent completion, draft visibility blocking, and RAG chunk indexing on seed/publish.

---

### Module 5: Algorithm Visualization (`com.algoviz.algorithm` + `frontend/src/features/visualizer`) — `[P0` / `P1` / `P2]`
- **Mapped Requirements:** `FR-004` (`P0` Sorting), `FR-012` (`P0` Code Sync), `FR-013` (`P0` Controls/Custom Input), `FR-014` (`P0` Search), `FR-015` (`P1` Trees/Graphs), `FR-016` (`P2` AVL/Dijkstra), `BR-002`
- **Responsibilities:** Algorithm catalog, deterministic backend `TraceEvent` generation over curated Java 21 snippets, input bounds validation, `activeLine` integrity checks, and frontend `useTracePlayer` playback state machine + SVG/D3/Framer Motion renderers.
- **Business Logic:**
  - **Bubble Sort First:** Core `TraceStep` contract (`stepIndex`, `operationType`, `activeLine`, `stateSnapshot`, `variables`, `explanation`, `metrics`) validated end-to-end on Bubble Sort before scaling to Selection/Insertion/Merge/Quick Sort (`P0`), Linear/Binary Search (`P0`), BST/Heap/BFS/DFS (`P1`), and AVL/Dijkstra (`P2`).
  - Validates custom inputs (`1 <= n <= 30` for arrays, integer ranges, acyclic/connected rules where required, `BR-002`) and caps max emitted trace steps (e.g., `<= 1,000`) to protect memory/browser rendering.
  - Every `TraceGenerator` self-verifies `1 <= activeLine <= snippetLineCount` and terminates with a `DONE` event.
  - Deterministic traces are cached in Redis (`viz:trace:{algo}:{inputHash}`).
- **API Dependencies:** Linked optionally from `LessonService`; exposes `/api/v1/algorithms`, `/api/v1/algorithms/{slug}`, `/api/v1/algorithms/{slug}/trace`.
- **Database Dependencies:** Owns `algorithms` metadata (and/or registry backed by `algorithms` table) + Redis `viz:trace:*`.
- **Permissions:** `AUTHENTICATED` (and optional public demo read for landing showcase).
- **Error Handling:** `400` invalid/empty/oversized custom input (`BR-002`), `404` unknown algorithm, `422` trace step budget exceeded.
- **Testing Requirements:** JUnit 5 invariant tests per algorithm verifying sorted/found/traversal correctness, boundary inputs (`[x]`, duplicates, reverse-sorted), and `activeLine` bounds; Vitest tests for `useTracePlayer` (`play`, `pause`, `next`, `prev`, `seek`, `speed`).

---

### Module 6: Data Structures Laboratory (`com.algoviz.algorithm.dslab` + `frontend/src/features/visualizer/ds`) — `[P0` / `P1]`
- **Mapped Requirements:** `FR-014` (`P0` Stack, Queue, Singly Linked List), `FR-015` (`P1` BST, Binary Heap), `FR-016` (`P2` AVL Tree), `FR-012`, `FR-013`, `BR-002`
- **Responsibilities:** Interactive, operation-by-operation stateful lab for core Java data structures (`push`, `pop`, `enqueue`, `dequeue`, `insertAtHead`, `insertAtTail`, `deleteValue`, `insertNode`, `extractMin/Max`), emitting synchronized `TraceEvent` sequences across chained operations.
- **Business Logic:**
  - Maintains bounded structure state (e.g., max 15–20 nodes/elements) across sequential user operations (`initialState + operation + value`).
  - Emits pointer/reference transitions (`head`, `tail`, `next`, `left`, `right`, `parent`) synchronized line-by-line with canonical Java node/array implementations.
- **API Dependencies:** Reuses `TraceEvent` DTO contract from Module 5 (`algorithm`); exposes `/api/v1/ds-lab/{structure}/step` (or `/execute-op`).
- **Database Dependencies:** Reads reference Java definitions from `algorithms` / seed pack; stateless or session-scoped operation trace generation.
- **Permissions:** `AUTHENTICATED`.
- **Error Handling:** `400` invalid operation (e.g., `pop` on empty stack shown as educational underflow trace or `400` for malformed payload; capacity exceeded > max nodes).
- **Testing Requirements:** Unit tests for underflow, overflow, head/tail deletion, single-node edge cases, and BST/Heap structural invariants; Vitest tests for `LinearStructureRenderer` and `TreeRenderer`.

---

### Module 7: Java Code Editor (`frontend/src/features/sandbox` + `com.algoviz.execution` helper endpoints) — `[P0]`
- **Mapped Requirements:** `FR-005`, `FR-022`, `NFR-002`
- **Responsibilities:** Frontend Monaco Java 21 workspace providing starter code templates, syntax highlighting, editor persistence (local draft recovery), custom `stdin` input panel, compile/runtime error line annotations, and unified Run/Submit triggers.
- **Business Logic:**
  - Supports two modes: **Freeform Sandbox** (`Main` class + custom `stdin`) and **Challenge Mode** (starter `Solution` signature + sample tests).
  - Enforces client-side payload size guard (matching backend `BR-004` limit, e.g., `<= 64 KB`) before submitting.
  - Parses `javac` line-number errors from execution responses to highlight error lines directly in Monaco.
- **API Dependencies:** Calls Module 8 (`execution`) for freeform runs and Module 10 (`practice`) for challenge submissions; consumes Module 4 (`lesson`) / Module 10 starter snippets.
- **Database Dependencies:** Optional saved user code drafts (`code_drafts` or localStorage + backend draft save in Step 7).
- **Permissions:** `AUTHENTICATED` (`STUDENT`+); public landing demo disallowed from executing code anonymously to prevent sandbox abuse.
- **Error Handling:** Surfaces `400` payload too large, `429` rate-limit cooldown timer, and SSE reconnect -> polling fallback seamlessly.
- **Testing Requirements:** Vitest tests for Monaco error-marker mapping, starter code reset, and SSE/polling fallback state transitions.

---

### Module 8: Execution Service & Sandbox Worker (`com.algoviz.execution` + `sandbox-worker`) — `[P0]`
- **Mapped Requirements:** `FR-005`, `FR-017`, `FR-018`, `NFR-003`, `NFR-006`, `NFR-008`, `BR-004`
- **Responsibilities:** Backend job admission, Redis rate limiting, job lifecycle persistence, Redis queue dispatch, SSE/polling endpoints, and external `sandbox-worker` orchestration of hardened disposable Docker containers.
- **Business Logic:**
  - Enforces source length (`<= 64 KB`), `stdin` length (`<= 32 KB`), and per-user Redis sliding-window rate limits (`rl:exec:{userId}`).
  - Enqueues job in Redis (`queue:sandbox:jobs`); `sandbox-worker` runs bounded concurrency pool.
  - **Container Hardening (`NFR-003`):** Every job launches an ephemeral container with `--user 10001:10001`, `--network=none`, `--cap-drop=ALL`, `--security-opt=no-new-privileges:true`, `--security-opt=seccomp=<profile>`, `--read-only` + bounded `--tmpfs /work:rw,nosuid,nodev,size=32m`, `--cpus=0.5`, `--memory=256m --memory-swap=256m`, `--pids-limit=64`, compile timeout (`<= 5 s`), run timeout (`<= 3 s`), and `finally` forced `docker rm -f` + workspace deletion.
  - **Trusted Challenge Evaluator Isolation:** Untrusted student code runs in the container writing structured serialized outputs to an isolated result file/channel separate from `System.out`. The trusted evaluator in `sandbox-worker` (outside the untrusted JVM) grades verdicts; any `System.exit()`, reflection tampering, timeout, or missing result marker becomes `RUNTIME_ERROR` / `SECURITY_VIOLATION` / `TIMEOUT`.
- **API Dependencies:** Consumed by Module 7 (`Editor`) and Module 10 (`Practice`); exposes `/api/v1/executions` (`POST`), `/api/v1/executions/{jobId}` (`GET`), `/api/v1/executions/{jobId}/events` (`SSE`).
- **Database Dependencies:** Owns `execution_jobs`; Redis (`queue:sandbox:jobs`, `exec:job:*`, `exec:events:*`, `rl:exec:*`).
- **Permissions:** `AUTHENTICATED`; `GET /{jobId}` and `SSE` strictly verify `job.userId == principal.userId` (or `ADMIN`) to prevent IDOR.
- **Error Handling:** `400` oversized code/stdin, `403` viewing another user's job, `404` unknown job, `429` rate limit exceeded, `503` worker queue saturated.
- **Testing Requirements:** Testcontainers/Docker adversarial security tests (infinite loop `TIMEOUT`, fork bomb `pids-limit`, OOM, socket attempt, read-only rootfs write, privileged syscall, `System.exit(0)` in `Solution`, forged `stdout` pass strings) plus job-ownership `403` tests.

---

### Module 9: AI Tutor (`com.algoviz.ai` + `frontend/src/features/ai-tutor`) — `[P1` / `P2]`
- **Mapped Requirements:** `FR-006`, `FR-019`, `FR-020`, `FR-021` (`P2`), `NFR-005`, `BR-005`
- **Responsibilities:** Context-aware tutoring (`EXPLAIN_CODE`, `EXPLAIN_ALGORITHM`, `HINT`, `DEBUG_ERROR`, P2 `GENERATE_PRACTICE_QUESTION`), RAG retrieval, Gemini provider integration, configurable quotas, Redis caching, usage telemetry, and graceful fallback.
- **Business Logic:**
  - Sanitizes user prompts and separates system instructions from user-supplied code/queries (`HINT` explicitly enforces non-spoiler Socratic output).
  - Checks Redis response cache (`ai:cache:*`) before consuming quota (`BR-005`).
  - Checks configurable per-user & global daily quotas (`ai:quota:*`, configurable via Module 15 `admin`).
  - Retrieves top verified markdown chunks from `rag_knowledge_chunks` via PostgreSQL full-text search.
  - Invokes `AiTutorProvider` (`GeminiAiTutorProvider`, swapping cleanly to `FallbackAiTutorProvider` on quota exhaustion, `429`, timeout, or offline/test mode).
  - Logs every call in `ai_usage_logs` (`GEMINI` / `CACHE` / `FALLBACK`).
- **API Dependencies:** Consumes `LessonService` (context/RAG) and `PracticeService` (challenge metadata—never passing hidden test cases into prompts!); exposes `/api/v1/ai/tutor/ask`, `/api/v1/ai/tutor/quota`.
- **Database Dependencies:** Owns `ai_usage_logs`, `ai_quota_config`; reads `rag_knowledge_chunks`; Redis (`ai:cache:*`, `ai:quota:*`).
- **Permissions:** `AUTHENTICATED`; quota config changes restricted to `ADMIN`.
- **Error Handling:** `400` invalid mode/oversized prompt, `404` invalid lesson/challenge context; upstream Gemini errors or quota exhaustion gracefully return `FallbackAiTutorProvider` guidance (with `fallbackUsed = true` metadata) rather than `500`.
- **Testing Requirements:** Unit & integration tests with mock `AiTutorProvider` simulating `429`/timeout fallback, Redis cache hit skipping Gemini call, quota decrement/block, prompt-injection non-spoiler checks, and RAG retrieval relevance.

---

### Module 10: Coding Challenges (`com.algoviz.practice.challenge` + `frontend/src/features/practice`) — `[P0]`
- **Mapped Requirements:** `FR-017`, `FR-022`, `FR-007`, `BR-003`
- **Responsibilities:** Problem catalog, difficulty filtering (`EASY`, `MEDIUM`, `HARD`), starter `Solution` templates, public vs. hidden test-case separation, submission creation, grading verdict storage, and submission history.
- **Business Logic:**
  - Student problem detail API strips all `isHidden = true` test inputs and expected outputs (`BR-003`).
  - `POST /challenges/{slug}/submit` creates a `challenge_submissions` record (`PENDING`) and delegates execution + hidden test grading to Module 8 (`ExecutionService`).
  - Upon completion, updates submission verdict (`ACCEPTED`, `WRONG_ANSWER`, etc.) and notifies Module 12 (`Analytics`) / Module 13 (`Gamification`).
- **API Dependencies:** Consumes `LearningService` (topic link) and `ExecutionService` (sandbox grading); exposes `/api/v1/challenges`, `/api/v1/challenges/{slug}`, `/api/v1/challenges/{slug}/submit`, `/api/v1/challenges/{slug}/submissions`.
- **Database Dependencies:** Owns `coding_challenges`, `challenge_test_cases`, `challenge_submissions`.
- **Permissions:** Read published challenges & own submissions: `AUTHENTICATED`; manage challenges/hidden tests: `INSTRUCTOR`, `ADMIN`.
- **Error Handling:** `400` empty code/invalid difficulty filter, `403` viewing another user's submission, `404` unpublished or missing challenge.
- **Testing Requirements:** Integration tests proving hidden test inputs/outputs are never serialized to `STUDENT`, trusted harness rejection on `System.exit(0)`, and accurate pass counts.

---

### Module 11: Assessments (`com.algoviz.practice.assessment` + `frontend/src/features/practice/quiz`) — `[P1]`
- **Mapped Requirements:** `FR-023`, `FR-024`, `BR-006`
- **Responsibilities:** Topic-linked MCQ quizzes, quiz attempt delivery (stripping answer keys), automatic grading, explanation feedback, and attempt history.
- **Business Logic:**
  - `GET /assessments/{topicSlug}` returns questions & options **without** `correctOptionId` or `explanation` until submission.
  - `POST /assessments/{id}/submit` validates completeness, computes score percentage, persists `quiz_attempts`, returns per-question correctness + explanations, and triggers analytics update.
- **API Dependencies:** Consumes `LearningService` (topic linkage); exposes `/api/v1/assessments/{id}`, `/api/v1/assessments/{id}/submit`, `/api/v1/assessments/{id}/attempts`.
- **Database Dependencies:** Owns `quizzes`, `quiz_questions`, `quiz_attempts`.
- **Permissions:** Take published quizzes & view own attempts: `AUTHENTICATED`; author quizzes: `INSTRUCTOR`, `ADMIN`.
- **Error Handling:** `400` missing/invalid option IDs, `404` unpublished quiz, `403` accessing another student's attempt.
- **Testing Requirements:** Unit tests for deterministic scoring; integration tests verifying answer keys are withheld pre-submission and scores persist accurately.

---

### Module 12: Learning Analytics (`com.algoviz.analytics` + `frontend/src/features/analytics`) — `[P0` Core / `P1` Mastery / `P2` Recommendations]`
- **Mapped Requirements:** `FR-007` (`P0`), `FR-024` (`P1`), `FR-025` (`P2`)
- **Responsibilities:** Student dashboard progress summary (`P0`), topic-wise mastery percentages combining lessons + challenges + quizzes (`P1`), study timeline summaries, and optional weakest-topic recommendations (`P2`).
- **Business Logic:**
  - **P0 Summary:** Aggregates completed lessons count, solved challenges count, and recent activity feed.
  - **P1 Mastery Score:** Weighted formula per topic (e.g., `lessonsCompleted% * 0.3 + challengesSolved% * 0.4 + bestQuizScore% * 0.3`, gracefully re-weighted if a topic lacks quizzes/challenges).
  - **P2 Recommendations:** Ranks published topics with lowest mastery and incomplete prerequisites.
- **API Dependencies:** Reads read-only summary facades from `LearningService`, `ChallengeService`, and `AssessmentService`; exposes `/api/v1/analytics/me/summary`, `/api/v1/analytics/me/topics`.
- **Database Dependencies:** Read-optimized queries over completion/submission/attempt tables (or materialized summary view).
- **Permissions:** `AUTHENTICATED` (strictly scoped to `principal.userId`); cohort aggregates exposed via Module 14 (`Instructor`).
- **Error Handling:** Handles zero-activity new students cleanly (returns `0%` mastery, empty activity lists—never divide-by-zero).
- **Testing Requirements:** Unit tests for mastery weighting edge cases (0 quizzes, 0 lessons, 100% completion); integration tests verifying progress updates after lesson/challenge/quiz completion.

---

### Module 13: Gamification (`com.algoviz.gamification` + `frontend/src/features/analytics/gamification`) — `[P2` Buffer`]`
- **Mapped Requirements:** `FR-025` (`P2`)
- **Responsibilities:** XP ledger, achievement badge evaluation (e.g., *First Sort Visualized*, *5 Challenges Solved*, *7-Day Streak*), daily study streak tracking, and opt-in anonymized/display-name cohort leaderboard.
- **Business Logic:**
  - Implemented **only within Week-14 buffer capacity** after P0 and P1 are green.
  - Badge awards are idempotent (unique constraint on `(user_id, badge_code)` so re-completing a lesson never double-awards XP).
- **API Dependencies:** Subscribes to internal domain completion events (`LessonCompleted`, `ChallengeAccepted`, `QuizSubmitted`) without introducing reverse dependencies into P0 modules.
- **Database Dependencies:** Owns `user_gamification_stats`, `badges`, `user_badges`.
- **Permissions:** `AUTHENTICATED` (leaderboard opt-in toggle respected).
- **Error Handling:** Event listener failures logged and isolated so gamification errors never roll back core lesson/challenge persistence.
- **Testing Requirements:** Unit tests for streak rollover boundaries (UTC day transition) and idempotent badge grants.

---

### Module 14: Instructor Dashboard (`com.algoviz.instructor` + `frontend/src/features/instructor`) — `[P1]`
- **Mapped Requirements:** `FR-026`, `FR-008`, `BR-006`
- **Responsibilities:** Authoring facade for Courses, Topics, Lessons (including RAG Markdown notes), Coding Challenges (with public/hidden test cases), and MCQ Quizzes, plus aggregate cohort completion/pass-rate analytics.
- **Business Logic:**
  - Enforces publish validation (e.g., coding challenges require >= 1 public test and valid reference check before switching `DRAFT -> PUBLISHED`, `BR-006`).
  - Triggers Redis cache eviction (`lms:course:*`, `ai:cache:*`) on content updates.
  - Cohort analytics return aggregate counts/percentages only (no exposure of private student credentials).
- **API Dependencies:** Orchestrates write operations on `LearningService`, `ChallengeService`, `AssessmentService`, and read aggregates from `AnalyticsService`; exposes `/api/v1/instructor/**`.
- **Database Dependencies:** Delegates writes to owning domain services (no direct cross-module table writes).
- **Permissions:** `INSTRUCTOR`, `ADMIN` exclusively.
- **Error Handling:** `400` incomplete publish criteria, `403` student access blocked, `404` missing content, `409` slug collision.
- **Testing Requirements:** Integration tests covering full Instructor create -> draft (invisible to student) -> publish (visible to student) flow and `403` enforcement against `STUDENT` tokens.

---

### Module 15: Admin Dashboard (`com.algoviz.admin` + `frontend/src/features/admin`) — `[P1]`
- **Mapped Requirements:** `FR-027`, `FR-008`, `NFR-001`, `NFR-008`
- **Responsibilities:** Instructor account provisioning/role promotion, user activation/suspension, configurable AI/sandbox quota management, system health & telemetry inspection (API, PostgreSQL, Redis, `sandbox-worker`, AI fallback rates), and immutable audit logging.
- **Business Logic:**
  - Bootstrapped initial `ADMIN` account seeded from environment variables (never hardcoded password in Git).
  - Blocks admin self-demotion or suspending the last active `ADMIN` (`409 Conflict`).
  - Suspending a user immediately deletes their active Redis refresh tokens so sessions cannot be renewed.
  - Every role change, suspension, or quota adjustment appends an immutable `audit_logs` record (`actorId`, `action`, `targetType`, `targetId`, `detailsJson`, `createdAt`).
- **API Dependencies:** Delegates user updates to `UserService`, reads telemetry from `ExecutionService` & `AiTutorService`, updates Redis/DB quota configs; exposes `/api/v1/admin/**`.
- **Database Dependencies:** Owns `audit_logs`; updates `ai_quota_config` and user roles/status via `UserService`.
- **Permissions:** `ADMIN` exclusively.
- **Error Handling:** `403` non-admin access, `404` target user missing, `409` last-admin/self-demotion lockout.
- **Testing Requirements:** Integration tests verifying `INSTRUCTOR` promotion + audit log persistence, immediate refresh-token revocation on suspension, last-admin protection (`409`), and `403` rejection for `STUDENT`/`INSTRUCTOR` tokens.

---

## 3. Cross-Module Dependency Verification (Acyclic Graph)

```text
Layer 0 (Foundation):   core
Layer 1 (Identity/LMS): user, course, lesson, algorithm
Layer 2 (Services):     auth -> user
                        dslab -> algorithm
                        execution (plus external sandbox-worker)
Layer 3 (Applications): practice.challenge -> lesson, execution
                        practice.assessment -> lesson
                        ai -> lesson
Layer 4 (Aggregation):  analytics -> lesson, practice.*
                        gamification -> (event listener only; zero inbound refs from P0)
Layer 5 (Governance):   instructor -> course, lesson, practice.*, analytics
                        admin -> user, auth (token revoke), execution, ai
```

- **Cycle Check:** **0 circular dependencies.** Dependencies flow strictly upward from Layer 0 to Layer 5 (`gamification` listens passively via Spring application events so P0/P1 modules have zero compile-time dependency on P2).

---

## 4. Functional Requirement to Module Ownership Matrix

| Functional Requirement(s) | Primary Owning Module(s) | Priority |
| :--- | :--- | :---: |
| `FR-001`, `FR-002` | Module 1 (`auth`), Module 2 (`user`) | P0 |
| `FR-008` | Module 1 (`auth`), Module 2 (`user`), Modules 14–15 | P0 |
| `FR-009` | Module 2 (`user`) | P0 |
| `FR-003`, `FR-010`, `FR-011` | Module 3 (`course`), Module 4 (`lesson`) | P0 |
| `FR-004`, `FR-012`, `FR-013` | Module 5 (`algorithm`) | P0 |
| `FR-014` | Module 5 (`algorithm`), Module 6 (`dslab`) | P0 |
| `FR-015` | Module 5 (`algorithm`), Module 6 (`dslab`) | P1 |
| `FR-016` | Module 5 (`algorithm`), Module 6 (`dslab`) | P2 |
| `FR-005`, `FR-017`, `FR-018` | Module 7 (`editor`), Module 8 (`execution`), Module 10 (`challenge`) | P0 |
| `FR-022` | Module 10 (`challenge`), Module 7 (`editor`) | P0 |
| `FR-007` | Module 12 (`analytics`), Module 4 (`lesson`), Module 10 (`challenge`) | P0 |
| `FR-006`, `FR-019`, `FR-020` | Module 9 (`ai`) | P1 |
| `FR-021` | Module 9 (`ai`) | P2 |
| `FR-023` | Module 11 (`assessment`) | P1 |
| `FR-024` | Module 12 (`analytics`) | P1 |
| `FR-025` | Module 13 (`gamification`), Module 12 (`analytics`) | P2 |
| `FR-026` | Module 14 (`instructor`) | P1 |
| `FR-027` | Module 15 (`admin`) | P1 |
