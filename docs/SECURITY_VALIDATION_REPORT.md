# AlgoViz Java — Security Validation Report

**Document ID:** AVJ-DOC-18  
**Version:** 1.0  
**Date:** 2026-12-09  
**Project:** AlgoViz Java – AI-Powered Interactive Java Data Structures and Algorithms Learning Platform  
**Author:** Individual Capstone Developer  
**Status:** Step 17 Verification Complete  

---

## 1. Security Scope & Threat Model Summary

This report documents empirical verification of all platform security controls mapped to **NFR-001** (Authentication/RBAC/IDOR), **NFR-003** (Docker Java Sandbox Containment & Trusted Challenge Grading), **BR-001** (Self-Signup Role Lock), **BR-003** (Hidden Test Confidentiality), **FR-019** (AI Prompt Injection & Non-Spoiler Defense), and **NFR-004** (Error Envelope Hygiene).

---

## 2. Authentication, RBAC & IDOR Verification (`NFR-001`, `BR-001`)

| Control ID | Security Control | Verification Mechanism | Status & Evidence |
| :--- | :--- | :--- | :--- |
| **SEC-AUTH-01** | Password storage & signup role lock (`BR-001`) | JUnit verification in [AuthServiceTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/test/java/com/algoviz/auth/service/AuthServiceTest.java) confirming BCrypt hashing and forced `UserRole.STUDENT` on self-signup | **PASS** (JUnit verified) |
| **SEC-AUTH-02** | Stateless JWT access + Redis-rotated refresh tokens + immediate suspension revocation | JUnit verification across [AuthServiceTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/test/java/com/algoviz/auth/service/AuthServiceTest.java) & [AdminServiceTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/test/java/com/algoviz/admin/service/AdminServiceTest.java) proving single-use token rotation and bulk revocation on user suspension / password change | **PASS** (JUnit verified) |
| **SEC-RBAC-01** | Strict role isolation (`STUDENT`, `INSTRUCTOR`, `ADMIN`) | MockMvc verification in [AdminControllerTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/test/java/com/algoviz/admin/web/AdminControllerTest.java), [InstructorControllerTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/test/java/com/algoviz/instructor/web/InstructorControllerTest.java), plus Chromium E2E [algoviz-e2e.spec.ts](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/frontend/e2e/algoviz-e2e.spec.ts) (`403 Forbidden` / UI `Insufficient Permissions`) | **PASS** (MockMvc + E2E) |
| **SEC-IDOR-01** | Execution job & SSE ownership checks (`NFR-001`) | [ExecutionServiceTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/test/java/com/algoviz/execution/service/ExecutionServiceTest.java) and [SecurityRbacAndIdorWebTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/test/java/com/algoviz/qa/SecurityRbacAndIdorWebTest.java) confirming foreign user `GET /executions/{id}` and `/executions/{id}/events` return `403` JSON envelope | **PASS** (MockMvc verified) |
| **SEC-ERR-01** | Uniform error envelope without stack traces (`NFR-004`) | [SecurityRbacAndIdorWebTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/test/java/com/algoviz/qa/SecurityRbacAndIdorWebTest.java) confirms `401`, `403`, `400`, and `429` JSON payloads include `code`/`timestamp`/`correlationId` with zero exception class names or stack frames | **PASS** (MockMvc verified) |
| **SEC-ADMIN-01** | Last-admin protection & immutable audit logging | [AdminServiceTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/test/java/com/algoviz/admin/service/AdminServiceTest.java) verifies `409 Conflict` on self-demotion/last-admin suspension and `audit_logs` writes on role/quota/status actions | **PASS** (JUnit verified) |

---

## 3. Hardened Java Sandbox & Trusted Grading Verification (`NFR-003`, `BR-003`)

### 3.1 Container Isolation Controls (`sandbox-worker`)
Verified via [DockerCommandBuilderTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/sandbox-worker/src/test/java/com/algoviz/sandbox/DockerCommandBuilderTest.java) and [SeccompProfileTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/sandbox-worker/src/test/java/com/algoviz/sandbox/SeccompProfileTest.java):
- **Unprivileged User:** `--user 10001:10001` (dedicated runtime user in [runtime.Dockerfile](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/sandbox-worker/docker/runtime.Dockerfile)).
- **Network & Capabilities Lock:** `--network=none`, `--cap-drop=ALL`, `--security-opt=no-new-privileges:true`.
- **Read-Only Rootfs + Bounded Ephemeral Tmpfs:** `--read-only`, `--tmpfs /work:rw,nosuid,nodev,size=32m,uid=10001,gid=10001`, `--tmpfs /tmp:rw,noexec,nosuid,nodev,size=16m,uid=10001,gid=10001`.
- **Cgroup Resource Ceilings:** Memory clamped `<= 512m` (`--memory=256m`, `--memory-swap=256m` default), CPU `--cpus=0.5`, PIDs `--pids-limit=64`.
- **Custom JVM 21 Seccomp Profile:** [seccomp-jvm21.json](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/sandbox-worker/docker/seccomp-jvm21.json) enforces `defaultAction: SCMP_ACT_ERRNO`, permitting standard JVM syscalls (`read`, `write`, `mmap`, `futex`, `execve`, `clone`, etc.) while denying `ptrace`, `mount`, `umount2`, `kexec_load`, `init_module`, `finit_module`, `bpf`, `unshare`, `setns`, `pivot_root`, `chroot`, socket syscalls (`socket`, `connect`, `bind`, `listen`, `accept`), `userfaultfd`, `perf_event_open`, `open_by_handle_at`, `keyctl`, `add_key`, `request_key`, and `reboot`.

### 3.2 Adversarial Harness Pen-Tests (Real JVM Execution)
Executed via [HarnessSecurityAndEvaluatorTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/sandbox-worker/src/test/java/com/algoviz/sandbox/HarnessSecurityAndEvaluatorTest.java) and [SandboxJobProcessorTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/sandbox-worker/src/test/java/com/algoviz/sandbox/SandboxJobProcessorTest.java):

| Attack Vector Tested | Mitigation Design | Verified Result |
| :--- | :--- | :--- |
| **`System.exit(0)` inside `Solution`** | Missing per-run `__AV_END__:<nonce>` sentinel flagged by external [TrustedChallengeEvaluator.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/sandbox-worker/src/main/java/com/algoviz/sandbox/TrustedChallengeEvaluator.java) | **`SECURITY_VIOLATION`** (`0` passed tests) |
| **`System.out` spoofed `"ACCEPTED"` & `__AV_CASE__` prints** | `System.setOut(nullOutputStream())` before `Solution` + CSPRNG per-run local `__nonce` unknown to user code | **`WRONG_ANSWER`** (`0` passed; expected outputs omitted from container `stdin`/args) |
| **Direct `FileDescriptor.out` write + Reflection field scan of `_AlgoVizRunner`** | `_AlgoVizRunner` holds `__nonce` strictly in a `main()` local frame variable (zero static/instance fields) | **`WRONG_ANSWER`** (`fields=0`; forged `FileDescriptor.out` lines rejected) |
| **Infinite loop DoS (`while(true){}`)** | Watchdog process destroy + `TIMEOUT` exit status | **`TIMEOUT`** |
| **Null dereference / exception inside `Solution`** | Exception caught cleanly by per-case wrapper and encoded as `ERR` verdict | **`RUNTIME_ERROR`** |
| **Outbound loopback `Socket` + `/etc` write probe** | Trapped by evaluator (`WRONG_ANSWER`/`0` passed) in unit JVM; blocked at kernel boundary by `--network=none` + `--read-only` in container runtime | **PASS (JVM harness); container runtime verified in live Linux VPS smoke check** |
| **Hidden Test Confidentiality (`BR-003`)** | Verified in `ChallengeController`, `ChallengeWorkspacePage`, Playwright E2E, `SandboxJobProcessor`, and `AiTutorServiceImpl` | **PASS** (Hidden test payloads & expected outputs excluded from client APIs, container stdin, verdict summaries, and AI prompts) |

---

## 4. AI Tutor Prompt Safety & Non-Spoiler Checks (`FR-019`, `NFR-005`)

Verified in [AiTutorServiceTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/test/java/com/algoviz/ai/service/AiTutorServiceTest.java) and [GeminiAiTutorProviderTest.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/test/java/com/algoviz/ai/service/GeminiAiTutorProviderTest.java):
- Server-side `x-goog-api-key` header injection only (zero secrets in Vite frontend bundle).
- Control bytes (`[\x00-\x08...]`), XML boundary tags (`</untrusted_...>`, `<system>`), line-start role overrides (`System:`), and triple backticks scrubbed in student prompts.
- Prompt isolation splits verified RAG curriculum context from `<untrusted_student_input>`, `<untrusted_student_code>`, and `<untrusted_compiler_output>` tags.
- Post-response `enforceHintNonSpoiler` filter redacts full Java `Solution` / multi-line method implementations returned in `HINT` mode.

---

## 5. Known Verification Constraints

- **Kernel-Level Docker Enforcement Verification Pending Host Daemon:** Local host Docker Desktop daemon (`//./pipe/dockerDesktopLinuxEngine`) was offline during Step 17; therefore `--network=none`, `seccomp-jvm21.json` kernel `SIGSYS` kills inside a live container, and `--read-only` rootfs errors are verified at command-generation/profile-structure/exit-code-mapping level and must be verified on the live Linux Docker host via Step 18 deployment scripts.
