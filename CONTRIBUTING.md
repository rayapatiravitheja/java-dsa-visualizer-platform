# Contributing to AlgoViz Java

## Sequential Development Workflow

AlgoViz Java follows an 18-step, 8-phase engineering roadmap. Before modifying modules:
1. Read the governing design docs in `docs/` (`SRS.md`, `MODULE_SPECIFICATIONS.md`, `DATABASE_DESIGN.md`, `API_SPECIFICATION.yaml`, `DESIGN_SYSTEM.md`).
2. Respect modular monolith boundaries—cross-module calls must use explicit `@Service` interfaces and DTOs, never direct cross-module repository imports.
3. Never execute untrusted user Java code inside the `backend` JVM; all user execution goes through `sandbox-worker` and restricted Docker containers.
4. Never commit `.env` files, API keys, or secrets.

## Code Style & Quality Gates

- **Java (`backend/`, `sandbox-worker/`):**
  - Target Java 21 (`--release 21`).
  - Format with Spotless (`./mvnw spotless:apply` / `./mvnw spotless:check`).
  - Write JUnit 5 + Mockito unit tests and Testcontainers integration tests (`@Tag("integration")`) for persistence/security behaviors.
- **TypeScript / React (`frontend/`):**
  - Strict TypeScript (`tsc --noEmit`).
  - Lint with ESLint (`npm run lint`) and format with Prettier (`npm run format:check`).
  - Write Vitest unit/component tests (`npm test`) and Playwright E2E specs for critical flows.
- **Database Migrations:**
  - Flyway migrations live in `backend/src/main/resources/db/migration/` using `V<N>__<description>.sql`.
  - Never modify an already-committed Flyway migration; create a new incremental version instead.
