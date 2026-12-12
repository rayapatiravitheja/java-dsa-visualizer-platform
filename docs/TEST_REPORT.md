# AlgoViz Java — Master Test Report

**Document ID:** AVJ-DOC-17  
**Version:** 1.0  
**Date:** 2026-12-10  
**Project:** AlgoViz Java – AI-Powered Interactive Java Data Structures and Algorithms Learning Platform  
**Author:** Individual Capstone Developer  
**Status:** Step 17 Verification Updated  

---

## 1. Executive Summary

Step 17 verified functional behavior, OpenAPI 3.0.3 contract parity, multi-role RBAC/IDOR security, adversarial sandbox isolation, and browser workflows across all three application modules (`backend/`, `sandbox-worker/`, and `frontend/`):

| Test Suite | Command / Runner | Scope | Result |
| :--- | :--- | :--- | :--- |
| **Backend Static Analysis & JUnit 5 Suite** | `backend/mvnw -B spotless:check checkstyle:check test` | 27 test classes (Services, WebMvc controllers, Algorithm traces, OpenAPI parity, RBAC/IDOR, 25-user benchmark) | **92 / 92 passed** (0 Checkstyle violations, Spotless clean) |
| **Sandbox Worker Static Analysis & Pen-Tests** | `sandbox-worker/mvnw -B spotless:check checkstyle:check test` | 6 test classes (Docker args, Seccomp allowlist, Real-JVM harness & adversarial attacks, Output caps, Worker loop, Redis password URI) | **15 / 15 passed** (0 Checkstyle violations, Spotless clean) |
| **Frontend Static Checks, Build & Vitest** | `npm run format:check && npm run lint && npm run typecheck && npm test && npm run build` | Prettier, ESLint, TypeScript `tsc -b`, 12 Vitest suites (`jsdom`), Vite production bundle | **32 / 32 passed** (12/12 files; 2,278 Vite modules built) |
| **Frontend Playwright Chromium E2E** | `npm run test:e2e` | Real headless Chromium (`chromium-1254`) against production `vite preview` server (`http://127.0.0.1:4173`) | **2 / 2 workflows passed** (13.1 s; API mocked at network boundary via `page.route`) |
| **Backend Testcontainers Suite (`@Tag("integration")`)** | `backend/mvnw -B verify` | `DatabaseRedisFlywayIntegrationTest` (live PostgreSQL 16 + Redis 7 + Flyway `V1`) | **Not run on build host** *(Docker Desktop daemon offline; excluded by Surefire `<excludedGroups>integration</excludedGroups>` — scheduled for Linux VPS smoke run in Step 18)* |

---

## 2. Backend Module Test Matrix (`backend/`)

All `27` Surefire test classes (`92` test methods) passed with zero failures, errors, or skips:

| Test Class | Cases | Covered Scope | Source Link |
| :--- | :---: | :--- | :--- |
| `AdminServiceTest` | 5 | Instructor provisioning, role audit logs, last-admin/self-demotion `409`, refresh token revocation | [AdminServiceTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/test/java/com/algoviz/admin/service/AdminServiceTest.java) |
| `AdminControllerTest` | 2 | `STUDENT`/`INSTRUCTOR` `403` rejection, `ADMIN` user/quota/telemetry/audit endpoints | [AdminControllerTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/test/java/com/algoviz/admin/web/AdminControllerTest.java) |
| `AiTutorServiceTest` | 11 | Prompt sanitization, non-spoiler `HINT` code redaction, Redis cache precedence, global/user quota fallback, hidden-test exclusion | [AiTutorServiceTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/test/java/com/algoviz/ai/service/AiTutorServiceTest.java) |
| `GeminiAiTutorProviderTest` | 5 | `MockRestServiceServer` JSON extract, `<untrusted_student_input>` tags, `429` cooldown circuit breaker & recovery, `AiHttpConfig` timeouts | [GeminiAiTutorProviderTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/test/java/com/algoviz/ai/service/GeminiAiTutorProviderTest.java) |
| `AiTutorControllerTest` | 3 | Auth `401`, prompt `@Size` `400` validation, `/ask` and `/quota` contracts | [AiTutorControllerTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/test/java/com/algoviz/ai/web/AiTutorControllerTest.java) |
| `AlgorithmTraceEngineTest` | 9 | All 16 algorithm trace generators (`activeLine` bounds `[1, maxLine]`, final `DONE` step, `BR-002` bounds, DS Lab ops, AVL rotations, Dijkstra weights, immutable snapshot copies) | [AlgorithmTraceEngineTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/test/java/com/algoviz/algorithm/trace/AlgorithmTraceEngineTest.java) |
| `AlgorithmControllerTest` | 2 | Catalog, detail, trace, and DS Lab REST endpoints | [AlgorithmControllerTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/test/java/com/algoviz/algorithm/web/AlgorithmControllerTest.java) |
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
| `OpenApiContractParityTest` | 1 | Validates all `>= 50` `/api/v1/*` paths and HTTP methods in `docs/API_SPECIFICATION.yaml` map to active `@RestController` handlers | [OpenApiContractParityTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/test/java/com/algoviz/qa/OpenApiContractParityTest.java) |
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

- **Vitest (`12` files / `32` tests passed in `33.75 s`):** Covers shared UI primitives, API client refresh/error handling, Auth & RBAC guards (including refresh token cleanup on password change), Dashboard/Learning, Visualization playback (`useTracePlayer` & all 4 SVG/bar renderers), Java Sandbox & AI Tutor Drawer (`HINT`, `GENERATE_PRACTICE_QUESTION`, `CACHE`, `FALLBACK`), Challenge/Assessment/Analytics pages, Instructor Studio, and Admin Console (including quota form preservation during user/audit filtering).
- **Playwright Chromium E2E ([algoviz-e2e.spec.ts](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/frontend/e2e/algoviz-e2e.spec.ts), `2` comprehensive workflows passed in `13.1 s` against `vite preview` build):**
  1. Landing API health badge -> dark theme toggle -> login -> lesson completion -> Bubble Sort Visualizer custom array (`5,1,4,2`) -> `DONE` step -> `BR-002` validation alert -> Dijkstra graph switch + `graph-svg` render check -> Sandbox Java run (`COMPLETED` + stdout `<pre>` `42`) -> AI Tutor Drawer (`Practice Q (P2)` + `Fallback Mode`).
  2. Two Sum challenge with hidden test (`3,3|6`) verified absent from DOM + `3/3` submit -> MCQ Assessment (`100%`) -> Analytics earned badge (`First Byte Mastered`) + `/settings/profile` link -> `STUDENT` blocked from `/admin` and `/instructor` (`Insufficient Permissions`) -> Admin quota update & audit logs -> Instructor publish toggle -> `390x844` mobile layout overflow check (`scrollWidth <= clientWidth`).

---

## 5. Known Verification Environment Gaps (For Live VPS Deployment)

- **Docker Engine / Testcontainers Offline on Windows Build Host:** Local `docker info` reports the Linux Engine named pipe is unavailable (`//./pipe/dockerDesktopLinuxEngine`), so [DatabaseRedisFlywayIntegrationTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/test/java/com/algoviz/integration/DatabaseRedisFlywayIntegrationTest.java) and live container spawns (`--network=none` / `--read-only` / seccomp enforcement inside a Docker daemon) must be verified via `./scripts/smoke-test.sh` and `./mvnw -B verify` on the Docker-enabled Linux VPS in Step 18.
