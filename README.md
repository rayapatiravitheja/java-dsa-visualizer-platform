# AlgoViz Java

**AI-Powered Interactive Java Data Structures and Algorithms Learning Platform**

AlgoViz Java is an interactive full-stack educational web application teaching Java-based Data Structures and Algorithms through synchronized step-by-step algorithm visualizations (**209 algorithms across 14 categories, including 39 live interactive traces**), an isolated Docker-based Java 21 execution sandbox, a context-aware Gemini AI tutor with RAG grounding (**212 curriculum/catalog knowledge docs**) and graceful fallback, structured coding/MCQ practice (**3 progression courses, 21 lessons, 11 challenges, 8 quizzes**), and learning analytics.

## Tech Stack

- **Frontend:** React 19, TypeScript, Vite, Tailwind CSS, shadcn/ui, Framer Motion, D3.js / SVG, Monaco Editor
- **Backend:** Java 21, Spring Boot 3 (Modular Monolith), Spring Security, Flyway
- **Data & Cache:** PostgreSQL 16, Redis 7
- **AI Layer:** Gemini API via backend provider abstraction (`AiTutorProvider`) with configurable quotas, caching, and deterministic fallback
- **Sandbox:** Isolated `sandbox-worker` launching non-root, `--network=none`, `--cap-drop=ALL`, seccomp-confined, resource-limited JDK 21 Docker containers
- **Testing & CI:** JUnit 5, Mockito, Testcontainers, Vitest, Playwright, GitHub Actions

## Repository Structure

```text
.
├── docs/                      # SRS, Architecture, DB, OpenAPI, QA/Security/Benchmark reports, Manuals & Capstone Report
├── backend/                   # Java 21 / Spring Boot 3 modular monolith + Flyway (21 tables)
├── frontend/                  # React 19 + TypeScript + Vite SPA + Playwright E2E
├── sandbox-worker/            # Isolated Java 21 execution worker, seccomp-jvm21.json & runtime.Dockerfile
├── deploy/                    # Production reverse proxy config (Caddyfile)
├── scripts/                   # VPS deploy, backup, restore & smoke-test scripts
├── .github/workflows/         # CI/CD pipelines (backend, sandbox-worker, frontend)
├── docker-compose.yml         # Local full-stack development environment
├── docker-compose.prod.yml    # Hardened HTTPS production stack (Caddy + internal/edge isolation)
├── .env.example               # Local environment variable template
└── .env.prod.example          # Production environment variable template (no real secrets)
```

## Quick Start (Local Development)

1. Copy `.env.example` to `.env` and fill in local values.
2. Build the hardened Java 21 sandbox runtime image:
   ```bash
   docker build -f sandbox-worker/docker/runtime.Dockerfile -t algoviz-java-runtime:21 sandbox-worker/docker
   ```
3. Start PostgreSQL, Redis, backend, sandbox-worker, and frontend:
   ```bash
   docker compose up --build
   ```
4. Open `http://localhost:5173` (Nginx proxies `/api/v1` internally; if host port `8080`/`8081` is occupied, set `BACKEND_HOST_PORT=18080` before `docker compose up`) and verify backend health:
   - `GET http://localhost:8080/api/v1/health` (or `http://localhost:5173/api/v1/health`, or `:18080` if overridden)
   - `GET http://localhost:8080/actuator/health` (or `:18080` if overridden)

## Production VPS Deployment & Operations

1. Copy `.env.prod.example` to `.env.prod` (`chmod 600 .env.prod`) and populate strong unique secrets (`DOMAIN_NAME`, `POSTGRES_PASSWORD`, `REDIS_PASSWORD`, `JWT_SECRET`, `ADMIN_BOOTSTRAP_PASSWORD`, `CORS_ALLOWED_ORIGINS`).
2. Deploy with Caddy auto-HTTPS, sandbox runtime build, pre-deploy backup, and automated smoke checks:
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

## Running Checks Locally

- **Backend:** `cd backend && ./mvnw -B spotless:check checkstyle:check test` *(or `.\mvnw.cmd` on Windows; `./mvnw -B verify` for Testcontainers)*
- **Sandbox Worker:** `cd sandbox-worker && ./mvnw -B spotless:check checkstyle:check test`
- **Frontend:** `cd frontend && npm run lint && npm run format:check && npm run typecheck && npm test && npm run build && npm run test:e2e`

## Documentation Index

- **Planning & Specs:** [PROJECT_DEFINITION.md](docs/PROJECT_DEFINITION.md), [SRS.md](docs/SRS.md), [PROJECT_PLAN.md](docs/PROJECT_PLAN.md)
- **Architecture & Contracts:** [ARCHITECTURE.md](docs/ARCHITECTURE.md), [TECHNICAL_DECISIONS.md](docs/TECHNICAL_DECISIONS.md), [DATABASE_DESIGN.md](docs/DATABASE_DESIGN.md), [API_SPECIFICATION.yaml](docs/API_SPECIFICATION.yaml), [DESIGN_SYSTEM.md](docs/DESIGN_SYSTEM.md)
- **QA, Security & Benchmarking:** [TEST_REPORT.md](docs/TEST_REPORT.md), [SECURITY_VALIDATION_REPORT.md](docs/SECURITY_VALIDATION_REPORT.md), [PERFORMANCE_BENCHMARK_REPORT.md](docs/PERFORMANCE_BENCHMARK_REPORT.md)
- **Manuals & Capstone Delivery:** [USER_MANUAL.md](docs/USER_MANUAL.md), [TECHNICAL_REFERENCE.md](docs/TECHNICAL_REFERENCE.md), [CAPSTONE_FINAL_REPORT.md](docs/CAPSTONE_FINAL_REPORT.md), [PRESENTATION_OUTLINE.md](docs/PRESENTATION_OUTLINE.md)
