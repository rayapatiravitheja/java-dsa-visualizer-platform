# AlgoViz Java — Project Abstract

**Project Title:** AlgoViz Java – AI-Powered Interactive Java Data Structures and Algorithms Learning Platform  
**Document ID:** AVJ-DOC-02  
**Version:** 1.0  
**Date:** 2026-12-05  
**Author:** Individual Capstone Developer  

---

## Academic Abstract

Learning Data Structures and Algorithms (DSA) in Java requires students to connect abstract algorithmic state transitions with concrete Java control flow, memory references, and edge-case behavior. Existing educational tools fragment this workflow across static textbooks, isolated visualization websites lacking code execution, unhardened online compilers, and generic conversational AI assistants that prematurely reveal full solutions without pedagogical context.

**AlgoViz Java** is an interactive, full-stack educational web platform designed and developed as an individual 16-week software engineering capstone project to unify conceptual learning, visual simulation, secure Java practice, AI-assisted tutoring, and progress analytics. The frontend is built with **React 19, TypeScript, Vite, Tailwind CSS, and shadcn/ui**, combining **Monaco Editor** with **D3.js/SVG** and **Framer Motion** to render a reusable, event-driven Algorithm Visualization Engine. Driven by deterministic backend-generated `TraceEvent` sequences over curated Java reference implementations with custom user inputs, the visualizer supports play/pause, bidirectional stepping, timeline seeking, variable inspection, and synchronized Java line highlighting—validated initially on Bubble Sort before scaling across Sorting, Searching, Linear Data Structures, Trees, and Graphs.

The backend is architected as a **Java 21 and Spring Boot 3** modular monolith secured with **Spring Security** role-based access control (`STUDENT`, `INSTRUCTOR`, `ADMIN`), persisted in **PostgreSQL** with **Flyway** schema migrations, and accelerated with **Redis** for caching, rate limiting, and asynchronous job queuing. To safely compile and grade untrusted student Java submissions, code execution is strictly decoupled from the Spring Boot JVM into an isolated **Docker-based Java sandbox worker** enforcing non-root execution, network isolation, capability dropping, seccomp confinement, read-only root filesystems, CPU/memory/PID/wall-clock limits, guaranteed cleanup, and strict isolation of the trusted challenge grading harness.

To deliver contextual learning support without creating brittle external dependencies, the platform integrates the **Gemini API** behind a backend provider abstraction with Retrieval-Augmented Generation (RAG) over verified lesson materials, configurable per-user and global quotas, Redis response caching, usage tracking, and deterministic fallback responses. Development follows an 18-step, 8-phase engineering methodology prioritized into **P0 (essential working platform)**, **P1 (important learning and AI features)**, and **P2 (advanced enhancements)** tiers, verified through automated **JUnit 5, Mockito, Testcontainers, Vitest, and Playwright** test suites, adversarial sandbox security validation, and empirical performance benchmarking prior to HTTPS Docker deployment.

---

## Keywords

Java Data Structures and Algorithms; Algorithm Visualization; Trace Event Synchronization; Isolated Docker Code Sandbox; Spring Boot Modular Monolith; React 19; Context-Aware AI Tutor; Retrieval-Augmented Generation; Educational Technology Capstone.

---

## Executive Technical Synopsis

| Dimension | Summary |
| :--- | :--- |
| **Core Innovation** | Single canonical `TraceEvent` visualization engine synchronized line-by-line with Java code + hardened multi-layer Docker Java sandbox + quota-resilient RAG AI Tutor. |
| **Delivery Model** | One individual developer executing 18 sequential roadmap steps across 4 work categories over a 16-week planning objective. |
| **Priority Structure** | **P0:** Auth, LMS, Core Viz (Sort/Search/Linear DS), Hardened Sandbox, Challenges, CI/Deploy.<br>**P1:** Trees/Graphs, Gemini AI Tutor + Fallback, MCQs, Analytics, Instructor/Admin Dashboards.<br>**P2:** AVL/Dijkstra, AI Quiz Gen, Full Gamification, Recommendations. |
| **Verification Strategy** | Requirements traceability (`SRS.md`), contract-first OpenAPI/DB specs, TDD unit/Testcontainers/Vitest suites, adversarial sandbox tests, Playwright E2E, and Step 17 load measurement. |
