# AlgoViz Java — Technical Reference & Operations Runbook

**Document ID:** AVJ-DOC-21  
**Version:** 1.0  
**Date:** 2026-12-09  
**Project:** AlgoViz Java – AI-Powered Interactive Java Data Structures and Algorithms Learning Platform  
**Author:** Individual Capstone Developer  
**Target Audience:** Software Engineers, Capstone Reviewers, DevOps / VPS Administrators

---

## 1. System Topology & Runtime Architecture

AlgoViz Java is architected as a **4-component containerized stack** fronted by a reverse proxy in production (`ADR-002`):

```text
Internet / Browser (HTTPS 443)
        │
        ▼
  [ algoviz-caddy ] (caddy:2-alpine, HTTP/3 + auto-TLS)
     ├── /api/* & /actuator/health ──▶ [ algoviz-backend ] (Java 21 / Spring Boot 3.5.3)
     └── /* (SPA static assets)     ──▶ [ algoviz-frontend ] (Nginx 1.27 Alpine + React 19 bundle)
                                                │
           algoviz-internal (bridge, internal)  │
        ┌───────────────────────────────────────┴───────────────────┐
        ▼                                                           ▼
[ algoviz-postgres ] (PostgreSQL 16)                     [ algoviz-redis ] (Redis 7 AOF)
                                                                    ▲
                                                                    │ BLPOP / LPUSH
                                                         [ algoviz-sandbox-worker ]
                                                                    │ docker run (sibling)
                                                                    ▼
                                                     [ algoviz-java-runtime:21 ]
                                                     (--network=none, --read-only,
                                                      --user 10001:10001, --cap-drop=ALL,
                                                      seccomp-jvm21.json, cgroups)
```

### Network Segmentation (`docker-compose.prod.yml`)
- **`algoviz-edge`:** Houses `caddy`, `frontend`, and `backend`. Only `caddy` binds public host ports (`80`, `443`, `443/udp`).
- **`algoviz-internal` (`internal: true`):** Houses `postgres`, `redis`, `sandbox-worker`, and `backend`. No outbound internet access or host-published ports (`5432`, `6379`, `8080` stay unexposed in production).

---

## 2. Repository Layout & Module Inventory

| Path | Role | Key Implementation Details |
| :--- | :--- | :--- |
| `backend/` | Spring Boot 3.5.3 Modular Monolith (Java 21) | 12 domain/infra packages under `com.algoviz.*`: `core`, `user`, `auth`, `learning`, `algorithm`, `execution`, `practice`, `ai`, `analytics`, `gamification`, `instructor`, `admin` |
| `sandbox-worker/` | Isolated Java 21 Code Runner (`algoviz-sandbox-worker`) | Polls Redis `queue:sandbox:jobs`, invokes sibling ephemeral containers (`docker run`) with `seccomp-jvm21.json` + [TrustedChallengeEvaluator.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/sandbox-worker/src/main/java/com/algoviz/sandbox/TrustedChallengeEvaluator.java), publishes results to `queue:sandbox:results` |
| `frontend/` | React 19 + TypeScript + Vite SPA | Feature modules under `frontend/src/features/`: `public`, `auth`, `dashboard`, `learning`, `visualizer`, `sandbox`, `practice`, `ai-tutor`, `analytics`, `instructor`, `admin`, plus `shared/` UI & theme primitives |
| `deploy/` | Reverse Proxy Config | [Caddyfile](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/deploy/Caddyfile) with Let's Encrypt auto-TLS, strict security headers, and `flush_interval -1` for SSE |
| `scripts/` | Production Operations Scripts | [deploy-vps.sh](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/scripts/deploy-vps.sh), [backup-db.sh](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/scripts/backup-db.sh), [restore-db.sh](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/scripts/restore-db.sh), [smoke-test.sh](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/scripts/smoke-test.sh) |
| `docs/` | Engineering Documentation (`AVJ-DOC-01..23`) | SRS, Architecture, DB/ER Design, OpenAPI 3.0.3 contract, QA/Security/Benchmark reports, User Manual, Capstone Report |

---

## 3. Database & Caching Reference

### 3.1 PostgreSQL 16 + Flyway (`V1__init_schema.sql`)
- Schema management runs deterministically via Flyway ([V1__init_schema.sql](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/main/resources/db/migration/V1__init_schema.sql)) with Hibernate `ddl-auto: validate`.
- **21 Tables across 3NF core entities and scoped JSONB snapshots:**
  - Identity & Governance: `users`, `audit_logs`
  - Curriculum & RAG: `courses`, `topics`, `lessons`, `lesson_completions`, `rag_knowledge_chunks` *(indexed via GIN `idx_rag_chunks_fts` over `tsvector`)*
  - Visualizer Metadata: `algorithms`
  - Sandbox & Practice: `coding_challenges`, `challenge_test_cases`, `execution_jobs`, `challenge_submissions`, `code_drafts`, `quizzes`, `quiz_questions`, `quiz_attempts`
  - AI Telemetry & Quota: `ai_quota_config`, `ai_usage_logs`
  - Gamification: `user_gamification_stats`, `badges`, `user_badges`
- **Startup Seeders (`@Profile("!test")`):**
  - `@Order(1)` Admin bootstrap (`ADMIN_BOOTSTRAP_*`), idempotent if email exists.
  - `@Order(2)` [CurriculumSeedRunner.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/main/java/com/algoviz/learning/seed/CurriculumSeedRunner.java): 16 algorithms, 1 course (`java-dsa-foundations`), 2 topics, 3 lessons, 2 challenges, 2 MCQ quizzes, and 17 curriculum RAG documents from `backend/src/main/resources/curriculum/rag/*.md`.
  - `@Order(3)` [GamificationSeedRunner.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/main/java/com/algoviz/gamification/seed/GamificationSeedRunner.java): 8 idempotent achievement badges.

### 3.2 Redis 7 Keyspace Conventions
- **Authentication & Rate Limiting:** Refresh token records and per-user/IP sliding/window rate counters (`rl:*`).
- **Read-Through Caching:** Published courses (`lms:course:*`), computed algorithm traces (`viz:trace:*`), and normalized AI tutor responses (`ai:cache:*`), evicted automatically on curriculum publish mutations (`InstructorServiceImpl`).
- **Execution Queue & Job Telemetry:** Job dispatch list (`queue:sandbox:jobs`), worker completion list (`queue:sandbox:results`), and transient job status hashes (`exec:job:{jobId}`, 1800 s TTL).
- **AI Quotas:** Daily per-user and global invocation counters (`ai:quota:*`).

---

## 4. Hardened Sandbox Worker Internals (`sandbox-worker/`)

- **Container Invocation ([DockerCommandBuilder.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/sandbox-worker/src/main/java/com/algoviz/sandbox/DockerCommandBuilder.java)):**
  Spawns `docker run --rm` against `algoviz-java-runtime:21` ([runtime.Dockerfile](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/sandbox-worker/docker/runtime.Dockerfile)) with `--user 10001:10001`, `--network=none`, `--cap-drop=ALL`, `--security-opt=no-new-privileges:true`, `--security-opt=seccomp=/app/seccomp-jvm21.json`, `--read-only`, `--tmpfs /work:rw,nosuid,nodev,size=32m,uid=10001,gid=10001`, `--tmpfs /tmp:rw,noexec,nosuid,nodev,size=16m,uid=10001,gid=10001`, clamped memory (`<= 512m`), CPU (`0.5`), and PIDs (`64`).
- **Trusted Grading Boundary ([TrustedChallengeEvaluator.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/sandbox-worker/src/main/java/com/algoviz/sandbox/TrustedChallengeEvaluator.java)):**
  - Expected outputs and hidden test definitions remain outside container `stdin`/filesystem.
  - A fresh CSPRNG `nonce` is generated per job and stored exclusively inside `_AlgoVizRunner.main(...)` as a local variable (unreachable via `Class.getDeclaredFields()` reflection probes).
  - Standard output (`System.out`) is redirected to `PrintStream.nullOutputStream()` prior to invoking student code so arbitrary prints cannot spoof `__AV_CASE__` or `__AV_END__` delimiters.
  - Missing sentinel markers (e.g., due to `System.exit(0)`) map deterministically to `SECURITY_VIOLATION`.

---

## 5. AI Tutor Architecture & Resilience (`com.algoviz.ai`)

- **Timeout & Circuit Breaker (`AiHttpConfig` + [GeminiAiTutorProvider.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/main/java/com/algoviz/ai/service/GeminiAiTutorProvider.java)):** 3 s connect timeout, 15 s read timeout; upstream HTTP `429` or transient transport errors open a timed cooldown circuit breaker that automatically falls back rather than cascading latency.
- **Prompt Defense & Non-Spoiler Gate ([AiTutorServiceImpl.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/main/java/com/algoviz/ai/service/AiTutorServiceImpl.java)):** Scrubs control bytes, role overrides (`System:`), backtick fences, and XML escape tags before wrapping student inputs inside `<untrusted_student_input>`, `<untrusted_student_code>`, and `<untrusted_compiler_output>`. In `HINT` mode, full `Solution` implementations or multi-line Java method bodies are redacted post-generation (`[code withheld in Hint mode...]`).
- **Deterministic Fallback ([FallbackAiTutorProvider.java](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/backend/src/main/java/com/algoviz/ai/service/FallbackAiTutorProvider.java)):** Serves topic-aware guidance grounded in retrieved PostgreSQL FTS curriculum chunks whenever Gemini is disabled, unconfigured, rate-limited, or daily user/global quotas are reached.

---

## 6. Local Development & CI Checks

### Prerequisites
- Java 21 (Temurin JDK 21)
- Node.js 22+ & npm
- Docker Engine + Docker Compose v2

### Local Stack Commands
```bash
cp .env.example .env
docker build -f sandbox-worker/docker/runtime.Dockerfile -t algoviz-java-runtime:21 sandbox-worker/docker
docker compose up --build
```

### Verification Suite Commands
```bash
# Backend static checks, unit & contract/benchmark suite
cd backend && ./mvnw -B spotless:check checkstyle:check test

# Full verification including @Tag("integration") Testcontainers (requires Docker daemon)
cd backend && ./mvnw -B verify

# Sandbox Worker formatting, Checkstyle & adversarial security tests
cd sandbox-worker && ./mvnw -B spotless:check checkstyle:check test

# Frontend checks, unit tests, production build & Chromium E2E
cd frontend && npm run lint && npm run format:check && npm run typecheck && npm test && npm run build && npm run test:e2e
```

Continuous integration runs all three pipelines automatically via [.github/workflows/ci.yml](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/.github/workflows/ci.yml) on push/PR to `main`.

---

## 7. Production VPS Deployment & Backup Runbook

### 7.1 Initial VPS Provisioning
1. Point your DNS `A`/`AAAA` record (e.g., `algoviz.example.com`) to the Linux VPS public IPv4/IPv6 address and allow inbound TCP `80`, `443` (and UDP `443` for HTTP/3).
2. Install Docker Engine and the Compose v2 plugin (`docker compose version`), then ensure all shell scripts are executable:
   ```bash
   chmod +x scripts/*.sh
   ```
3. Configure production environment variables (generate unique random secrets first, e.g., `openssl rand -base64 48`):
   ```bash
   cp .env.prod.example .env.prod
   chmod 600 .env.prod
   # Edit .env.prod — replace DOMAIN_NAME, POSTGRES_PASSWORD, REDIS_PASSWORD, JWT_SECRET,
   # ADMIN_BOOTSTRAP_PASSWORD, CORS_ALLOWED_ORIGINS, and optional GEMINI_API_KEY
   ```

### 7.2 Deploy & Run Automated Smoke Tests
```bash
./scripts/deploy-vps.sh
```
This script:
1. Validates `.env.prod` has no unreplaced placeholders and runs `docker compose -f docker-compose.prod.yml --env-file .env.prod config -q`.
2. Builds the hardened `algoviz-java-runtime:21` image.
3. Executes a pre-deploy PostgreSQL/Redis backup if `algoviz-postgres` is already running.
4. Builds and starts `postgres`, `redis`, `backend` (`SPRING_PROFILES_ACTIVE=prod`), `sandbox-worker`, `frontend`, and `caddy`.
5. Polls `/actuator/health` until `UP` and runs `./scripts/smoke-test.sh` verifying health endpoints, `prod` detail redaction, registration/login, seeded curriculum, RBAC `403`, Bubble Sort trace generation, and live Java 21 sandbox execution.

### 7.3 Automated Backups (`cron`) & Disaster Recovery Restore
Schedule nightly backups via `crontab -e`:
```cron
0 2 * * * cd /opt/algoviz-java && /opt/algoviz-java/scripts/backup-db.sh >> /var/log/algoviz-backup.log 2>&1
```
Backups (`algoviz_pg_<UTC>.sql.gz` + `.sha256` checksum and `algoviz_redis_<UTC>.rdb`) are stored under `BACKUP_DIR` (`./backups` by default) with `14`-day automatic retention (`BACKUP_RETENTION_DAYS`).

To restore PostgreSQL from a backup archive cleanly:
```bash
./scripts/restore-db.sh backups/algoviz_pg_20261209_020000Z.sql.gz
./scripts/smoke-test.sh https://algoviz.example.com
```

### 7.4 Troubleshooting Checklist
- **Caddy TLS certificate failure:** Verify TCP `80`/`443` firewall rules and DNS resolution; for local IP-only staging without DNS, set `DOMAIN_NAME=:80` and `CORS_ALLOWED_ORIGINS=http://<vps-ip>` in `.env.prod`.
- **Sandbox jobs stuck in `QUEUED`:** Check `docker logs algoviz-sandbox-worker` and confirm `/var/run/docker.sock` is accessible and `algoviz-java-runtime:21` exists (`docker images algoviz-java-runtime`).
- **AI Tutor staying in `Fallback Mode`:** Confirm `AI_ENABLED=true`, valid server-side `GEMINI_API_KEY`, outbound HTTPS to `generativelanguage.googleapis.com`, and sufficient remaining daily quotas in Admin Console (`/admin`).
