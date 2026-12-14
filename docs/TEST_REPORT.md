# AlgoViz Java — Master Test Report

**Document ID:** AVJ-DOC-17  
**Version:** 1.3  
**Date:** 2026-12-14  
**Project:** AlgoViz Java – AI-Powered Interactive Java Data Structures and Algorithms Learning Platform  
**Author:** Individual Capstone Developer  
**Status:** Interactive Public Showcase & Platform Upgrade Verified Across All Modules, Docker Stack & Chrome  

---

## 1. Executive Summary

Current verification runs establish functional behavior across the **14-category / 209-algorithm catalog (`39` live interactive trace generators + `170` reference-only modules)**, **3 progression courses (`8` topics, `21` lessons, `11` challenges, `8` quizzes)**, **212 RAG knowledge documents**, OpenAPI 3.0.3 contract parity, multi-role RBAC/IDOR security, route-split frontend production bundles, and live containerized Java 21 sandbox execution across all three modules (`backend/`, `sandbox-worker/`, and `frontend/`):

| Test Suite | Command / Runner | Scope | Result |
| :--- | :--- | :--- | :--- |
| **Backend Static Analysis & JUnit 5 Suite** | `backend/mvnw -B spotless:check checkstyle:check test` | 30 test classes (Services, WebMvc controllers, Public showcase & allowlisted trace preview, 39 algorithm trace generators & 209-entry catalog, 3-course curriculum + 212 RAG docs, OpenAPI parity, RBAC/IDOR, 25-user benchmark) | **123 / 123 passed** (0 Checkstyle violations, Spotless clean) |
| **Sandbox Worker Static Analysis & Pen-Tests** | `sandbox-worker/mvnw -B spotless:check checkstyle:check test` | 7 test classes (Docker args, Seccomp allowlist, Real-JVM harness & adversarial attacks, All 9 expansion challenge harness tests, Output caps, Worker loop, Redis password URI) | **16 / 16 passed** (0 Checkstyle violations, Spotless clean) |
| **Frontend Static Checks, Build & Vitest** | `npm run format:check && npm run lint && npm run typecheck && npm test && npm run build` | Prettier, ESLint, TypeScript `tsc -b`, 15 Vitest suites (`jsdom`), route-split Vite production bundle | **66 / 66 passed** (15/15 files; 2,288 Vite modules, 420.31 kB entry + lazy `AboutPage` & protected chunks) |
| **Frontend Playwright Chromium E2E** | `npm run test:e2e` | Real headless Chromium against production `vite preview` server (`http://127.0.0.1:4173`) | **2 / 2 workflows passed** (24.8 s; API mocked at network boundary via `page.route`) |
| **Live Docker Compose, Sandbox & Chrome E2E** | `docker compose up -d --build` + `psql` + live REST & Chrome DevTools | Live PostgreSQL 16 + Redis 7 + Spring Boot (`209` algs, `39` live traces, `212` RAG slugs, `/api/v1/public/showcase` + `403`/`401` guards) + `algoviz-sandbox-worker` + Chrome UI (`/`, `/about`, `/visualizer`) | **Passed** (`0` JS console errors, `0` failed network responses `>= 400`, freeform `COMPLETED` + `ACCEPTED` 3/3 & 4/4) |
| **Backend Testcontainers Suite (`@Tag("integration")`)** | `backend/mvnw -B verify` | `DatabaseRedisFlywayIntegrationTest` (Testcontainers ephemeral lifecycle) | **Not re-run standalone** *(superseded by live Docker Compose `postgres` + `redis` + Flyway `V2` verification above)* |

---

## 2. Backend Module Test Matrix (`backend/`)

All `30` Surefire test classes (`123` test methods) passed with zero failures, errors, or skips:

| Test Class | Cases | Covered Scope | Source Link |
| :--- | :---: | :--- | :--- |
| `AdminServiceTest` | 5 | Instructor provisioning, role audit logs, last-admin/self-demotion `409`, refresh token revocation | [AdminServiceTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/test/java/com/algoviz/admin/service/AdminServiceTest.java) |
| `AdminControllerTest` | 2 | `STUDENT`/`INSTRUCTOR` `403` rejection, `ADMIN` user/quota/telemetry/audit endpoints | [AdminControllerTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/test/java/com/algoviz/admin/web/AdminControllerTest.java) |
| `AiTutorServiceTest` | 11 | Prompt sanitization, non-spoiler `HINT` code redaction, Redis cache precedence, global/user quota fallback, hidden-test exclusion | [AiTutorServiceTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/test/java/com/algoviz/ai/service/AiTutorServiceTest.java) |
| `GeminiAiTutorProviderTest` | 5 | `MockRestServiceServer` JSON extract, `<untrusted_student_input>` tags, `429` cooldown circuit breaker & recovery, `AiHttpConfig` timeouts | [GeminiAiTutorProviderTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/test/java/com/algoviz/ai/service/GeminiAiTutorProviderTest.java) |
| `AiTutorControllerTest` | 3 | Auth `401`, prompt `@Size` `400` validation, `/ask` and `/quota` contracts | [AiTutorControllerTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/test/java/com/algoviz/ai/web/AiTutorControllerTest.java) |
| `AlgorithmCatalogAndServiceTest` | 5 | Validates 209-entry 14-category `catalog.json` loading, helper-method completeness, `tim-sort` `422 TRACE_NOT_SUPPORTED` / `aho-corasick` detail, category filters & alias expansion, `404`, and idempotent upsert | [AlgorithmCatalogAndServiceTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/test/java/com/algoviz/algorithm/service/AlgorithmCatalogAndServiceTest.java) |
| `AlgorithmServiceTest` | 6 | Category alias normalization, catalog fallback, 3-arg `TraceRequest` compatibility, cache key differentiation across `textInput`/`patternInput`/`valuesInput`, and Bean Validation bounds | [AlgorithmServiceTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/test/java/com/algoviz/algorithm/service/AlgorithmServiceTest.java) |
| `AlgorithmTraceEngineTest` | 19 | All 39 algorithm trace generators (`activeLine` bounds `[1, maxLine]`, final `DONE` step, `BR-002`, Cat 1/2/3/8/10/12 generators, Rabin-Karp spurious hit & worst-case bounds, Z-Algorithm `$` guard, Knapsack/LCS/Edit Distance grids, N-Queens/Subsets/Permutations backtracking, DS Lab ops, AVL, Dijkstra, immutable snapshot copies) | [AlgorithmTraceEngineTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/test/java/com/algoviz/algorithm/trace/AlgorithmTraceEngineTest.java) |
| `AlgorithmControllerTest` | 4 | Catalog, detail, trace, `422 TRACE_NOT_SUPPORTED` WebMvc check (`tim-sort`), and DS Lab REST endpoints | [AlgorithmControllerTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/test/java/com/algoviz/algorithm/web/AlgorithmControllerTest.java) |
| `AnalyticsServiceTest` | 4 | Zero-activity safety, mastery weighting across lessons/challenges/quizzes, quiz activity merge, weakest-topic recommendations | [AnalyticsServiceTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/test/java/com/algoviz/analytics/service/AnalyticsServiceTest.java) |
| `AnalyticsControllerTest` | 1 | Summary, topic mastery, and recommendation endpoints | [AnalyticsControllerTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/test/java/com/algoviz/analytics/web/AnalyticsControllerTest.java) |
| `AuthServiceTest` | 4 | Register `STUDENT` role lock, BCrypt hashing, refresh rotation & Redis revocation | [AuthServiceTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/test/java/com/algoviz/auth/service/AuthServiceTest.java) |
| `AuthControllerTest` | 3 | Register/login validation, cookie/token envelopes, password change revocation | [AuthControllerTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/test/java/com/algoviz/auth/web/AuthControllerTest.java) |
| `PublicShowcaseControllerTest` | 6 | Unauthenticated `GET /api/v1/public/showcase` (200, `Cache-Control: max-age=60, public`, zero PII), allowlisted `POST /api/v1/public/trace-preview` across Bubble Sort, KMP, 0/1 Knapsack, and N-Queens (`200`), non-allowlisted `403 PREVIEW_NOT_ALLOWED`, validation `400`, generator `400 INVALID_INPUT`, and `401` method enforcement | [PublicShowcaseControllerTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/test/java/com/algoviz/core/web/PublicShowcaseControllerTest.java) |
| `HealthControllerTest` | 2 | `/api/v1/health` status check | [HealthControllerTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/test/java/com/algoviz/core/web/HealthControllerTest.java) |
| `ExecutionResultPollerTest` | 1 | Redis sandbox result queue consumer | [ExecutionResultPollerTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/test/java/com/algoviz/execution/service/ExecutionResultPollerTest.java) |
| `ExecutionServiceTest` | 4 | Freeform enqueue, Redis rate limit `429`, non-owner `403`, idempotent result application | [ExecutionServiceTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/test/java/com/algoviz/execution/service/ExecutionServiceTest.java) |
| `GamificationSeedRunnerTest` | 1 | Idempotent seeding of 8 achievement badge definitions | [GamificationSeedRunnerTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/test/java/com/algoviz/gamification/seed/GamificationSeedRunnerTest.java) |
| `GamificationServiceTest` | 6 | UTC midnight streak rollover, missed-day reset, idempotent badge grants, listener isolation, opt-in leaderboard privacy | [GamificationServiceTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/test/java/com/algoviz/gamification/service/GamificationServiceTest.java) |
| `GamificationControllerTest` | 1 | `/me` and `/leaderboard` endpoints | [GamificationControllerTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/test/java/com/algoviz/gamification/web/GamificationControllerTest.java) |
| `InstructorServiceTest` | 3 | Draft-to-publish lifecycle & Redis `ai:cache:*` eviction | [InstructorServiceTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/test/java/com/algoviz/instructor/service/InstructorServiceTest.java) |
| `InstructorControllerTest` | 2 | `403` for `STUDENT`, full course/topic/lesson/challenge/quiz authoring routes | [InstructorControllerTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/test/java/com/algoviz/instructor/web/InstructorControllerTest.java) |
| `CurriculumSeedRunnerTest` | 1 | Loads 3 courses, 8 topics, 21 lessons across all 14 categories, 11 challenges, 8 quizzes, and 212 standalone RAG docs covering all 209 catalog slugs | [CurriculumSeedRunnerTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/test/java/com/algoviz/learning/seed/CurriculumSeedRunnerTest.java) |
| `LearningServiceTest` | 8 | Draft exclusion, idempotent completion, null-safe public course listing, course cache eviction, publish-only RAG chunk indexing, paragraph splitting, canonical slug alias lookup | [LearningServiceTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/test/java/com/algoviz/learning/service/LearningServiceTest.java) |
| `PracticeServiceTest` | 8 | Hidden test stripping, publish sample requirement, quiz scoring/validation, topic-slug quiz fallback, verdict sync | [PracticeServiceTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/test/java/com/algoviz/practice/service/PracticeServiceTest.java) |
| `ChallengeAndAssessmentControllerTest` | 1 | Assessment pre-submit withholding of `correctOptionId` and `explanationMarkdown` | [ChallengeAndAssessmentControllerTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/test/java/com/algoviz/practice/web/ChallengeAndAssessmentControllerTest.java) |
| `OpenApiContractParityTest` | 2 | Validates all `>= 50` `/api/v1/*` paths/methods, expanded `AlgorithmCategory` enum values, and `TraceRequest` schema fields in `docs/API_SPECIFICATION.yaml` | [OpenApiContractParityTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/test/java/com/algoviz/qa/OpenApiContractParityTest.java) |
| `SecurityRbacAndIdorWebTest` | 3 | Cross-user execution/SSE IDOR `403`, unauthenticated `401` JSON envelope, `429` rate limit, `400` slug check | [SecurityRbacAndIdorWebTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/test/java/com/algoviz/qa/SecurityRbacAndIdorWebTest.java) |
| `Step17EmpiricalBenchmarkTest` | 1 | 25-concurrent-user HTTP/trace benchmark suite covering all 39 generators | [Step17EmpiricalBenchmarkTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/test/java/com/algoviz/qa/Step17EmpiricalBenchmarkTest.java) |
| `UserControllerTest` | 1 | Profile retrieval and update endpoint | [UserControllerTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/test/java/com/algoviz/user/web/UserControllerTest.java) |

---

## 3. Sandbox Worker Test Matrix (`sandbox-worker/`)

All `7` Surefire classes (`16` tests) passed with `0` failures and `0` Checkstyle violations:

- [DockerCommandBuilderTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/sandbox-worker/src/test/java/com/algoviz/sandbox/DockerCommandBuilderTest.java) (`2/2`): Verifies `--rm`, `--user 10001:10001`, `--network=none`, `--cap-drop=ALL`, `--security-opt=no-new-privileges:true`, `--security-opt=seccomp=/app/seccomp-jvm21.json`, `--read-only`, `nosuid,nodev` tmpfs mounts, and memory/timeout ceiling clamping.
- [DockerProcessRunnerTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/sandbox-worker/src/test/java/com/algoviz/sandbox/DockerProcessRunnerTest.java) (`1/1`): Verifies flooded stdout caps at `maxOutputBytes` with `[output truncated]` suffix.
- [HarnessSecurityAndEvaluatorTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/sandbox-worker/src/test/java/com/algoviz/sandbox/HarnessSecurityAndEvaluatorTest.java) (`6/6`): Compiles and runs real Java 21 `Solution` + `_AlgoVizRunner` child JVM processes defending against `System.exit(0)`, stdout verdict forging, `FileDescriptor.out` direct writes + reflection nonce probing, filesystem write + loopback socket attempts, infinite loops (`TIMEOUT`), and `NullPointerException` (`RUNTIME_ERROR`).
- [SeededChallengeHarnessCompatibilityTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/sandbox-worker/src/test/java/com/algoviz/sandbox/SeededChallengeHarnessCompatibilityTest.java) (`1/1`): Compiles and grades Java 21 solutions for all 9 expansion coding challenges (`36` public & hidden test cases) through `JavaChallengeHarnessGenerator` and `TrustedChallengeEvaluator`.
- [SandboxJobProcessorTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/sandbox-worker/src/test/java/com/algoviz/sandbox/SandboxJobProcessorTest.java) (`3/3`): Verifies freeform, compile error, `SIGSYS` seccomp, exit `137` OOM, exit `143` timeout, forged nonce detection, and shell `RC=$?` compile-timeout preservation.
- [SandboxWorkerPropertiesTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/sandbox-worker/src/test/java/com/algoviz/sandbox/SandboxWorkerPropertiesTest.java) (`2/2`): Environment property bounds (`10000 ms` compile timeout default) & authenticated `RedisURI` construction with `REDIS_PASSWORD`.
- [SeccompProfileTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/sandbox-worker/src/test/java/com/algoviz/sandbox/SeccompProfileTest.java) (`1/1`): Validates `SCMP_ACT_ERRNO` default-deny, conditional `clone` namespace masking (`0x7e020000`), required `fork`/`vfork`/timer syscalls, and system call denylist.

---

## 4. Frontend Unit & Playwright E2E Coverage (`frontend/`)

- **Vitest (`15` files / `66` tests passed in `22.78 s`):** Covers shared UI primitives, API client refresh/error handling, Auth & RBAC guards + query/hash deep-link preservation & open-redirect rejection, `PublicNavbar` (live health & auth-aware bar), `LandingPage` + 4-paradigm `PublicTracePlayground` (including strict numeric input checks, per-tab async isolation, offline fallback) + 14-category explorer (`All / Live Trace Only / Reference Only`, complexity/stability badges), `AboutPage` 4-stage pipeline + 5 sandbox threat simulator scenarios, Dashboard/Learning, Visualization playback (`useTracePlayer`, all 7 renderers), Java Sandbox & AI Tutor Drawer, Challenge/Assessment/Analytics pages, Instructor Studio, Admin Console, and `React.lazy` `<Suspense>` route resolution (`AboutPage` + protected routes).
- **Playwright Chromium E2E ([algoviz-e2e.spec.ts](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/frontend/e2e/algoviz-e2e.spec.ts), `2` comprehensive workflows passed in `24.8 s` against `vite preview` build):**
  1. Landing `/` playground tab switching + live trace preview + 14-category explorer + `/about` pipeline & threat simulator -> login -> lesson completion -> Bubble Sort Visualizer custom array (`5,1,4,2`) -> `DONE` step -> `BR-002` validation -> Dijkstra graph switch -> KMP `StringPatternRenderer` & N-Queens `BacktrackingBoardRenderer` -> Reference-Only `tim-sort` -> Sandbox Java run (`COMPLETED` + stdout `<pre>` `42`) -> AI Tutor Drawer (`Practice Q (P2)` + `Fallback Mode`).
  2. Two Sum challenge hidden-test isolation + `3/3` submit -> MCQ Assessment (`100%`) -> Analytics earned badge -> `STUDENT` blocked from `/admin` and `/instructor` -> Admin quota update & audit logs -> Instructor publish toggle -> `390x844` mobile layout overflow check (`scrollWidth <= clientWidth`).

---

## 5. Live Docker Verification & Chrome Interactive Audit

- **Live Public Showcase & Stack Verification (`2026-12-14`):**
  - Unauthenticated `GET /api/v1/public/showcase`: `200 OK` returning `209` algorithms, `39` live traces, `14` categories, `3` courses, `21` lessons, `11` challenges, and `212` RAG slugs.
  - Unauthenticated `POST /api/v1/public/trace-preview`: `200 OK` for allowlisted slugs (`kmp-pattern-matching` `51` steps, `n-queens` `122` steps), `403` for non-allowlisted `tim-sort`, and `401` preserved on `/api/v1/algorithms`.
  - Live containerized Docker sandbox (`algoviz-java-runtime:21`, `--network=none`): previously verified end-to-end freeform `Main.java` (`COMPLETED` in `7,956 ms`), `two-sum-java` (`ACCEPTED 3/3` in `7,862 ms`), and `kmp-first-occurrence-java` (`ACCEPTED 4/4` in `7,808 ms`).
- **Interactive Chrome Audit (`/` & `/about` via Chrome DevTools on `2026-12-14`):**
  - Verified logged-out `/`: `API: UP`, Dark/Light theme toggle, live telemetry, all 4 `PublicTracePlayground` tabs + `POST /api/v1/public/trace-preview` (`KMP` `43` steps, `N-Queens 5` `122` steps with `Next`/`Play`/`Reset`), and 14-category directory filters (`Sorting (11)` -> `Live Trace Only` -> search `Quick`).
  - Verified `/about`: all 4 architecture pipeline stages, all 5 sandbox threat scenarios, and all 3 seeded progression courses.
  - Verified post-login auth-aware `PublicNavbar` quick launch bar (`Dashboard`, `Visualizer`, `Sandbox`, `Courses`) and `Open Full Visualizer` deep-link (`/visualizer/bubble-sort`).
  - Audited Chrome DevTools console & network across 39 requests: **0 JS console errors/warnings** and **0 failed network responses (`status >= 400`)**.
