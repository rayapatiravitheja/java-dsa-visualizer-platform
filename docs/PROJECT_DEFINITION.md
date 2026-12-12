# AlgoViz Java — Project Definition

**Document ID:** AVJ-DOC-01  
**Version:** 1.0  
**Date:** 2026-12-05  
**Project Title:** AlgoViz Java – AI-Powered Interactive Java Data Structures and Algorithms Learning Platform  
**Author:** Individual Capstone Developer  
**Status:** Approved & Implemented (Step 1 Baseline)  

---

## 1. Project Overview

**AlgoViz Java** is an interactive, web-based academic learning platform engineered to teach Java-based Data Structures and Algorithms (DSA). It unifies step-by-step animated algorithm visualizations synchronized with Java source code, an isolated Docker-based Java 21 execution sandbox, a context-aware AI tutor backed by verified curriculum materials, structured coding and MCQ assessments, and role-specific dashboards for Students, Instructors, and Administrators.

The project is planned and executed sequentially by **one individual developer** across four logical work categories (Backend Core & Practice, Visualization Engine & Frontend, Java Sandbox & DevOps, and AI Tutor/Analytics/Content) targeting a **16-week capstone planning objective**, with features strictly prioritized into **P0 (Essential Working Platform)**, **P1 (Important Learning & AI Features)**, and **P2 (Advanced Enhancements)**.

### Approved Technology Baseline

| Layer | Selected Technology |
| :--- | :--- |
| **Frontend** | React 19, TypeScript, Vite |
| **UI & Visualization** | Tailwind CSS, shadcn/ui, Framer Motion, D3.js / SVG, Monaco Editor |
| **Backend** | Java 21, Spring Boot 3 (Modular Monolith), Spring Security |
| **Database & Migrations** | PostgreSQL, Flyway *(actual `.sql` migrations begin in Step 10)* |
| **Cache & Job Queue** | Redis |
| **AI Integration** | Gemini API (behind backend provider abstraction with caching, quotas, and fallback) |
| **Code Execution** | Separate isolated worker managing hardened, disposable Docker containers (JDK 21) |
| **Testing & CI/CD** | JUnit 5, Mockito, Testcontainers, Vitest, Playwright, GitHub Actions |
| **Deployment** | Docker + Docker-capable Linux cloud hosting over HTTPS |

---

## 2. Background and Motivation

Data Structures and Algorithms form the core analytical foundation of undergraduate computer science and technical software engineering interviews. In Java-centric curricula, learners must simultaneously master two demanding mental models:
1. **Abstract algorithmic mechanics** (comparisons, swaps, recursion trees, pointer rewiring, heap properties, and graph traversals).
2. **Concrete Java execution semantics** (reference vs. primitive semantics, array bounds, loop invariants, object references, and standard-library constraints).

Traditional instruction relies heavily on static textbook figures, slide decks, and disconnected command-line or web IDEs. While standalone algorithm visualizers show animations, they rarely bind animations line-by-line to real Java code alongside integrated coding challenges, safe automated grading, and Socratic tutoring. Conversely, generic conversational AI tools frequently generate unverified code or reveal complete solutions immediately, undermining active problem-solving.

---

## 3. Problem Statement

Undergraduate Java DSA learners and instructors face five persistent gaps in existing educational tooling:
1. **Disconnected Mental Models:** Static diagrams do not update dynamically alongside Java control flow, making it hard to connect `if (arr[j] > arr[j + 1])` or pointer updates (`node.next = ...`) to runtime state changes.
2. **Passive Viewing Without Safe Practice:** Many visualization sites offer no Java compiler or test-case evaluator; learners must leave the platform to test their understanding in separate tools.
3. **Security Risks in Naive Code Runners:** Executing arbitrary student-submitted Java code directly on an application server exposes the host to infinite loops, memory exhaustion, filesystem tampering, network abuse, and privilege escalation.
4. **Unstructured, Spoiler-Prone AI Help:** Unconstrained LLM chatbots lack awareness of the student's current lesson, algorithm step, or compiler error, and often output full solutions instead of pedagogical hints.
5. **Limited Progress & Mastery Visibility:** Without unified tracking across lessons, visualizer engagement, coding submissions, and quizzes, students lack clear guidance on weak topics and instructors lack cohort diagnostics.

---

## 4. Proposed Solution

AlgoViz Java addresses these gaps through five tightly integrated subsystems inside a modular architecture:
1. **Synchronized Algorithm Visualization Engine:** A reusable frontend playback controller driven by deterministic backend-generated `TraceEvent` sequences over curated reference Java implementations with custom user inputs. Supports play/pause, step forward/backward, timeline seeking, variable speed, variable watch state, and live Java line highlighting in Monaco.
2. **Hardened Java Execution Sandbox:** An external worker service consuming jobs via Redis and running untrusted student Java 21 programs inside disposable, non-root, network-disabled, seccomp-confined, capability-dropped, resource-bounded Docker containers—while keeping the trusted challenge grading harness strictly isolated from untrusted code exits or stdout spoofing.
3. **Context-Aware AI Tutor Layer:** A backend-only Gemini integration (`AiTutorProvider` abstraction) grounded via Retrieval-Augmented Generation (RAG) over verified lesson materials, providing `EXPLAIN_CODE`, `EXPLAIN_ALGORITHM`, non-spoiler `HINT`, and `DEBUG_ERROR` support (plus optional `P2` question generation), safeguarded by configurable quotas, Redis caching, usage tracking, and deterministic graceful fallback.
4. **Practice & Assessment Engine:** Curated Java coding problems evaluated against public and hidden test suites, paired with topic-level MCQ assessments and automatic scoring.
5. **Learning Analytics & Role Dashboards:** Dedicated interfaces for **Students** (progress, mastery, practice history, optional P2 gamification), **Instructors** (course, lesson, challenge, and quiz authoring), and **Administrators** (user/role provisioning, AI/sandbox quota monitoring, and system auditability).

---

## 5. Project Objectives

### Primary Objectives
1. **Establish Traceable Software Engineering Artifacts:** Complete formal planning, IEEE-style SRS, UML/Mermaid workflows, architecture ADRs, database design, OpenAPI 3.1 contracts, and UI design specifications before implementation (Steps 1–9).
2. **Build a Reusable Java-Synchronized Visualization Engine (P0/P1):** Validate a canonical `TraceEvent` contract on Bubble Sort first, then reuse it across Sorting, Searching, Linear Data Structures (P0), and Trees/Graphs (P1).
3. **Deliver Defense-in-Depth Java Code Execution (P0):** Compile and grade untrusted Java 21 code outside the Spring Boot JVM with verified containment against runaway resource consumption, filesystem/network escape, and challenge verdict spoofing.
4. **Integrate Pedagogical AI Assistance with Graceful Degradation (P1):** Deliver grounded AI explanations and Socratic hints that remain resilient to uncertain free-tier API quotas or external outages.
5. **Validate Quality Empirically Before Defense (Steps 17–18):** Verify correctness, RBAC security, sandbox isolation, E2E workflows, and measured concurrency/latency targets prior to capstone presentation.

### Measurable Engineering Objectives
- Achieve **100% traceability** from `FR-*`/`NFR-*` requirements in `docs/SRS.md` to modules, endpoints, and automated tests.
- Enforce **0 untrusted Java executions** inside the main Spring Boot application JVM.
- Enforce **0 API keys or secrets** exposed in frontend source bundles or version-controlled config templates.
- Verify **all P0 user journeys** with automated backend (JUnit 5 + Testcontainers), frontend (Vitest), and end-to-end (Playwright) tests.

---

## 6. Target Users

| Role | Description | Primary Capabilities |
| :--- | :--- | :--- |
| **Student** | Undergraduate CS learners or self-paced Java developers studying DSA. | Self-register (`STUDENT` role), browse courses/lessons, run interactive visualizations with custom inputs, execute Java programs in the sandbox, solve coding challenges and MCQs, consult the AI Tutor, and track topic progress. |
| **Instructor** | Course faculty, teaching assistants, or curriculum authors *(provisioned/promoted by Admin)*. | Author and maintain DSA courses, topics, lessons, coding challenges, test cases, and MCQ assessments; monitor aggregate student completion and assessment performance. |
| **Administrator** | Platform operator / capstone system owner *(bootstrapped via secure environment configuration)*. | Provision/promote Instructor accounts, manage user status and roles, configure AI/sandbox rate limits and quotas, inspect audit/usage metrics, and monitor service health. |

---

## 7. Innovation and Uniqueness

1. **Unified Java-First Trace Contract:** Rather than writing bespoke animation logic per algorithm, AlgoViz Java decouples deterministic Java trace generation (`TraceEvent`) from pluggable SVG/D3 + Framer Motion renderers, synchronizing array/pointer/tree/graph mutations directly to reference Java line numbers.
2. **Production-Grade Security in an Academic Sandbox:** Goes beyond naive `Runtime.exec()` wrappers by enforcing container non-root execution, `--network=none`, `--cap-drop=ALL`, `no-new-privileges`, seccomp confinement, `--read-only` rootfs, PID/CPU/memory/timeout limits, and a strict trust boundary protecting the challenge grading harness.
3. **Quota-Resilient Grounded AI Tutoring:** Treats external LLM quotas as unreliable rather than guaranteed, combining RAG over curated instructor notes with Redis response caching, configurable rate limits, and deterministic non-AI fallback.
4. **Full Pedagogical Loop:** Bridges conceptual reading -> visual simulation -> live coding -> automated grading -> Socratic debugging -> mastery analytics in one cohesive platform.

---

## 8. Security Considerations

- **Authentication & Authorization:** Stateless JWT access tokens paired with Redis-backed refresh token rotation, BCrypt password hashing, and strict method/endpoint RBAC separating `STUDENT`, `INSTRUCTOR`, and `ADMIN` privileges (preventing IDOR and hidden test-case leakage).
- **Untrusted Execution Isolation:** All student code executes asynchronously inside ephemeral, unprivileged Docker containers managed by a separate worker process; no user code touches the API server filesystem, network, or JVM.
- **Trusted Harness Integrity:** Challenge grading isolates untrusted student code so `System.exit()`, `stdout` injection, or reflection cannot terminate or forge `PASS` verdicts in the grading evaluator.
- **AI & API Protection:** Gemini credentials remain strictly server-side; prompts enforce length limits, role boundaries, and input sanitization; Redis rate limits protect both sandbox execution and AI endpoints from abuse.

---

## 9. Expected Outcomes

1. A complete, defense-ready **AlgoViz Java** web application deployed over HTTPS via Docker.
2. A reusable **Java DSA Visualization Engine** covering core sorting, searching, linear structures, trees, and graphs.
3. A verifiable, security-tested **Docker Java 21 Execution Sandbox** capable of safely rejecting malicious or runaway submissions.
4. Comprehensive academic and engineering documentation (`SRS`, `USE_CASES`, `WORKFLOWS`, `PROJECT_PLAN`, `ARCHITECTURE`, `DATABASE_DESIGN`, `API_SPECIFICATION`, `DESIGN_SYSTEM`, test/security/benchmark reports, user manual, and capstone presentation).

---

## 10. Success Criteria

The project is considered successful at capstone defense when all of the following criteria are satisfied and evidenced by executed checks:
1. **P0 Core Completeness:** All P0 features (Auth/RBAC, Lessons, Bubble Sort + P0 Sorting/Searching/Linear DS visualizers with Java code sync, Hardened Java Sandbox, Coding Challenges, Student Progress, HTTPS Deployment) work end-to-end without blocking defects.
2. **P1 Target Completeness:** Tree/Graph visualizations (BST, Heap, BFS, DFS), grounded Gemini AI Tutor with verified caching/quotas/fallback, MCQs, analytics, and Instructor/Admin dashboards function reliably.
3. **Security Verification:** Automated adversarial sandbox tests confirm containment of infinite loops, fork bombs, OOM attempts, network access, read-only filesystem writes, and harness-spoofing attempts; RBAC tests confirm `403` isolation across roles.
4. **Empirical Quality & Measurement:** CI pipeline passes JUnit/Testcontainers, Vitest, and Playwright E2E suites; performance and concurrency targets are empirically measured and documented in Step 17.
5. **Sequential Documentation Completeness:** All 18 roadmap steps have approved deliverables and full requirements-to-test traceability.

---

## 11. Companion Step 1 Documents

- [PROJECT_ABSTRACT.md](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/docs/PROJECT_ABSTRACT.md) — Formal academic abstract and technical synopsis.
- [FEASIBILITY_REPORT.md](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/docs/FEASIBILITY_REPORT.md) — Solo 16-week technical, schedule, economic, and risk feasibility assessment.
- [PROJECT_SCOPE.md](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/docs/PROJECT_SCOPE.md) — P0/P1/P2 scope breakdown, out-of-scope boundaries, planning targets, and unresolved technical decisions.
