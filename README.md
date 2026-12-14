# AlgoViz Java

**AI-Powered Interactive Java Data Structures and Algorithms Learning Platform**

AlgoViz Java is a full-stack educational web platform built to teach Java 21 Data Structures and Algorithms through synchronized step-by-step algorithm visualizations (**209 algorithms across 14 categories, including 39 live interactive trace visualizers and 170 Java 21 reference modules**), an isolated Docker-based Java 21 execution sandbox, a context-aware Gemini AI Tutor backed by RAG grounding (**212 knowledge chunks**), structured curriculum progression (**3 courses, 8 topics, 21 lessons, 11 coding challenges, 8 MCQ quizzes**), and mastery/gamification analytics.

---

## Table of Contents

- [Architecture & Key Capabilities](#architecture--key-capabilities)
- [Platform Walkthrough (Every Page & Role)](#platform-walkthrough-every-page--role)
- [Tech Stack](#tech-stack)
- [Repository Structure](#repository-structure)
- [Prerequisites & Direct Official Download Links](#prerequisites--direct-official-download-links)
- [How to Set Up & Run on a Local PC](#how-to-set-up--run-on-a-local-pc)
  - [Method 1: Full-Stack Docker Compose (Recommended)](#method-1-full-stack-docker-compose-recommended)
  - [Method 2: Hybrid / Native Development Mode (Hot Reload)](#method-2-hybrid--native-development-mode-hot-reload)
  - [Environment Variables Reference (.env)](#environment-variables-reference-env)
- [How to Log In & Use Accounts Locally](#how-to-log-in--use-accounts-locally)
- [Running Automated Checks & Tests Locally](#running-automated-checks--tests-locally)
- [Production VPS Deployment & Operations](#production-vps-deployment--operations)
- [Common Local Troubleshooting](#common-local-troubleshooting)
- [Documentation Index](#documentation-index)

---

## Architecture & Key Capabilities

AlgoViz Java runs as a **5-service containerized system** designed around strict module boundaries and zero-trust untrusted-code execution:

```text
Browser (React 19 + Vite SPA)
   │
   ▼  HTTP / SSE (/api/**)
Nginx (algoviz-frontend, :5173 -> :80)
   │
   ▼  REST API & JWT Auth
Spring Boot 3 Modular Monolith (algoviz-backend, :8080 internal / configurable host port)
   ├── PostgreSQL 16 (algoviz-postgres)   — Users, courses, 209 algorithms, submissions, RAG chunks, audit logs
   ├── Redis 7       (algoviz-redis)      — Execution job queue/pub-sub SSE stream, AI response cache, rate limits
   └── Gemini API (server-side only)      — Optional GEMINI_API_KEY with Redis cache & deterministic offline fallback
          │
          ▼  Redis LPUSH / BRPOP
Sandbox Worker (algoviz-sandbox-worker)
   └── Ephemeral Java 21 Containers (algoviz-java-runtime:21)
         • Non-root execution, --network=none, --cap-drop=ALL
         • seccomp-jvm21.json (SCMP_ACT_ERRNO EPERM), --pids-limit=64
         • 256 MB RAM / 0.5 CPU caps, 10s compile / 3s runtime timeouts
         • Isolated verdict file descriptor & per-run cryptographic nonce (_AlgoVizRunner)
```

---

## Platform Walkthrough (Every Page & Role)

### 1. Public Entry Experience (No Login Required)
- **Interactive Home (`/`):**
  - **Live Platform Telemetry:** Displays live counts hydrated from `GET /api/v1/public/showcase` (`209` algorithms, `39` live traces, `14` categories, `3` courses, `21` lessons, `11` challenges, `212` RAG docs) with built-in offline fallback.
  - **Multi-Paradigm Interactive Trace Playground:** Switch across **Bubble Sort**, **KMP String**, **0/1 Knapsack**, and **N-Queens**, customize inputs directly on the home page, execute `POST /api/v1/public/trace-preview` (with offline deterministic fallback), and step through synchronized visual renders (`ArrayBarRenderer`, `StringPatternRenderer`, `DpGridRenderer`, `BacktrackingBoardRenderer`) and highlighted Java 21 lines.
  - **14-Category Directory Explorer:** Browse all `209` algorithms by category tab, keyword search, and 3-way trace filter (**All**, **Live Trace Only**, **Reference Only**), showing time/space complexity and stability badges plus deep links to `/visualizer/:slug` and `/sandbox`.
- **Interactive System Architecture (`/about`):**
  - **4-Stage Pipeline Inspector:** Explore the responsibilities, guarantees, and live metrics of the React 19 UI, Spring Boot 3 Modular Monolith, Docker Java 21 Sandbox, and Gemini + RAG layer.
  - **Sandbox Threat Defense Simulator:** Inspect how 5 real attack classes (`System.exit(0)`, Outbound Socket Exfiltration, Verdict Forgery via `stdout`, Infinite Loop `O(∞)`, and Fork Bomb / Heap Exhaustion) are blocked by JVM/Docker isolation controls.
  - **Seeded Progression Overview:** Preview the 3 seeded Java DSA courses before signing up.
- **Shared Navigation (`PublicNavbar`):** Light/Dark theme switcher, live backend health pill (`API: UP` / `DEGRADED`), and auth-aware links (`Sign In` / `Get Started` when logged out; `Dashboard` / `Visualizer` / `Sandbox` / `Courses` + user pill when logged in). Protected deep links clicked before signing in redirect back cleanly after authentication.

### 2. Student Learning Workspace (`STUDENT` Role)
- **Dashboard (`/dashboard`):** Active XP, UTC study streak badges, recent platform activities, and quick navigation.
- **Courses, Lessons & MCQ Assessments (`/courses`, `/lessons/:slug`, `/assessments/:slug`):**
  - **Course 1:** *Java Data Structures & Algorithms Foundations*
  - **Course 2:** *Java Core Structures & Graph Algorithms*
  - **Course 3:** *Java Algorithmic Paradigms & Advanced Topics*
  - Idempotent lesson completion tracking (`Mark Lesson Complete`) awards XP and updates topic mastery. MCQ assessments grade server-side and reveal explanations only after submission.
- **Algorithm Visualizer (`/visualizer` & `/visualizer/:slug`):**
  - **39 Live Interactive Visualizers:** Custom array inputs (up to `30` elements per `BR-002`), graph inputs (Dijkstra, BFS, DFS), string pattern inputs (KMP, Rabin-Karp, Z-Algorithm), DP grids (0/1 Knapsack, LCS, Edit Distance), and backtracking boards/decision trees (N-Queens, Subsets, Permutations) with `0.25x`–`4x` playback and keyboard shortcuts (`Space`, `←`, `→`, `Home`, `End`).
  - **170 Reference-Only Modules:** Time/space complexity, stability & Java implementation notes, and full Java 21 source code with a **Try in Java Sandbox** button that wraps the code inside a compilable `Main` class in `/sandbox`.
- **DS Laboratory (`/ds-lab`):** Interactive manipulation of **Stack**, **Queue**, **Linked List**, **BST**, **Binary Heap**, and **AVL Tree** (`PUSH`, `POP`, `ENQUEUE`, `DEQUEUE`, `INSERT_HEAD`, `INSERT_TAIL`, `DELETE_VALUE`, `INSERT_NODE`, `EXTRACT_ROOT`, `SEARCH`).
- **Java 21 Sandbox (`/sandbox`):** Freeform Monaco Java 21 editor with custom `stdin`, auto-saved drafts, and real-time SSE execution status streaming (`QUEUED` -> `COMPILING` -> `RUNNING` -> `COMPLETED` / `COMPILE_ERROR` / `RUNTIME_ERROR` / `TIMEOUT`).
- **Coding Challenges (`/challenges`, `/challenges/:slug`):** Public sample tests, PostgreSQL code drafts, and automated hidden-test evaluation in isolated containers (hidden test inputs/expected outputs are never exposed to the browser).
- **Context-Aware AI Tutor Drawer (`Ask AI Tutor`):** Available across Lessons, Visualizers, Sandbox, and Challenges in 5 modes (`Explain Algorithm`, `Explain Code`, `Get Hint` with automatic challenge solution redaction, `Debug Error`, and `Practice Q`). Uses Redis response caching and falls back deterministically when offline or out of quota.
- **Mastery Analytics & Profile (`/analytics`, `/settings/profile`):** Topic mastery breakdown, weakest-topic recommendations, **8 progression badges**, opt-in leaderboard visibility toggle, theme persistence, and password updates.

### 3. Instructor & Administrator Consoles
- **Instructor Studio (`/instructor` — `INSTRUCTOR`, `ADMIN`):** Create, edit, and publish courses, ordered topics, Markdown + Java lessons (automatically indexing curriculum RAG chunks on publish), coding challenges with public/hidden test cases, and MCQ quizzes.
- **Admin Governance Console (`/admin` — `ADMIN`):** Search users, provision Instructor accounts, mutate user roles or suspend/reactivate accounts (with last-admin/self-lockout protection), configure daily per-user/global AI quotas or toggle Gemini access, and inspect immutable audit logs.

---

## Tech Stack

- **Frontend:** React 19, TypeScript (~5.9), Vite 8, Tailwind CSS v4, shadcn/ui patterns, Lucide Icons, D3.js / SVG custom renderers, Monaco Editor (`@monaco-editor/react`)
- **Backend:** Java 21, Spring Boot 3.5.3 (Modular Monolith), Spring Security (stateless JWT + refresh rotation), Spring Data JPA, Flyway migrations, Spring Actuator, Maven (`Spotless` + `Checkstyle`)
- **Sandbox Worker:** Java 21, Lettuce Redis client, Jackson, Docker CLI runtime spawner (`seccomp-jvm21.json` + `runtime.Dockerfile`)
- **Data & Cache:** PostgreSQL 16 (`postgres:16-alpine`), Redis 7 (`redis:7-alpine`)
- **AI Layer:** Google Gemini REST API (`gemini-2.5-flash` default) with Redis caching, daily rate/quota enforcement, and deterministic local RAG fallback
- **Testing & CI:** JUnit 5, Mockito, MockMvc, Testcontainers, Vitest, Testing Library, Playwright, GitHub Actions

---

## Repository Structure

```text
.
├── backend/                   # Java 21 / Spring Boot 3 modular monolith, Flyway migrations & JUnit suite
├── frontend/                  # React 19 + TypeScript + Vite SPA, Vitest unit tests & Playwright E2E
├── sandbox-worker/            # Redis job consumer, Docker Java 21 launcher, seccomp-jvm21.json & runtime.Dockerfile
├── docs/                      # Architecture, DB design, OpenAPI YAML, SRS, User Manual, QA & Security reports
├── deploy/                    # Production Caddyfile reverse proxy configuration
├── scripts/                   # VPS deploy, PostgreSQL/Redis backup & restore, and live smoke-test scripts
├── .github/workflows/         # GitHub Actions CI workflows
├── docker-compose.yml         # Local full-stack development environment (5 containers)
├── docker-compose.prod.yml    # Hardened HTTPS production Compose stack
├── .env.example               # Local environment variable template
└── .env.prod.example          # Production environment variable template (no secrets)
```

---

## Prerequisites & Direct Official Download Links

### Required for Method 1 (Docker Compose — Fastest & Recommended)

| Tool | Recommended Version | Purpose | Direct Official Download Link |
| :--- | :--- | :--- | :--- |
| **Git** | Latest (`2.40+`) | Clone the repository and manage updates | [Download Git (git-scm.com)](https://git-scm.com/downloads) |
| **Docker Desktop** *(Windows / macOS)* or **Docker Engine + Compose v2** *(Linux)* | Latest (`Engine 24+`, `Compose v2+`) | Runs PostgreSQL 16, Redis 7, Spring Boot API, Sandbox Worker, Nginx UI, and isolated Java 21 sandbox containers | [Download Docker Desktop (docker.com)](https://www.docker.com/products/docker-desktop/) |
| **Google AI Studio API Key** *(Optional)* | Free or billed key | Enables live Gemini responses in the AI Tutor drawer; **skip for offline/fallback mode** | [Get Gemini API Key (aistudio.google.com)](https://aistudio.google.com/apikey) |

### Additional Tools for Method 2 (Native Local Development or Running Full Test Suites Locally)

| Tool | Required Version | Purpose | Direct Official Download Link |
| :--- | :--- | :--- | :--- |
| **Eclipse Temurin JDK** | **Java 21 LTS** | Build/run `backend/` and `sandbox-worker/` outside Docker, and run Maven tests (`mvnw` is included; no separate Maven install needed) | [Download Temurin JDK 21 (adoptium.net)](https://adoptium.net/) |
| **Node.js & npm** | **Node.js 22 LTS** *(or `20.19+` / `22+`)* | Run Vite dev server (`npm run dev`), ESLint, TypeScript, Vitest, and Playwright E2E | [Download Node.js LTS (nodejs.org)](https://nodejs.org/en/download) |
| **PostgreSQL** *(only if not using Docker Postgres)* | **PostgreSQL 16** | Native local database when running Spring Boot directly without Docker Postgres | [Download PostgreSQL Windows/OS (postgresql.org)](https://www.postgresql.org/download/windows/) |
| **Redis / WSL2** *(only if not using Docker Redis)* | **Redis 7** | Native cache/queue on Linux/macOS, or via WSL2 on Windows (recommended: use Docker Redis instead) | [Redis on Windows via WSL2 (redis.io)](https://redis.io/docs/latest/operate/oss_and_stack/install/install-redis/install-redis-on-windows/) · [Install WSL2 (learn.microsoft.com)](https://learn.microsoft.com/en-us/windows/wsl/install) |
| **VS Code** *(Optional IDE)* | Latest | Recommended editor with TypeScript, Java, and Docker extensions | [Download VS Code (code.visualstudio.com)](https://code.visualstudio.com/) |

> [!IMPORTANT]
> Make sure **Docker Desktop is started and running cleanly** before building images or running `docker compose up`, because `algoviz-sandbox-worker` mounts the Docker socket (`/var/run/docker.sock`) to spawn ephemeral `algoviz-java-runtime:21` containers for `/sandbox` and `/challenges`.

---

## How to Set Up & Run on a Local PC

### Method 1: Full-Stack Docker Compose (Recommended)

**Step 1: Clone the repository**
```bash
git clone <your-repository-url>
cd "Java-Based Bytes Algorithms"
```

**Step 2: Create your local `.env` file from `.env.example`**
- **Windows (PowerShell):**
  ```powershell
  Copy-Item .env.example .env
  ```
- **macOS / Linux / Git Bash:**
  ```bash
  cp .env.example .env
  ```
Open `.env` in your editor and check:
- **Ports:** By default, Postgres is exposed on `5432`, Redis on `6379`, Backend API on `8080`, and Frontend UI on `5173`. If `8080` or `5432` is already used on your PC, change `BACKEND_HOST_PORT` (for example `8081` or `18080`) or `POSTGRES_HOST_PORT` (for example `5433`) in `.env`.
- **Admin login credentials:** Set `ADMIN_BOOTSTRAP_EMAIL`, `ADMIN_BOOTSTRAP_USERNAME`, and `ADMIN_BOOTSTRAP_PASSWORD` (the `.env.example` template provides `admin@algoviz.local` / `algoviz_admin` / `ChangeMeAdmin123!`).
- **Gemini AI key (optional):** Paste a Gemini key into `GEMINI_API_KEY=...` if you want live LLM responses; leave it blank to run the AI Tutor cleanly in deterministic `FALLBACK` mode.

**Step 3: Build the hardened Java 21 sandbox runtime image**
*(Required once before using `/sandbox` or `/challenges`)*
```bash
docker build -f sandbox-worker/docker/runtime.Dockerfile -t algoviz-java-runtime:21 sandbox-worker/docker
```

**Step 4: Build and start all 5 application containers**
```bash
docker compose up -d --build
```
Verify all 5 services are running (`algoviz-postgres` and `algoviz-redis` show `(healthy)`):
```bash
docker compose ps
```

**Step 5: Verify the running application in your browser**
1. Open **`http://localhost:5173`** — explores the live **Interactive Trace Playground** and **14-Category Explorer** (`Nginx` internally proxies all `/api/*` requests to `algoviz-backend:8080`, regardless of your host `BACKEND_HOST_PORT`).
2. Open **`http://localhost:5173/about`** — explores the **4-Stage Architecture Pipeline** and **Sandbox Threat Defense Simulator**.
3. Check health endpoints directly:
   - UI Proxy Health: `http://localhost:5173/api/v1/health` -> `{"status":"UP",...}`
   - Public Showcase JSON: `http://localhost:5173/api/v1/public/showcase`
   - Direct Backend Health: `http://localhost:8080/api/v1/health` *(or `http://localhost:<BACKEND_HOST_PORT>/api/v1/health` if overridden in `.env`)*

**Useful Docker management commands:**
```bash
docker compose logs -f backend          # Watch Spring Boot startup, Flyway & seed logs
docker compose logs -f sandbox-worker   # Watch isolated Java sandbox jobs
docker compose stop                     # Pause containers without losing DB data
docker compose down                     # Stop and remove containers (keeps DB volumes)
docker compose down -v                  # Full reset (wipes PostgreSQL and Redis volumes)
```

---

### Method 2: Hybrid / Native Development Mode (Hot Reload)

Use this mode if you want instant Vite HMR for frontend edits or IDE debugging on Java sources while keeping PostgreSQL & Redis in Docker:

1. **Start only Postgres & Redis in Docker + build the sandbox runtime image:**
   ```bash
   cp .env.example .env   # PowerShell: Copy-Item .env.example .env
   docker compose up -d postgres redis
   docker build -f sandbox-worker/docker/runtime.Dockerfile -t algoviz-java-runtime:21 sandbox-worker/docker
   ```
   *(Make sure `SPRING_DATASOURCE_URL`, `REDIS_HOST`, and `POSTGRES_HOST_PORT` in `.env` match your local host ports, e.g. `localhost:5432` and `localhost:6379`.)*

2. **Terminal 1 — Start the Spring Boot Backend (Port `8080`):**
   - **macOS / Linux:** `cd backend && ./mvnw spring-boot:run`
   - **Windows PowerShell:** `cd backend; .\mvnw.cmd spring-boot:run`

3. **Terminal 2 — Start the Sandbox Worker:**
   - Build & run: `cd sandbox-worker && ./mvnw -B -DskipTests package && java -jar target/algoviz-sandbox-worker-0.1.0-SNAPSHOT.jar` *(or `.\mvnw.cmd` on Windows)*.

4. **Terminal 3 — Start the Vite Frontend Dev Server (Port `5173`):**
   ```bash
   cd frontend
   npm install
   npm run dev
   ```
   Open `http://localhost:5173` (Vite automatically proxies `/api` to `http://localhost:8080` per [vite.config.ts](frontend/vite.config.ts)).

---

### Environment Variables Reference (`.env`)

| Variable | Template Default (`.env.example`) | Description |
| :--- | :--- | :--- |
| `SPRING_PROFILES_ACTIVE` | `dev` | Active Spring profile (`dev`, `test`, or `prod`) |
| `POSTGRES_HOST_PORT` / `REDIS_HOST_PORT` | `5432` / `6379` | Host ports mapped to Postgres and Redis containers |
| `BACKEND_HOST_PORT` / `FRONTEND_HOST_PORT` | `8080` / `5173` | Host ports mapped to backend API and Nginx UI |
| `POSTGRES_DB` / `POSTGRES_USER` / `POSTGRES_PASSWORD` | `algoviz` / `algoviz_user` / `change_me_...` | Database name and credentials |
| `JWT_SECRET` | `change_me_local_dev_jwt_secret_...` | HS256 signing key (`>= 32` characters/bytes in production) |
| `ADMIN_BOOTSTRAP_EMAIL` | `admin@algoviz.local` | Auto-provisioned Administrator email on first startup |
| `ADMIN_BOOTSTRAP_USERNAME` | `algoviz_admin` | Auto-provisioned Administrator username (`3–50` chars `[a-zA-Z0-9_]`) |
| `ADMIN_BOOTSTRAP_PASSWORD` | `ChangeMeAdmin123!` | Auto-provisioned Administrator password (change outside local dev) |
| `GEMINI_API_KEY` / `GEMINI_MODEL` | `""` / `gemini-2.5-flash` | Server-side Gemini API key & model; empty string enables deterministic fallback |
| `AI_ENABLED` / `AI_DAILY_USER_LIMIT` / `AI_DAILY_GLOBAL_LIMIT` | `true` / `25` / `500` | Global AI feature switch and daily request quotas |
| `SANDBOX_RUNTIME_IMAGE` | `algoviz-java-runtime:21` | Hardened JDK 21 image used by `sandbox-worker` |
| `SANDBOX_COMPILE_TIMEOUT_MS` / `SANDBOX_RUN_TIMEOUT_MS` | `10000` / `3000` | Compile timeout (`10s`) and untrusted user runtime timeout (`3s`) |
| `SANDBOX_MEMORY_MB` / `SANDBOX_CPUS` / `SANDBOX_PIDS_LIMIT` | `256` / `0.5` / `64` | Container memory limit, CPU quota, and fork-bomb PID cap |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:5173,http://localhost:3000` | Comma-separated allowed browser origins |

---

## How to Log In & Use Accounts Locally

### 1. Log In as a New Student (Self-Registration)
1. Open **`http://localhost:5173/register`** (or click **Get Started** in the top navigation bar).
2. Fill in the registration rules enforced by the backend:
   - **Email:** Valid email address (e.g., `student@local.dev`)
   - **Username:** `3–50` characters matching `[a-zA-Z0-9_]` (letters, digits, underscores only)
   - **Display Name:** `2–100` characters
   - **Password:** Minimum `8` characters (max `128`)
3. Click **Create Account** -> sign in at **`http://localhost:5173/login`** using either your **Username** or **Email** plus your password.
4. Self-registered accounts always receive the **`STUDENT`** role and land in `/dashboard` (or resume any protected deep link you clicked before logging in, such as `/visualizer/bubble-sort` or `/sandbox`).

### 2. Log In as the Bootstrapped Administrator (`ADMIN`)
When `ADMIN_BOOTSTRAP_EMAIL`, `ADMIN_BOOTSTRAP_USERNAME`, and `ADMIN_BOOTSTRAP_PASSWORD` are set in `.env`, `AdminBootstrapRunner` idempotently seeds an Administrator account on startup:
1. Open **`http://localhost:5173/login`**.
2. Enter the **Username** or **Email** configured in `.env` (`.env.example` default: `algoviz_admin` or `admin@algoviz.local`) and the matching **Password** (`.env.example` default: `ChangeMeAdmin123!`).
3. Once logged in, you get full access to:
   - **`/admin` (Admin Governance Console):** Manage users, update AI quotas, view audit logs.
   - **`/instructor` (Instructor Studio):** Author/publish courses, topics, lessons, coding challenges, and MCQ quizzes.
   - All student pages (`/dashboard`, `/courses`, `/visualizer`, `/ds-lab`, `/sandbox`, `/challenges`, `/analytics`).

### 3. Provision an Instructor Account (`INSTRUCTOR`)
Instructors cannot self-register on `/register`:
1. Sign in as the **Admin** account above.
2. Open **`http://localhost:5173/admin`** and go to **User Management**.
3. Either use **Create Instructor** (calls `POST /api/v1/admin/users/instructors`) to create a fresh `INSTRUCTOR` login, or change an existing Student user's role to `INSTRUCTOR`.
4. Sign out and log back in with that Instructor's credentials at `/login` to access **`/instructor`**.

---

## Running Automated Checks & Tests Locally

> [!NOTE]
> On Windows, run `backend` Maven checks and `frontend` Vitest checks **sequentially** (not in parallel) to avoid CPU contention on parallel jsdom worker startup.

- **Backend (Spotless formatting + Checkstyle + JUnit/Mockito/MockMvc suite):**
  - Linux / macOS:
    ```bash
    cd backend && ./mvnw -B spotless:check checkstyle:check test
    ```
  - Windows PowerShell:
    ```powershell
    cd backend; .\mvnw.cmd -B spotless:check checkstyle:check test
    ```
  *(Run `./mvnw -B verify` for full Testcontainers PostgreSQL/Redis integration tests.)*

- **Sandbox Worker (Spotless + Checkstyle + JUnit security/harness tests):**
  - Linux / macOS:
    ```bash
    cd sandbox-worker && ./mvnw -B spotless:check checkstyle:check test
    ```
  - Windows PowerShell:
    ```powershell
    cd sandbox-worker; .\mvnw.cmd -B spotless:check checkstyle:check test
    ```

- **Frontend (Prettier + ESLint + TypeScript + Vitest + Production Build + Playwright E2E):**
  ```bash
  cd frontend
  npm ci
  npm run format:check
  npm run lint
  npm run typecheck
  npx vitest run --maxWorkers=4
  npm run build
  ```
  For Playwright end-to-end tests (install Chromium once if needed with `npx playwright install chromium`):
  ```bash
  npm run test:e2e
  ```

---

## Production VPS Deployment & Operations

1. Copy `.env.prod.example` to `.env.prod` (`chmod 600 .env.prod`) and populate strong unique secrets (`DOMAIN_NAME`, `POSTGRES_PASSWORD`, `REDIS_PASSWORD`, `JWT_SECRET`, `ADMIN_BOOTSTRAP_PASSWORD`, `CORS_ALLOWED_ORIGINS`).
2. Deploy with Caddy auto-HTTPS (`deploy/Caddyfile`), sandbox runtime build, pre-deploy backup, and automated smoke checks:
   ```bash
   chmod +x scripts/*.sh
   ./scripts/deploy-vps.sh
   ```
3. Automated PostgreSQL + Redis backup & disaster-recovery restore:
   ```bash
   ./scripts/backup-db.sh
   ./scripts/restore-db.sh backups/algoviz_pg_YYYYMMDD_HHMMSSZ.sql.gz
   ```
4. Live verification smoke test against any deployed URL:
   ```bash
   ./scripts/smoke-test.sh https://algoviz.example.com
   ```

---

## Common Local Troubleshooting

- **Port `8080` or `5432` already in use:** Change `BACKEND_HOST_PORT=8081` (or `18080`) and/or `POSTGRES_HOST_PORT=5433` in `.env`, then re-run `docker compose up -d`. The frontend Nginx proxy at `http://localhost:5173` automatically routes `/api/*` internally over Docker's network regardless of the host port.
- **Java Sandbox returns timeout / fails to launch container:** Ensure `algoviz-java-runtime:21` was built (`docker build -f sandbox-worker/docker/runtime.Dockerfile -t algoviz-java-runtime:21 sandbox-worker/docker`) and Docker Desktop / Docker daemon is running.
- **`algoviz_admin` password change didn't take effect after `.env` edit:** `AdminBootstrapRunner` only creates the admin user if neither the email nor username exists yet. Either update the password via `/settings/profile` while logged in, change `ADMIN_BOOTSTRAP_USERNAME`/`EMAIL`, or run `docker compose down -v` and bring the stack back up cleanly.
- **Vitest 5000ms first-test timeout on multi-core Windows:** Use `npx vitest run --maxWorkers=4` to keep parallel jsdom startup within the 5-second test budget.

---

## Documentation Index

- **Planning & Specs:** [PROJECT_DEFINITION.md](docs/PROJECT_DEFINITION.md), [PROJECT_ABSTRACT.md](docs/PROJECT_ABSTRACT.md), [PROJECT_SCOPE.md](docs/PROJECT_SCOPE.md), [SRS.md](docs/SRS.md), [PROJECT_PLAN.md](docs/PROJECT_PLAN.md), [FEASIBILITY_REPORT.md](docs/FEASIBILITY_REPORT.md)
- **Architecture & Contracts:** [ARCHITECTURE.md](docs/ARCHITECTURE.md), [ARCHITECTURE_DIAGRAMS.md](docs/ARCHITECTURE_DIAGRAMS.md), [MODULE_SPECIFICATIONS.md](docs/MODULE_SPECIFICATIONS.md), [TECHNICAL_DECISIONS.md](docs/TECHNICAL_DECISIONS.md), [DATABASE_DESIGN.md](docs/DATABASE_DESIGN.md), [ER_DIAGRAM.md](docs/ER_DIAGRAM.md), [API_SPECIFICATION.yaml](docs/API_SPECIFICATION.yaml), [DESIGN_SYSTEM.md](docs/DESIGN_SYSTEM.md), [SCREEN_SPECIFICATIONS.md](docs/SCREEN_SPECIFICATIONS.md), [USE_CASES.md](docs/USE_CASES.md), [WORKFLOWS.md](docs/WORKFLOWS.md)
- **QA, Security & Benchmarking:** [TEST_REPORT.md](docs/TEST_REPORT.md), [SECURITY_VALIDATION_REPORT.md](docs/SECURITY_VALIDATION_REPORT.md), [PERFORMANCE_BENCHMARK_REPORT.md](docs/PERFORMANCE_BENCHMARK_REPORT.md)
- **Manuals & Capstone Delivery:** [USER_MANUAL.md](docs/USER_MANUAL.md), [TECHNICAL_REFERENCE.md](docs/TECHNICAL_REFERENCE.md), [CAPSTONE_FINAL_REPORT.md](docs/CAPSTONE_FINAL_REPORT.md), [PRESENTATION_OUTLINE.md](docs/PRESENTATION_OUTLINE.md)
