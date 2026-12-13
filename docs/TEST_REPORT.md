# AlgoViz Java — Master Test Report

**Document ID:** AVJ-DOC-17  
**Version:** 1.1  
**Date:** 2026-12-13  
**Project:** AlgoViz Java – AI-Powered Interactive Java Data Structures and Algorithms Learning Platform  
**Author:** Individual Capstone Developer  
**Status:** Category-Wise Expansion & Step 17 Verification Updated  

---

## 1. Executive Summary

Current verification runs establish functional behavior, 14-category / 209-algorithm expansion (`30` live interactive trace generators + `179` reference-only modules), OpenAPI 3.0.3 contract parity, multi-role RBAC/IDOR security, adversarial sandbox isolation, and automated workflows across all three application modules (`backend/`, `sandbox-worker/`, and `frontend/`):

| Test Suite | Command / Runner | Scope | Result |
| :--- | :--- | :--- | :--- |
| **Backend Static Analysis & JUnit 5 Suite** | `backend/mvnw -B spotless:check checkstyle:check test` | 29 test classes (Services, WebMvc controllers, 30 algorithm trace generators & 209-entry catalog, OpenAPI parity, RBAC/IDOR, 25-user benchmark) | **108 / 108 passed** (0 Checkstyle violations, Spotless clean) |
| **Sandbox Worker Static Analysis & Pen-Tests** | `sandbox-worker/mvnw -B spotless:check checkstyle:check test` | 6 test classes (Docker args, Seccomp allowlist, Real-JVM harness & adversarial attacks, Output caps, Worker loop, Redis password URI) | **15 / 15 passed** (0 Checkstyle violations, Spotless clean) |
| **Frontend Static Checks, Build & Vitest** | `npm run format:check && npm run lint && npm run typecheck && npm test && npm run build` | Prettier, ESLint, TypeScript `tsc -b`, 12 Vitest suites (`jsdom`), Vite production bundle | **37 / 37 passed** (12/12 files; 2,280 Vite modules built) |
| **Frontend Playwright Chromium E2E** | `npm run test:e2e` | Real headless Chromium against production `vite preview` server (`http://127.0.0.1:4173`) | **2 / 2 workflows passed** (22.2 s; API mocked at network boundary via `page.route`) |
| **Live Docker Compose Migration & API Smoke** | `docker compose up -d --build` + `psql` + Nginx/Backend REST checks | Live upgrade of PostgreSQL 16 (`V1 -> V2__expand_algorithm_categories.sql`), Redis 7, Spring Boot backend, and Nginx frontend | **Passed** (`V2` applied `0.077s`, `209` rows / `14` categories / `30` live traces, `422` reference trace guard) |
| **Backend Testcontainers Suite (`@Tag("integration")`)** | `backend/mvnw -B verify` | `DatabaseRedisFlywayIntegrationTest` (Testcontainers ephemeral lifecycle) | **Not re-run standalone** *(superseded by live Docker Compose `postgres` + `redis` + Flyway `V2` verification above)* |

---

## 2. Backend Module Test Matrix (`backend/`)

All `29` Surefire test classes (`108` test methods) passed with zero failures, errors, or skips:

| Test Class | Cases | Covered Scope | Source Link |
| :--- | :---: | :--- | :--- |
| `AdminServiceTest` | 5 | Instructor provisioning, role audit logs, last-admin/self-demotion `409`, refresh token revocation | [AdminServiceTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/test/java/com/algoviz/admin/service/AdminServiceTest.java) |
| `AdminControllerTest` | 2 | `STUDENT`/`INSTRUCTOR` `403` rejection, `ADMIN` user/quota/telemetry/audit endpoints | [AdminControllerTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/test/java/com/algoviz/admin/web/AdminControllerTest.java) |
| `AiTutorServiceTest` | 11 | Prompt sanitization, non-spoiler `HINT` code redaction, Redis cache precedence, global/user quota fallback, hidden-test exclusion | [AiTutorServiceTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/test/java/com/algoviz/ai/service/AiTutorServiceTest.java) |
| `GeminiAiTutorProviderTest` | 5 | `MockRestServiceServer` JSON extract, `<untrusted_student_input>` tags, `429` cooldown circuit breaker & recovery, `AiHttpConfig` timeouts | [GeminiAiTutorProviderTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/test/java/com/algoviz/ai/service/GeminiAiTutorProviderTest.java) |
| `AiTutorControllerTest` | 3 | Auth `401`, prompt `@Size` `400` validation, `/ask` and `/quota` contracts | [AiTutorControllerTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/test/java/com/algoviz/ai/web/AiTutorControllerTest.java) |
| `AlgorithmCatalogAndServiceTest` | 5 | Validates 209-entry 14-category `catalog.json` loading, helper-method completeness for reference entries, category filtering & legacy alias expansion, `422 TRACE_NOT_SUPPORTED` for reference-only entries, `404` unknown slug, and idempotent upsert | [AlgorithmCatalogAndServiceTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/test/java/com/algoviz/algorithm/service/AlgorithmCatalogAndServiceTest.java) |
| `AlgorithmServiceTest` | 3 | Category alias normalization, catalog fallback & persistence listing behavior | [AlgorithmServiceTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/test/java/com/algoviz/algorithm/service/AlgorithmServiceTest.java) |
| `AlgorithmTraceEngineTest` | 14 | All 30 algorithm trace generators (`activeLine` bounds `[1, maxLine]`, final `DONE` step, `BR-002` bounds, Cat 1 & Cat 2 pointers/sorting/window/negative-offset/NOT_FOUND/Moore `-1` majority guards, Cat 8 DP bounds, Cat 12 Sieve, DS Lab ops, AVL rotations, Dijkstra weights, immutable snapshot copies) | [AlgorithmTraceEngineTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/test/java/com/algoviz/algorithm/trace/AlgorithmTraceEngineTest.java) |
| `AlgorithmControllerTest` | 4 | Catalog, detail, trace, `422 TRACE_NOT_SUPPORTED` WebMvc check, and DS Lab REST endpoints | [AlgorithmControllerTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/test/java/com/algoviz/algorithm/web/AlgorithmControllerTest.java) |
| `AnalyticsServiceTest` | 4 | Zero-activity safety, mastery weighting across lessons/challenges/quizzes, quiz activity merge, weakest-topic recommendations | [AnalyticsServiceTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/test/java/com/algoviz/analytics/service/AnalyticsServiceTest.java) |
| `AnalyticsControllerTest` | 1 | Summary, topic mastery, and recommendation endpoints | [AnalyticsControllerTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/test/java/com/algoviz/analytics/web/AnalyticsControllerTest.java) |
| `AuthServiceTest` | 4 | Register `STUDENT` role lock, BCrypt hashing, refresh rotation & Redis revocation | [AuthServiceTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/test/java/com/algoviz/auth/service/AuthServiceTest.java) |
| `AuthControllerTest` | 3 | Register/login validation, cookie/token envelopes, password change revocation | [AuthControllerTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/test/java/com/algoviz/auth/web/AuthControllerTest.java) |
| `HealthControllerTest` | 2 | `/api/v1/health` status check | [HealthControllerTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/test/java/com/algoviz/core/web/HealthControllerTest.java) |
| `ExecutionResultPollerTest` | 1 | Redis sandbox result queue consumer | [ExecutionResultPollerTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/test/java/com/algoviz/execution/service/ExecutionResultPollerTest.java) |
| `ExecutionServiceTest` | 4 | Freeform enqueue, Redis rate limit `429`, non-owner `403`, idempotent result application | [ExecutionServiceTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/test/java/com/algoviz/execution/service/ExecutionServiceTest.java) |
| `GamificationSeedRunnerTest` | 1 | Idempotent seeding of 8 achievement badge definitions | [GamificationSeedRunnerTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/test/java/com/algoviz/gamification/seed/GamificationSeedRunnerTest.java) |
| `GamificationServiceTest` | 6 | UTC midnight streak rollover, missed-day reset, idempotent badge grants, listener isolation, opt-in leaderboard privacy | [GamificationServiceTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/test/java/com/algoviz/gamification/service/GamificationServiceTest.java) |
| `GamificationControllerTest` | 1 | `/me` and `/leaderboard` endpoints | [GamificationControllerTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/test/java/com/algoviz/gamification/web/GamificationControllerTest.java) |
| `InstructorServiceTest` | 3 | Draft-to-publish lifecycle & Redis `ai:cache:*` eviction | [InstructorServiceTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/test/java/com/algoviz/instructor/service/InstructorServiceTest.java) |
| `InstructorControllerTest` | 2 | `403` for `STUDENT`, full course/topic/lesson/challenge/quiz authoring routes | [InstructorControllerTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/test/java/com/algoviz/instructor/web/InstructorControllerTest.java) |
| `CurriculumSeedRunnerTest` | 1 | Loads 17 RAG markdown documents, seeded courses/lessons/challenges/quizzes | [CurriculumSeedRunnerTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/test/java/com/algoviz/learning/seed/CurriculumSeedRunnerTest.java) |
| `LearningServiceTest` | 7 | Draft exclusion, idempotent completion, course cache eviction, publish-only RAG chunk indexing, paragraph splitting, canonical slug alias lookup | [LearningServiceTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/test/java/com/algoviz/learning/service/LearningServiceTest.java) |
| `PracticeServiceTest` | 8 | Hidden test stripping, publish sample requirement, quiz scoring/validation, topic-slug quiz fallback, verdict sync | [PracticeServiceTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/test/java/com/algoviz/practice/service/PracticeServiceTest.java) |
| `ChallengeAndAssessmentControllerTest` | 1 | Assessment pre-submit withholding of `correctOptionId` and `explanationMarkdown` | [ChallengeAndAssessmentControllerTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/test/java/com/algoviz/practice/web/ChallengeAndAssessmentControllerTest.java) |
| `OpenApiContractParityTest` | 2 | Validates all `>= 50` `/api/v1/*` paths/methods and expanded `AlgorithmCategory` enum values in `docs/API_SPECIFICATION.yaml` map cleanly to runtime definitions | [OpenApiContractParityTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/test/java/com/algoviz/qa/OpenApiContractParityTest.java) |
| `SecurityRbacAndIdorWebTest` | 3 | Cross-user execution/SSE IDOR `403`, unauthenticated `401` JSON envelope, `429` rate limit, `400` slug check | [SecurityRbacAndIdorWebTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/test/java/com/algoviz/qa/SecurityRbacAndIdorWebTest.java) |
| `Step17EmpiricalBenchmarkTest` | 1 | 25-concurrent-user HTTP/trace benchmark suite | [Step17EmpiricalBenchmarkTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/test/java/com/algoviz/qa/Step17EmpiricalBenchmarkTest.java) |
| `UserControllerTest` | 1 | Profile retrieval and update endpoint | [UserControllerTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/test/java/com/algoviz/user/web/UserControllerTest.java) |

---

## 3. Sandbox Worker Test Matrix (`sandbox-worker/`)

All `6` Surefire classes (`15` tests) passed with `0` failures and `0` Checkstyle violations:

- [DockerCommandBuilderTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/sandbox-worker/src/test/java/com/algoviz/sandbox/DockerCommandBuilderTest.java) (`2/2`): Verifies `--rm`, `--user 10001:10001`, `--network=none`, `--cap-drop=ALL`, `--security-opt=no-new-privileges:true`, `--security-opt=seccomp=/app/seccomp-jvm21.json`, `--read-only`, `nosuid,nodev` tmpfs mounts, and memory/timeout ceiling clamping.
- [DockerProcessRunnerTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/sandbox-worker/src/test/java/com/algoviz/sandbox/DockerProcessRunnerTest.java) (`1/1`): Verifies flooded stdout caps at `maxOutputBytes` with `[output truncated]` suffix.
- [HarnessSecurityAndEvaluatorTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/sandbox-worker/src/test/java/com/algoviz/sandbox/HarnessSecurityAndEvaluatorTest.java) (`6/6`): Compiles and runs real Java 21 `Solution` + `_AlgoVizRunner` child JVM processes defending against `System.exit(0)`, stdout verdict forging, `FileDescriptor.out` direct writes + reflection nonce probing, filesystem write + loopback socket attempts, infinite loops (`TIMEOUT`), and `NullPointerException` (`RUNTIME_ERROR`).
- [SandboxJobProcessorTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/sandbox-worker/src/test/java/com/algoviz/sandbox/SandboxJobProcessorTest.java) (`3/3`): Verifies freeform, compile error, `SIGSYS` seccomp, exit `137` OOM, exit `143` timeout, forged nonce detection, and shell `RC=$?` compile-timeout preservation.
- [SandboxWorkerPropertiesTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/sandbox-worker/src/test/java/com/algoviz/sandbox/SandboxWorkerPropertiesTest.java) (`2/2`): Environment property bounds (`10000 ms` compile timeout default) & authenticated `RedisURI` construction with `REDIS_PASSWORD`.
- [SeccompProfileTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/sandbox-worker/src/test/java/com/algoviz/sandbox/SeccompProfileTest.java) (`1/1`): Validates `SCMP_ACT_ERRNO` default-deny, conditional `clone` namespace masking (`0x7e020000`), required `fork`/`vfork`/timer syscalls, and blocks `ptrace`, `mount`, `umount2`, `kexec_load`, `init_module`, `finit_module`, `bpf`, `unshare`, `setns`, `pivot_root`, `chroot`, socket syscalls, `userfaultfd`, `perf_event_open`, `open_by_handle_at`, `keyctl`, `add_key`, `request_key`, and `reboot`.

---

## 4. Frontend Unit & Playwright E2E Coverage (`frontend/`)

- **Vitest (`12` files / `37` tests passed in `16.18 s`):** Covers shared UI primitives, API client refresh/error handling, Auth & RBAC guards (including refresh token cleanup on password change), Dashboard/Learning, Visualization playback (`useTracePlayer`, all 4 SVG/bar renderers, 14-category `AlgorithmCatalogBrowser` filtering, dynamic scalar/array inputs, Reference-Only view & `Try in Java Sandbox` `Main.java` wrapping/pre-fill, `/visualizer` directory reset), Java Sandbox & AI Tutor Drawer (`HINT`, `GENERATE_PRACTICE_QUESTION`, `CACHE`, `FALLBACK`), Challenge/Assessment/Analytics pages, Instructor Studio, and Admin Console (including quota form preservation during user/audit filtering).
- **Playwright Chromium E2E ([algoviz-e2e.spec.ts](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/frontend/e2e/algoviz-e2e.spec.ts), `2` comprehensive workflows passed in `22.2 s` against `vite preview` build):**
  1. Landing API health badge -> dark theme toggle -> login -> lesson completion -> Bubble Sort Visualizer custom array (`5,1,4,2`) -> `DONE` step -> `BR-002` validation alert -> Dijkstra graph switch + `graph-svg` render check -> Sandbox Java run (`COMPLETED` + stdout `<pre>` `42`) -> AI Tutor Drawer (`Practice Q (P2)` + `Fallback Mode`).
  2. Two Sum challenge with hidden test (`3,3|6`) verified absent from DOM + `3/3` submit -> MCQ Assessment (`100%`) -> Analytics earned badge (`First Byte Mastered`) + `/settings/profile` link -> `STUDENT` blocked from `/admin` and `/instructor` (`Insufficient Permissions`) -> Admin quota update & audit logs -> Instructor publish toggle -> `390x844` mobile layout overflow check (`scrollWidth <= clientWidth`).

---

## 5. Live Docker Verification & Remaining Manual Checks

- **Live Docker Compose Migration & REST Verification (2026-12-13):** Docker Desktop (`29.6.2`) built and started all 5 containers (`algoviz-postgres`, `algoviz-redis`, `algoviz-sandbox-worker`, `algoviz-backend`, `algoviz-frontend`), migrated PostgreSQL 16 cleanly from Flyway `V1` to `V2` (`expand algorithm categories`, `0.077s`), and verified via `psql` + live `http://localhost:5173/api/v1/*` requests: `209` seeded algorithms across all `14` categories (`30` `trace_supported=true`, `179` reference-only), `fibonacci-dp` (`9` steps), `kadane-algorithm` (`14` steps), `sieve-of-eratosthenes` (`13` steps), and `422` `TRACE_NOT_SUPPORTED` for `kmp-pattern-matching`.
- **Interactive Chrome DevTools Inspection (`/visualizer`):** `chrome_devtools` MCP `list_pages` timed out awaiting manual approval of Chrome's `"Allow remote debugging?"` prompt, so interactive DevTools verification on the live stack remains pending user permission in Chrome (covered under mocked network routes by Playwright E2E above).
