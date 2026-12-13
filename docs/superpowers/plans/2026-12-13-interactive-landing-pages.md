# Interactive Public Landing & Architecture Pages Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use `superpowers:subagent-driven-development` to implement cleanly inside an isolated worktree.

**Goal:** Redesign `/` (`LandingPage`) and `/about` (`AboutPage`) with a safe public showcase & trace-preview backend API, live multi-paradigm playground, 14-category deep-link explorer, interactive `/about` architecture & sandbox defense simulator, and auth-aware quick-launch navigation.

---

### Task 1: Public Showcase & Trace Preview Backend API + OpenAPI Contract

**Files:**
- Modify: `backend/src/main/java/com/algoviz/core/config/SecurityConfig.java`
- Create: `backend/src/main/java/com/algoviz/core/web/PublicShowcaseController.java`
- Modify: `backend/src/main/java/com/algoviz/learning/api/LearningModuleService.java` & `LearningServiceImpl.java` (public read-only published course & RAG count helper, no PII)
- Modify: `backend/src/main/java/com/algoviz/practice/api/PracticeModuleService.java` & `PracticeServiceImpl.java` (published challenge count helper, or repository counts cleanly injected via module services!)
- Modify: `docs/API_SPECIFICATION.yaml`
- Modify: `frontend/src/types/api.ts`
- Create: `backend/src/test/java/com/algoviz/core/web/PublicShowcaseControllerTest.java`

- [ ] **Step 1: Add module-safe count/summary methods (`LearningModuleService`, `PracticeModuleService`) preserving modular monolith boundaries**
- [ ] **Step 2: Permit `GET /api/v1/public/showcase` & `POST /api/v1/public/trace-preview` in `SecurityConfig` and implement `PublicShowcaseController` (strict 4-slug allowlist on `/trace-preview`)**
- [ ] **Step 3: Sync `docs/API_SPECIFICATION.yaml` and `frontend/src/types/api.ts`, add controller/security tests, and run `backend` `spotless:check checkstyle:check test`**

---

### Task 2: Shared `PublicNavbar` + Fallback Showcase Data & Auth Redirect Preservation

**Files:**
- Create: `frontend/src/features/public/PublicNavbar.tsx`
- Create: `frontend/src/features/public/publicShowcaseData.ts` (deterministic fallback showcase metrics + offline fallback trace previews for all 4 playground algorithms so offline/mocked renders never error)
- Modify: `frontend/src/features/public/PublicNavbar.test.tsx` (or inside `App.test.tsx`) & `frontend/src/features/auth/LoginPage.tsx` (check if `/login` honors `location.state?.from` post-login redirect so public deep-links to `/visualizer/:slug` land right back on the chosen algorithm!)

- [ ] **Step 1: Build `PublicNavbar.tsx` with `API: UP`, Theme Toggle, `/` vs `/about` tabs, and Auth-Aware Quick Launch Bar**
- [ ] **Step 2: Create `publicShowcaseData.ts` fallback snapshots & verify `/login` redirect target behavior (`LoginPage.tsx`)**

---

### Task 3: Redesign `/` (`LandingPage.tsx`) with Live Multi-Paradigm Playground & 14-Category Explorer

**Files:**
- Modify: `frontend/src/features/public/LandingPage.tsx`
- Create: `frontend/src/features/public/PublicTracePlayground.tsx` (4-tab live runner reusing `ArrayBarRenderer`, `StringPatternRenderer`, `DpGridRenderer`, `BacktrackingBoardRenderer`)
- Modify: `frontend/src/features/public/LandingPage.tsx` (Compiler-Trace blueprint styling + Hero telemetry + `PublicTracePlayground` + 14-Category Directory Explorer + Capability strip)
- Modify: `frontend/src/App.test.tsx` & `frontend/e2e/algoviz-e2e.spec.ts`

- [ ] **Step 1: Implement `PublicTracePlayground.tsx` supporting live `/api/v1/public/trace-preview` calls, custom parameter inputs, and Play/Step/Reset playback**
- [ ] **Step 2: Rebuild `LandingPage.tsx` integrating `PublicNavbar`, live showcase stats, `PublicTracePlayground`, interactive 14-category catalog preview with deep-links (`/visualizer/:slug`), and capability strip**
- [ ] **Step 3: Expand `App.test.tsx` and Playwright `algoviz-e2e.spec.ts` to test interactive playground switching, category filtering, auth-aware CTA rendering, and existing landing invariants**

---

### Task 4: Redesign `/about` (`AboutPage.tsx`) Interactive Architecture & Sandbox Defense Explorer

**Files:**
- Modify: `frontend/src/features/public/AboutPage.tsx`
- Modify: `frontend/src/App.test.tsx` & `frontend/e2e/algoviz-e2e.spec.ts`

- [ ] **Step 1: Rebuild `AboutPage.tsx` sharing `PublicNavbar`, with interactive 4-stage pipeline inspector, interactive Sandbox Threat Defense simulator (5 attack scenarios), and live 3-course progression summary**
- [ ] **Step 2: Add Vitest & Playwright tests covering interactive stage selection and threat scenario toggling on `/about`**

---

### Task 5: Docs Sync, Full Suites, Docker Rebuild & Live Browser Verification

**Files:**
- Modify: `docs/USER_MANUAL.md` & `docs/TEST_REPORT.md`

- [ ] **Step 1: Run full `backend/`, `sandbox-worker/`, and `frontend/` verification pipelines (`spotless`, `checkstyle`, `prettier`, `eslint`, `tsc`, `vitest`, `vite build`, `playwright`)**
- [ ] **Step 2: Rebuild Docker Compose (`backend` + `frontend`), verify `/api/v1/public/showcase` & `/api/v1/public/trace-preview` live, and verify `/` & `/about` interactively in real Chrome via `browser` subagent**
- [ ] **Step 3: Sync `docs/USER_MANUAL.md` and `docs/TEST_REPORT.md` with updated counts and screenshots/observations**
