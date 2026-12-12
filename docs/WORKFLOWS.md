# AlgoViz Java — System & User Workflows

**Document ID:** AVJ-DOC-07  
**Version:** 1.0  
**Date:** 2026-12-05  
**Project:** AlgoViz Java – AI-Powered Interactive Java Data Structures and Algorithms Learning Platform  
**Author:** Individual Capstone Developer  
**Status:** Approved & Implemented (Step 3 Baseline)  

---

## 1. Overview

This document provides the eight required behavioral and interaction diagrams corresponding to [USE_CASES.md](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/docs/USE_CASES.md) and [SRS.md](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/docs/SRS.md):
1. Use Case Diagram
2. Student Registration Workflow
3. Student Learning Workflow
4. Algorithm Visualization Workflow
5. Java Execution Workflow *(including hardened sandbox & trusted harness isolation)*
6. AI Tutor Workflow *(including configurable quotas, Redis cache & fallback)*
7. Instructor Management Workflow
8. Admin Management Workflow

---

## 2. Use Case Diagram

```mermaid
flowchart LR
    Anon["Visitor (Unauthenticated)"]
    Student["Student (STUDENT)"]
    Instructor["Instructor (INSTRUCTOR)"]
    Admin["Administrator (ADMIN)"]
    Sandbox["Java Sandbox Worker (Isolated Docker)"]
    Gemini["Gemini API (External LLM)"]

    subgraph AlgoViz["AlgoViz Java Platform Boundary"]
        UC1(["UC-01 Register and Login - P0"])
        UC2(["UC-02 Browse Lessons and Track Progress - P0"])
        UC3(["UC-03 Visualize Algorithms with Java Sync - P0/P1/P2"])
        UC4(["UC-04 Execute Java Program in Sandbox - P0"])
        UC5(["UC-05 Solve and Submit Coding Challenge - P0"])
        UC6(["UC-06 Consult Context-Aware AI Tutor - P1/P2"])
        UC7(["UC-07 Take MCQ Quiz and View Analytics - P1/P2"])
        UC8(["UC-08 Manage Courses, Lessons and Assessments - P1"])
        UC9(["UC-09 Manage Users, Quotas and System Health - P1"])
    end

    Anon --> UC1
    Student --> UC1
    Student --> UC2
    Student --> UC3
    Student --> UC4
    Student --> UC5
    Student --> UC6
    Student --> UC7

    Instructor --> UC1
    Instructor --> UC8

    Admin --> UC1
    Admin --> UC9

    UC4 --> Sandbox
    UC5 --> Sandbox
    UC6 --> Gemini
```

---

## 3. Student Registration Workflow

```mermaid
flowchart TD
    Start(["Visitor opens Register page"]) --> Fill["Enter email, username, displayName, password"]
    Fill --> ClientVal{"Client format valid?"}
    ClientVal -- "No" --> ShowClientErr["Highlight validation errors"]
    ShowClientErr --> Fill
    ClientVal -- "Yes" --> Submit["POST /api/v1/auth/register"]
    Submit --> ServerVal{"Unique email/username and valid payload?"}
    ServerVal -- "No" --> ReturnErr["Return 400 or 409 JSON error"]
    ReturnErr --> ShowServerErr["Display server error message"]
    ShowServerErr --> Fill
    ServerVal -- "Yes" --> Hash["Hash password with BCrypt and force role = STUDENT"]
    Hash --> SaveDB[("Persist user in PostgreSQL")]
    SaveDB --> IssueResp["Return 201 Created without password hash"]
    IssueResp --> LoginFlow["Proceed to Login and issue JWT + Redis Refresh Token"]
    LoginFlow --> Dashboard(["Redirect to Student Dashboard"])
```

---

## 4. Student Learning Workflow

```mermaid
flowchart TD
    Visit(["Student visits AlgoViz Java"]) --> AuthCheck{"Authenticated?"}
    AuthCheck -- "No" --> Auth["Register or Login"]
    Auth --> Dashboard
    AuthCheck -- "Yes" --> Dashboard["Student Dashboard (Progress & Active Topics)"]
    Dashboard --> SelectCourse["Select Published DSA Course"]
    SelectCourse --> ChooseTopic["Choose DSA Topic"]
    ChooseTopic --> ReadLesson["Read Lesson Explanation & Reference Java Code"]
    ReadLesson --> MarkDone["Mark Lesson Complete (Persisted)"]
    ReadLesson --> LaunchViz["Launch Synchronized Algorithm Visualizer"]
    LaunchViz --> PracticeCode["Solve Coding Challenge or Run Java Sandbox"]
    PracticeCode --> Stuck{"Need guidance? (P1)"}
    Stuck -- "Yes" --> AskAI["Consult AI Tutor (Hint / Debug / Explain)"]
    AskAI --> PracticeCode
    Stuck -- "No" --> SubmitChallenge["Submit Solution for Automated Grading"]
    SubmitChallenge --> Quiz["Take Topic MCQ Assessment (P1)"]
    Quiz --> ViewAnalytics["View Progress & Topic Mastery Analytics"]
    MarkDone --> ViewAnalytics
```

---

## 5. Algorithm Visualization Workflow

```mermaid
sequenceDiagram
    actor Student
    participant UI as "React Visualizer + Monaco"
    participant API as "Spring Boot Algorithm Controller"
    participant Gen as "Deterministic Trace Generator"

    Student->>UI: Select algorithm (e.g., Bubble Sort) and optional custom input
    UI->>API: GET/POST trace request with algorithmId and customInput
    API->>API: Validate bounds (e.g., 1 <= n <= 30, valid types)
    alt Invalid or oversized input
        API-->>UI: 400 Bad Request (Validation Error Envelope)
        UI-->>Student: Show inline input error message
    else Valid input
        API->>Gen: Generate TraceEvent[] over curated Java 21 reference snippet
        Gen->>Gen: Verify every activeLine within [1, snippetLineCount] and terminal DONE step
        API-->>UI: 200 OK (snippet, complexity, TraceStep[])
        UI->>UI: Initialize playback store at step 0
        loop Student Playback Controls
            Student->>UI: Click Play / Pause / Next / Prev / Seek / Speed (0.25x..4x)
            UI->>UI: Update D3/SVG + Framer Motion visual state
            UI->>UI: Highlight activeLine in Monaco and update watch variables & counters
        end
    end
```

---

## 6. Java Execution Workflow (Freeform & Coding Challenge)

```mermaid
sequenceDiagram
    actor Student
    participant UI as "React Monaco IDE"
    participant API as "Spring Boot Execution Module"
    participant Redis as "Redis Queue and Rate Limiter"
    participant Worker as "Isolated Sandbox Worker"
    participant Docker as "Disposable Hardened JDK 21 Container"

    Student->>UI: Click Run Code or Submit Challenge
    UI->>API: POST execution / challenge submission
    API->>Redis: Check per-user rate limit & payload limits
    alt Rate limit exceeded
        API-->>UI: 429 Too Many Requests
    else Allowed
        API->>API: Persist ExecutionJob(QUEUED) in PostgreSQL
        API->>Redis: Push jobId + payload (hidden tests stay server/worker-side)
        API-->>UI: 202 Accepted (jobId)
        UI->>API: Subscribe SSE or poll job status

        Worker->>Redis: Pop execution job
        Worker->>Docker: Spawn non-root container (--network=none, --cap-drop=ALL, seccomp, no-new-privileges, --read-only, CPU/mem/PID limits)
        Worker->>Docker: Compile Java 21 source with hard compile timeout
        alt Compile failure
            Docker-->>Worker: javac stderr
        else Compiled
            Worker->>Docker: Execute untrusted Solution/Main with wall-clock timeout
            Note over Worker,Docker: Trusted challenge grader validates outputs/verdicts outside untrusted JVM boundary so System.exit or stdout forging cannot spoof PASS
            Docker-->>Worker: Bounded stdout/stderr + exit status / raw run output
        end
        Worker->>Worker: Force-remove container and clean ephemeral host directory
        Worker->>Redis: Publish final status (COMPLETED / WRONG_ANSWER / TIMEOUT / RUNTIME_ERROR / SECURITY_VIOLATION)
        API-->>UI: Stream/return final result (without exposing hidden test inputs)
        UI-->>Student: Render console output, elapsed time, and pass/fail verdicts
    end
```

---

## 7. AI Tutor Workflow (Quota-Resilient & RAG-Grounded)

```mermaid
flowchart TD
    Ask(["Student sends AI Tutor request (EXPLAIN / HINT / DEBUG)"]) --> Sanitize["Validate payload length & apply prompt-injection boundaries"]
    Sanitize --> CacheEligible{"Cacheable query in Redis?"}
    CacheEligible -- "Hit" --> ReturnCached["Log cache-hit usage & return cached grounded response"]
    CacheEligible -- "Miss" --> QuotaCheck{"Per-user & global daily quotas available?"}
    QuotaCheck -- "Exhausted" --> Fallback["Invoke FallbackAiTutorProvider (curated lesson/debug guidance)"]
    QuotaCheck -- "Available" --> RetrieveRAG["Retrieve verified curriculum Markdown chunks (RAG)"]
    RetrieveRAG --> BuildPrompt["Assemble system prompt (enforce non-spoiler rules for HINT)"]
    BuildPrompt --> CallGemini["Call Gemini API via AiTutorProvider"]
    CallGemini --> GeminiOK{"Gemini response OK?"}
    GeminiOK -- "Yes" --> TrackUsage["Increment Redis quota & persist usage telemetry"]
    TrackUsage --> MaybeCache["Cache eligible response in Redis"]
    MaybeCache --> ReturnLive["Return grounded AI response to student"]
    GeminiOK -- "No (429 / Timeout / Outage)" --> LogDegraded["Log degraded fallback event"]
    LogDegraded --> Fallback
    Fallback --> ReturnSafe(["Return deterministic fallback guidance (no 500 error)"])
```

---

## 8. Instructor Management Workflow (P1)

```mermaid
flowchart TD
    Login(["Instructor logs in (INSTRUCTOR role)"]) --> Dash["Open Instructor Dashboard"]
    Dash --> Action{"Select management task"}
    Action -- "Course / Lesson" --> EditContent["Create or edit Course, Topic, Markdown Lesson & Java 21 Snippet"]
    EditContent --> SaveDraft["Save as DRAFT"]
    SaveDraft --> PublishContent{"Ready for students?"}
    PublishContent -- "Yes" --> MarkPub["Publish Lesson (visible to Students)"]
    PublishContent -- "No" --> Dash

    Action -- "Coding Challenge" --> EditChallenge["Define prompt, Solution signature, public & hidden test cases"]
    EditChallenge --> ValidateTests{"At least 1 public and valid tests?"}
    ValidateTests -- "No" --> EditChallenge
    ValidateTests -- "Yes" --> PubChallenge["Publish Challenge"]

    Action -- "MCQ Quiz" --> EditQuiz["Create topic questions, options, answer keys & explanations"]
    EditQuiz --> PubQuiz["Publish MCQ Assessment"]

    Action -- "Cohort Analytics" --> ViewMetrics["Inspect aggregate topic completions, pass rates & quiz averages"]
```

---

## 9. Admin Management Workflow (P1)

```mermaid
flowchart TD
    AdminLogin(["Admin logs in (bootstrapped ADMIN role)"]) --> AdminDash["Open Admin Dashboard"]
    AdminDash --> Task{"Select administrative action"}

    Task -- "User & Role Governance" --> ManageUsers["Search users / Promote to INSTRUCTOR / Suspend or Activate"]
    ManageUsers --> SelfCheck{"Target is self-demotion or last admin?"}
    SelfCheck -- "Yes" --> Reject409["Block with 409 Conflict"]
    SelfCheck -- "No" --> SaveRole["Update user role/status in PostgreSQL"]
    SaveRole --> AuditLog1["Write immutable audit log entry"]

    Task -- "Quota Configuration" --> UpdateQuota["Adjust configurable AI daily quotas or Sandbox rate limits"]
    UpdateQuota --> ApplyRedis["Update config in DB/Redis"]
    ApplyRedis --> AuditLog2["Write immutable audit log entry"]

    Task -- "Platform Telemetry" --> InspectHealth["Inspect API/DB/Redis/Sandbox Worker health, timeouts & AI fallback rates"]
    InspectHealth --> ReviewLogs["Review security violation & audit trails"]
```
