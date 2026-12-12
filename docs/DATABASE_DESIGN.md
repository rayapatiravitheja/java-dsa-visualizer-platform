# AlgoViz Java — Database Design Specification

**Document ID:** AVJ-DOC-13  
**Version:** 1.0  
**Date:** 2026-12-05  
**Target Engine:** PostgreSQL 16 + Flyway *(actual `.sql` migrations deferred to Step 10)*  
**Project:** AlgoViz Java – AI-Powered Interactive Java Data Structures and Algorithms Learning Platform  
**Author:** Individual Capstone Developer  
**Status:** Approved & Implemented (Step 7 Baseline; Migrated in Step 10 `V1__init_schema.sql`)  

---

## 1. Purpose & Scope

This document defines the complete relational database design for **AlgoViz Java**, derived from [MODULE_SPECIFICATIONS.md](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/docs/MODULE_SPECIFICATIONS.md) and [TECHNICAL_DECISIONS.md](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/docs/TECHNICAL_DECISIONS.md). Per the approved roadmap revision, **Step 7 produces documentation and the validated ER model only**; actual Flyway `.sql` migration scripts (`backend/src/main/resources/db/migration/`) will be created in **Step 10**.

---

## 2. Design Principles & Normalization Strategy

- **Primary Keys:** `UUID` (`gen_random_uuid()`) across all domain entities to prevent sequential ID enumeration (IDOR hardening) and simplify safe client/API references.
- **Normalization (3NF + Pragmatic JSONB):**
  - Core relational entities (`users`, `courses`, `topics`, `lessons`, `coding_challenges`, `challenge_test_cases`, `execution_jobs`, `challenge_submissions`, `quizzes`, `quiz_attempts`, `audit_logs`) strictly follow **Third Normal Form (3NF)** to eliminate update anomalies and preserve referential integrity.
  - Strictly bounded semi-structured attributes (`quiz_questions.options_json`, `execution_jobs.verdict_summary_json`, `rag_knowledge_chunks.metadata_json`, `audit_logs.details_json`) use PostgreSQL `JSONB` with application-level DTO validation so schema churn stays low without duplicating child lookup tables for static option lists or log snapshots.
  - Derived analytics (e.g., topic mastery %, solved challenge counts) are computed from authoritative completion/submission/attempt tables rather than stored redundantly in P0/P1, avoiding drift.
- **Audit Fields:**
  - Mutable domain tables include `created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()` and `updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()`.
  - Authored curriculum tables (`courses`, `lessons`, `coding_challenges`, `quizzes`) additionally include `created_by UUID REFERENCES users(id)`.
  - Append-only log tables (`ai_usage_logs`, `audit_logs`) store immutable `created_at` without `updated_at`.
- **Naming Conventions:** `snake_case` plural table names, explicit constraint names (`pk_*`, `fk_*`, `uq_*`, `chk_*`, `idx_*`), `VARCHAR`/`TEXT` over `CHAR`, `TIMESTAMPTZ` for all timestamps (UTC).

---

## 3. Complete Entity & Table Specifications

### 3.1 Identity & Access (`user`, `auth` — `[P0]`)

#### Table: `users`
| Column | Type | Constraints | Notes |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | `PK` | User primary key |
| `email` | `VARCHAR(255)` | `NOT NULL`, `UNIQUE (uq_users_email)` | Normalized lowercase email |
| `username` | `VARCHAR(50)` | `NOT NULL`, `UNIQUE (uq_users_username)` | Alphanumeric/underscore handle |
| `password_hash` | `VARCHAR(100)` | `NOT NULL` | BCrypt hash (cost >= 10) |
| `display_name` | `VARCHAR(100)` | `NOT NULL` | Public display name |
| `bio` | `TEXT` | `NULL` | Optional learner bio |
| `role` | `VARCHAR(20)` | `NOT NULL`, `CHECK (role IN ('STUDENT','INSTRUCTOR','ADMIN'))` | Default `'STUDENT'` |
| `active` | `BOOLEAN` | `NOT NULL DEFAULT TRUE` | Suspension flag (`false` revokes sessions) |
| `theme_preference` | `VARCHAR(10)` | `NOT NULL DEFAULT 'SYSTEM'`, `CHECK (theme_preference IN ('LIGHT','DARK','SYSTEM'))` | UI theme preference |
| `daily_goal_minutes` | `INTEGER` | `NOT NULL DEFAULT 30`, `CHECK (daily_goal_minutes BETWEEN 5 AND 480)` | Study target |
| `leaderboard_opt_in` | `BOOLEAN` | `NOT NULL DEFAULT FALSE` | P2 gamification opt-in |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL DEFAULT NOW()` | Audit created |
| `updated_at` | `TIMESTAMPTZ` | `NOT NULL DEFAULT NOW()` | Audit updated |

- **Indexes:** `uq_users_email` (unique), `uq_users_username` (unique), `idx_users_role_active (role, active)`.

---

### 3.2 Curriculum, Lessons, Algorithms & RAG (`learning`, `algorithm` — `[P0/P1/P2]`)

#### Table: `courses`
| Column | Type | Constraints | Notes |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | `PK` | Course ID |
| `slug` | `VARCHAR(100)` | `NOT NULL`, `UNIQUE (uq_courses_slug)` | URL identifier |
| `title` | `VARCHAR(200)` | `NOT NULL` | Course title |
| `description` | `TEXT` | `NOT NULL` | Course summary |
| `difficulty` | `VARCHAR(20)` | `NOT NULL`, `CHECK (difficulty IN ('BEGINNER','INTERMEDIATE','ADVANCED'))` | Target level |
| `sort_order` | `INTEGER` | `NOT NULL DEFAULT 0` | Display ordering |
| `status` | `VARCHAR(20)` | `NOT NULL DEFAULT 'DRAFT'`, `CHECK (status IN ('DRAFT','PUBLISHED'))` | Publish gate (`BR-006`) |
| `created_by` | `UUID` | `FK -> users(id) ON DELETE SET NULL` | Author (`NULL` for system seed) |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL DEFAULT NOW()` | Audit created |
| `updated_at` | `TIMESTAMPTZ` | `NOT NULL DEFAULT NOW()` | Audit updated |

- **Indexes:** `idx_courses_status_order (status, sort_order)`.

#### Table: `topics`
| Column | Type | Constraints | Notes |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | `PK` | Topic ID |
| `course_id` | `UUID` | `NOT NULL`, `FK -> courses(id) ON DELETE CASCADE` | Parent course |
| `slug` | `VARCHAR(100)` | `NOT NULL`, `UNIQUE (uq_topics_slug)` | URL identifier |
| `title` | `VARCHAR(200)` | `NOT NULL` | Topic title |
| `description` | `TEXT` | `NOT NULL` | Summary |
| `sort_order` | `INTEGER` | `NOT NULL DEFAULT 0` | Order within course |
| `status` | `VARCHAR(20)` | `NOT NULL DEFAULT 'DRAFT'`, `CHECK (status IN ('DRAFT','PUBLISHED'))` | Publish status |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL DEFAULT NOW()` | Audit created |
| `updated_at` | `TIMESTAMPTZ` | `NOT NULL DEFAULT NOW()` | Audit updated |

- **Indexes:** `idx_topics_course_order (course_id, sort_order, status)`.

#### Table: `lessons`
| Column | Type | Constraints | Notes |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | `PK` | Lesson ID |
| `topic_id` | `UUID` | `NOT NULL`, `FK -> topics(id) ON DELETE CASCADE` | Parent topic |
| `slug` | `VARCHAR(120)` | `NOT NULL`, `UNIQUE (uq_lessons_slug)` | URL identifier |
| `title` | `VARCHAR(200)` | `NOT NULL` | Lesson title |
| `content_markdown` | `TEXT` | `NOT NULL` | Conceptual explanation |
| `time_complexity` | `VARCHAR(100)` | `NULL` | e.g., `O(n^2) worst, O(n) best` |
| `space_complexity` | `VARCHAR(100)` | `NULL` | e.g., `O(1)` |
| `reference_java_code` | `TEXT` | `NOT NULL` | Canonical Java 21 snippet |
| `linked_algorithm_slug` | `VARCHAR(100)` | `NULL`, `FK -> algorithms(slug) ON DELETE SET NULL` | Optional linked visualizer |
| `sort_order` | `INTEGER` | `NOT NULL DEFAULT 0` | Order within topic |
| `status` | `VARCHAR(20)` | `NOT NULL DEFAULT 'DRAFT'`, `CHECK (status IN ('DRAFT','PUBLISHED'))` | Publish status |
| `created_by` | `UUID` | `FK -> users(id) ON DELETE SET NULL` | Author |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL DEFAULT NOW()` | Audit created |
| `updated_at` | `TIMESTAMPTZ` | `NOT NULL DEFAULT NOW()` | Audit updated |

- **Indexes:** `idx_lessons_topic_order (topic_id, sort_order, status)`, `idx_lessons_algo_slug (linked_algorithm_slug)`.

#### Table: `lesson_completions`
| Column | Type | Constraints | Notes |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | `PK` | Completion ID |
| `user_id` | `UUID` | `NOT NULL`, `FK -> users(id) ON DELETE CASCADE` | Student |
| `lesson_id` | `UUID` | `NOT NULL`, `FK -> lessons(id) ON DELETE CASCADE` | Completed lesson |
| `completed_at` | `TIMESTAMPTZ` | `NOT NULL DEFAULT NOW()` | Initial completion timestamp |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL DEFAULT NOW()` | Audit created |
| `updated_at` | `TIMESTAMPTZ` | `NOT NULL DEFAULT NOW()` | Audit updated |

- **Constraints & Indexes:** `UNIQUE uq_lesson_completions_user_lesson (user_id, lesson_id)`, `idx_lesson_completions_user (user_id, completed_at DESC)`.

#### Table: `algorithms`
| Column | Type | Constraints | Notes |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | `PK` | Algorithm ID |
| `slug` | `VARCHAR(100)` | `NOT NULL`, `UNIQUE (uq_algorithms_slug)` | e.g., `bubble-sort`, `bst`, `bfs` |
| `name` | `VARCHAR(150)` | `NOT NULL` | Display name |
| `category` | `VARCHAR(30)` | `NOT NULL`, `CHECK (category IN ('SORTING','SEARCHING','LINEAR_DS','TREE','GRAPH'))` | Renderer category |
| `priority_tier` | `VARCHAR(5)` | `NOT NULL`, `CHECK (priority_tier IN ('P0','P1','P2'))` | Roadmap tier |
| `description` | `TEXT` | `NOT NULL` | Summary |
| `time_complexity` | `VARCHAR(100)` | `NOT NULL` | Big-O summary |
| `space_complexity` | `VARCHAR(100)` | `NOT NULL` | Space Big-O |
| `reference_java_code` | `TEXT` | `NOT NULL` | Line-numbered canonical Java 21 code |
| `default_input_json` | `JSONB` | `NOT NULL` | Default trace input |
| `max_input_size` | `INTEGER` | `NOT NULL DEFAULT 30`, `CHECK (max_input_size BETWEEN 1 AND 100)` | Trace bound (`BR-002`) |
| `is_ds_lab` | `BOOLEAN` | `NOT NULL DEFAULT FALSE` | Interactive DS Lab flag |
| `published` | `BOOLEAN` | `NOT NULL DEFAULT TRUE` | Visibility flag |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL DEFAULT NOW()` | Audit created |
| `updated_at` | `TIMESTAMPTZ` | `NOT NULL DEFAULT NOW()` | Audit updated |

- **Indexes:** `idx_algorithms_cat_pub (category, published, priority_tier)`.

#### Table: `rag_knowledge_chunks` *(P1 — PostgreSQL FTS RAG per `ADR-006`)*
| Column | Type | Constraints | Notes |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | `PK` | Chunk ID |
| `lesson_id` | `UUID` | `NULL`, `FK -> lessons(id) ON DELETE CASCADE` | Associated lesson |
| `algorithm_slug` | `VARCHAR(100)` | `NULL` | Optional algorithm tag |
| `title` | `VARCHAR(200)` | `NOT NULL` | Chunk heading |
| `chunk_index` | `INTEGER` | `NOT NULL` | Order within document |
| `content_markdown` | `TEXT` | `NOT NULL` | Grounded curriculum text |
| `search_vector` | `TSVECTOR` | `GENERATED ALWAYS AS (to_tsvector('english', coalesce(title,'') || ' ' || content_markdown)) STORED` | Full-text index column |
| `metadata_json` | `JSONB` | `NOT NULL DEFAULT '{}'` | Topic/tags metadata |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL DEFAULT NOW()` | Audit created |
| `updated_at` | `TIMESTAMPTZ` | `NOT NULL DEFAULT NOW()` | Audit updated |

- **Indexes:** `GIN idx_rag_chunks_fts (search_vector)`, `idx_rag_chunks_lesson (lesson_id, chunk_index)`, `idx_rag_chunks_algo (algorithm_slug)`.

---

### 3.3 Practice, Sandbox Execution & Drafts (`execution`, `practice` — `[P0/P1]`)

#### Table: `coding_challenges`
| Column | Type | Constraints | Notes |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | `PK` | Challenge ID |
| `topic_id` | `UUID` | `NOT NULL`, `FK -> topics(id) ON DELETE CASCADE` | Parent topic |
| `slug` | `VARCHAR(120)` | `NOT NULL`, `UNIQUE (uq_challenges_slug)` | URL identifier |
| `title` | `VARCHAR(200)` | `NOT NULL` | Problem title |
| `description_markdown` | `TEXT` | `NOT NULL` | Statement & constraints |
| `difficulty` | `VARCHAR(20)` | `NOT NULL`, `CHECK (difficulty IN ('EASY','MEDIUM','HARD'))` | Difficulty filter |
| `starter_code` | `TEXT` | `NOT NULL` | Initial `Solution` class |
| `method_signature` | `VARCHAR(255)` | `NOT NULL` | Harness target signature |
| `time_limit_ms` | `INTEGER` | `NOT NULL DEFAULT 3000`, `CHECK (time_limit_ms BETWEEN 500 AND 10000)` | Sandbox run ceiling |
| `memory_limit_mb` | `INTEGER` | `NOT NULL DEFAULT 256`, `CHECK (memory_limit_mb BETWEEN 64 AND 512)` | Container memory cap |
| `status` | `VARCHAR(20)` | `NOT NULL DEFAULT 'DRAFT'`, `CHECK (status IN ('DRAFT','PUBLISHED'))` | Publish status |
| `created_by` | `UUID` | `FK -> users(id) ON DELETE SET NULL` | Author |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL DEFAULT NOW()` | Audit created |
| `updated_at` | `TIMESTAMPTZ` | `NOT NULL DEFAULT NOW()` | Audit updated |

- **Indexes:** `idx_challenges_topic_diff_status (topic_id, difficulty, status)`.

#### Table: `challenge_test_cases`
| Column | Type | Constraints | Notes |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | `PK` | Test case ID |
| `challenge_id` | `UUID` | `NOT NULL`, `FK -> coding_challenges(id) ON DELETE CASCADE` | Owning challenge |
| `ordinal` | `INTEGER` | `NOT NULL` | Execution order |
| `input_payload` | `TEXT` | `NOT NULL` | Serialized input |
| `expected_output` | `TEXT` | `NOT NULL` | Expected output |
| `is_hidden` | `BOOLEAN` | `NOT NULL DEFAULT TRUE` | Confidential flag (`BR-003`) |
| `explanation` | `TEXT` | `NULL` | Shown only for public tests |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL DEFAULT NOW()` | Audit created |
| `updated_at` | `TIMESTAMPTZ` | `NOT NULL DEFAULT NOW()` | Audit updated |

- **Constraints & Indexes:** `UNIQUE uq_test_cases_challenge_ordinal (challenge_id, ordinal)`, `idx_test_cases_challenge_hidden (challenge_id, is_hidden, ordinal)`.

#### Table: `execution_jobs`
| Column | Type | Constraints | Notes |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | `PK` | Job ID (`jobId` in SSE/API) |
| `user_id` | `UUID` | `NOT NULL`, `FK -> users(id) ON DELETE CASCADE` | Submitting user (IDOR guard) |
| `job_type` | `VARCHAR(20)` | `NOT NULL`, `CHECK (job_type IN ('FREEFORM','CHALLENGE'))` | Execution mode |
| `challenge_id` | `UUID` | `NULL`, `FK -> coding_challenges(id) ON DELETE SET NULL` | Set when `job_type = 'CHALLENGE'` |
| `source_code` | `TEXT` | `NOT NULL` | Submitted Java 21 source |
| `stdin_payload` | `TEXT` | `NULL` | Bounded stdin for `FREEFORM` |
| `status` | `VARCHAR(30)` | `NOT NULL`, `CHECK (status IN ('QUEUED','COMPILING','RUNNING','COMPLETED','COMPILE_ERROR','WRONG_ANSWER','RUNTIME_ERROR','TIMEOUT','SECURITY_VIOLATION'))` | Terminal/active state |
| `stdout_text` | `TEXT` | `NULL` | Capped stdout (`<= 64 KB`) |
| `stderr_text` | `TEXT` | `NULL` | Capped stderr (`<= 64 KB`) |
| `compile_error_text` | `TEXT` | `NULL` | `javac` diagnostics |
| `exit_code` | `INTEGER` | `NULL` | Process exit status |
| `execution_time_ms` | `INTEGER` | `NULL` | Measured run duration |
| `memory_used_kb` | `INTEGER` | `NULL` | Peak memory if reported |
| `verdict_summary_json` | `JSONB` | `NULL` | Public test verdicts + hidden summary counts |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL DEFAULT NOW()` | Enqueued timestamp |
| `updated_at` | `TIMESTAMPTZ` | `NOT NULL DEFAULT NOW()` | Last status update |
| `completed_at` | `TIMESTAMPTZ` | `NULL` | Completion timestamp |

- **Indexes:** `idx_exec_jobs_user_created (user_id, created_at DESC)`, `idx_exec_jobs_status_created (status, created_at)`.

#### Table: `challenge_submissions`
| Column | Type | Constraints | Notes |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | `PK` | Submission ID |
| `user_id` | `UUID` | `NOT NULL`, `FK -> users(id) ON DELETE CASCADE` | Student |
| `challenge_id` | `UUID` | `NOT NULL`, `FK -> coding_challenges(id) ON DELETE CASCADE` | Challenge |
| `execution_job_id` | `UUID` | `NOT NULL`, `UNIQUE`, `FK -> execution_jobs(id) ON DELETE CASCADE` | Backing sandbox job |
| `source_code` | `TEXT` | `NOT NULL` | Snapshot of submitted code |
| `verdict` | `VARCHAR(30)` | `NOT NULL`, `CHECK (verdict IN ('PENDING','ACCEPTED','WRONG_ANSWER','COMPILE_ERROR','RUNTIME_ERROR','TIMEOUT','SECURITY_VIOLATION'))` | Final grading verdict |
| `passed_tests` | `INTEGER` | `NOT NULL DEFAULT 0` | Passed count |
| `total_tests` | `INTEGER` | `NOT NULL DEFAULT 0` | Total test count |
| `execution_time_ms` | `INTEGER` | `NULL` | Total/max runtime |
| `submitted_at` | `TIMESTAMPTZ` | `NOT NULL DEFAULT NOW()` | Submission timestamp |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL DEFAULT NOW()` | Audit created |
| `updated_at` | `TIMESTAMPTZ` | `NOT NULL DEFAULT NOW()` | Audit updated |

- **Indexes:** `idx_submissions_user_challenge (user_id, challenge_id, submitted_at DESC)`, `idx_submissions_user_verdict (user_id, verdict)`.

#### Table: `code_drafts`
| Column | Type | Constraints | Notes |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | `PK` | Draft ID |
| `user_id` | `UUID` | `NOT NULL`, `FK -> users(id) ON DELETE CASCADE` | Owner |
| `context_type` | `VARCHAR(20)` | `NOT NULL`, `CHECK (context_type IN ('SANDBOX','CHALLENGE'))` | Editor context |
| `challenge_id` | `UUID` | `NULL`, `FK -> coding_challenges(id) ON DELETE CASCADE` | Present when `CHALLENGE` |
| `source_code` | `TEXT` | `NOT NULL` | Saved editor buffer |
| `stdin_payload` | `TEXT` | `NULL` | Saved custom stdin |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL DEFAULT NOW()` | Audit created |
| `updated_at` | `TIMESTAMPTZ` | `NOT NULL DEFAULT NOW()` | Audit updated |

- **Partial Unique Indexes:** `uq_drafts_sandbox (user_id) WHERE context_type = 'SANDBOX'`, `uq_drafts_challenge (user_id, challenge_id) WHERE context_type = 'CHALLENGE'`.

#### Table: `quizzes` *(P1)*
| Column | Type | Constraints | Notes |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | `PK` | Quiz ID |
| `topic_id` | `UUID` | `NOT NULL`, `FK -> topics(id) ON DELETE CASCADE` | Linked topic |
| `slug` | `VARCHAR(120)` | `NOT NULL`, `UNIQUE (uq_quizzes_slug)` | URL identifier |
| `title` | `VARCHAR(200)` | `NOT NULL` | Quiz title |
| `description` | `TEXT` | `NULL` | Instructions |
| `passing_score_pct` | `INTEGER` | `NOT NULL DEFAULT 70`, `CHECK (passing_score_pct BETWEEN 1 AND 100)` | Passing threshold |
| `status` | `VARCHAR(20)` | `NOT NULL DEFAULT 'DRAFT'`, `CHECK (status IN ('DRAFT','PUBLISHED'))` | Publish status |
| `created_by` | `UUID` | `FK -> users(id) ON DELETE SET NULL` | Author |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL DEFAULT NOW()` | Audit created |
| `updated_at` | `TIMESTAMPTZ` | `NOT NULL DEFAULT NOW()` | Audit updated |

- **Indexes:** `idx_quizzes_topic_status (topic_id, status)`.

#### Table: `quiz_questions` *(P1)*
| Column | Type | Constraints | Notes |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | `PK` | Question ID |
| `quiz_id` | `UUID` | `NOT NULL`, `FK -> quizzes(id) ON DELETE CASCADE` | Parent quiz |
| `ordinal` | `INTEGER` | `NOT NULL` | Question order |
| `question_markdown` | `TEXT` | `NOT NULL` | Prompt text |
| `options_json` | `JSONB` | `NOT NULL` | Array of `{id, text}` choices |
| `correct_option_id` | `VARCHAR(50)` | `NOT NULL` | Withheld until submission |
| `explanation_markdown` | `TEXT` | `NOT NULL` | Shown post-submission |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL DEFAULT NOW()` | Audit created |
| `updated_at` | `TIMESTAMPTZ` | `NOT NULL DEFAULT NOW()` | Audit updated |

- **Constraints & Indexes:** `UNIQUE uq_quiz_questions_ordinal (quiz_id, ordinal)`.

#### Table: `quiz_attempts` *(P1)*
| Column | Type | Constraints | Notes |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | `PK` | Attempt ID |
| `user_id` | `UUID` | `NOT NULL`, `FK -> users(id) ON DELETE CASCADE` | Student |
| `quiz_id` | `UUID` | `NOT NULL`, `FK -> quizzes(id) ON DELETE CASCADE` | Quiz taken |
| `answers_json` | `JSONB` | `NOT NULL` | `{questionId: selectedOptionId}` map |
| `score_pct` | `INTEGER` | `NOT NULL`, `CHECK (score_pct BETWEEN 0 AND 100)` | Score percentage |
| `correct_count` | `INTEGER` | `NOT NULL` | Correct answers |
| `total_questions` | `INTEGER` | `NOT NULL` | Total questions |
| `passed` | `BOOLEAN` | `NOT NULL` | `score_pct >= passing_score_pct` |
| `submitted_at` | `TIMESTAMPTZ` | `NOT NULL DEFAULT NOW()` | Submission time |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL DEFAULT NOW()` | Audit created |
| `updated_at` | `TIMESTAMPTZ` | `NOT NULL DEFAULT NOW()` | Audit updated |

- **Indexes:** `idx_quiz_attempts_user_quiz (user_id, quiz_id, submitted_at DESC)`.

---

### 3.4 AI Quotas, Usage Telemetry, Gamification & Audit (`ai`, `gamification`, `admin`)

#### Table: `ai_quota_config` *(P1)*
| Column | Type | Constraints | Notes |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | `PK` | Config row ID |
| `config_key` | `VARCHAR(50)` | `NOT NULL`, `UNIQUE (uq_ai_quota_key)` | Singleton `'DEFAULT'` |
| `daily_user_limit` | `INTEGER` | `NOT NULL DEFAULT 25`, `CHECK (daily_user_limit >= 0)` | Configurable per-user cap |
| `daily_global_limit` | `INTEGER` | `NOT NULL DEFAULT 500`, `CHECK (daily_global_limit >= 0)` | Configurable global cap |
| `max_prompt_chars` | `INTEGER` | `NOT NULL DEFAULT 4000`, `CHECK (max_prompt_chars BETWEEN 200 AND 16000)` | Input guard |
| `cache_ttl_seconds` | `INTEGER` | `NOT NULL DEFAULT 86400` | Redis cache TTL |
| `ai_enabled` | `BOOLEAN` | `NOT NULL DEFAULT TRUE` | Master kill/fallback switch |
| `updated_by` | `UUID` | `FK -> users(id) ON DELETE SET NULL` | Admin actor |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL DEFAULT NOW()` | Audit created |
| `updated_at` | `TIMESTAMPTZ` | `NOT NULL DEFAULT NOW()` | Audit updated |

#### Table: `ai_usage_logs` *(P1 — Append-Only)*
| Column | Type | Constraints | Notes |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | `PK` | Log ID |
| `user_id` | `UUID` | `NOT NULL`, `FK -> users(id) ON DELETE CASCADE` | Requesting user |
| `mode` | `VARCHAR(40)` | `NOT NULL`, `CHECK (mode IN ('EXPLAIN_CODE','EXPLAIN_ALGORITHM','HINT','DEBUG_ERROR','GENERATE_PRACTICE_QUESTION'))` | Tutor mode |
| `lesson_id` | `UUID` | `NULL`, `FK -> lessons(id) ON DELETE SET NULL` | Context lesson |
| `challenge_id` | `UUID` | `NULL`, `FK -> coding_challenges(id) ON DELETE SET NULL` | Context challenge |
| `provider_used` | `VARCHAR(20)` | `NOT NULL`, `CHECK (provider_used IN ('GEMINI','CACHE','FALLBACK'))` | Actual fulfillment path |
| `tokens_estimated` | `INTEGER` | `NOT NULL DEFAULT 0` | Estimated/reported token count |
| `latency_ms` | `INTEGER` | `NOT NULL DEFAULT 0` | Response latency |
| `status` | `VARCHAR(30)` | `NOT NULL`, `CHECK (status IN ('SUCCESS','FALLBACK_QUOTA','FALLBACK_ERROR','BLOCKED'))` | Outcome |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL DEFAULT NOW()` | Event timestamp |

- **Indexes:** `idx_ai_usage_user_created (user_id, created_at DESC)`, `idx_ai_usage_provider_created (provider_used, created_at DESC)`.

#### Table: `user_gamification_stats` *(P2 Buffer)*
| Column | Type | Constraints | Notes |
| :--- | :--- | :--- | :--- |
| `user_id` | `UUID` | `PK`, `FK -> users(id) ON DELETE CASCADE` | 1:1 with user |
| `total_xp` | `INTEGER` | `NOT NULL DEFAULT 0`, `CHECK (total_xp >= 0)` | Accumulated XP |
| `current_streak_days` | `INTEGER` | `NOT NULL DEFAULT 0` | Active streak |
| `longest_streak_days` | `INTEGER` | `NOT NULL DEFAULT 0` | Best streak |
| `last_active_date` | `DATE` | `NULL` | UTC activity date |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL DEFAULT NOW()` | Audit created |
| `updated_at` | `TIMESTAMPTZ` | `NOT NULL DEFAULT NOW()` | Audit updated |

#### Table: `badges` & `user_badges` *(P2 Buffer)*
- `badges`: `id (UUID PK)`, `code (VARCHAR(50) UNIQUE)`, `name (VARCHAR(100))`, `description (TEXT)`, `criteria_type (VARCHAR(40))`, `threshold_value (INTEGER)`, `xp_reward (INTEGER)`, `created_at`, `updated_at`.
- `user_badges`: `id (UUID PK)`, `user_id (UUID FK -> users(id) ON DELETE CASCADE)`, `badge_id (UUID FK -> badges(id) ON DELETE CASCADE)`, `awarded_at (TIMESTAMPTZ)`, `created_at`, with `UNIQUE uq_user_badges_user_badge (user_id, badge_id)`.

#### Table: `audit_logs` *(P1 — Append-Only)*
| Column | Type | Constraints | Notes |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | `PK` | Audit entry ID |
| `actor_user_id` | `UUID` | `NULL`, `FK -> users(id) ON DELETE SET NULL` | Admin/system actor |
| `action` | `VARCHAR(80)` | `NOT NULL` | e.g., `USER_ROLE_UPDATED`, `AI_QUOTA_UPDATED` |
| `target_type` | `VARCHAR(50)` | `NOT NULL` | Target entity type |
| `target_id` | `VARCHAR(100)` | `NOT NULL` | Target ID |
| `details_json` | `JSONB` | `NOT NULL DEFAULT '{}'` | Before/after metadata (no secrets) |
| `correlation_id` | `VARCHAR(64)` | `NULL` | Request trace ID |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL DEFAULT NOW()` | Immutable timestamp |

- **Indexes:** `idx_audit_logs_actor_created (actor_user_id, created_at DESC)`, `idx_audit_logs_target (target_type, target_id, created_at DESC)`.

---

## 4. Flyway Migration Strategy *(Executed Starting Step 10)*

- **Location:** `backend/src/main/resources/db/migration/` (empty/absent until Step 10).
- **Versioning Convention:** Forward-only semantic versioned migrations (`V1__init_core_and_lms_schema.sql`, `V2__init_practice_and_execution_schema.sql`, `V3__init_ai_and_admin_schema.sql`, `V4__init_gamification_schema.sql` or unified `V1__init_schema.sql` created in Step 10).
- **Safety Rules:**
  - `spring.jpa.hibernate.ddl-auto=validate` in `dev`, `test`, and `prod`—Hibernate validates entity mappings against Flyway-managed tables without auto-mutating schemas.
  - Never edit an already-applied Flyway migration file after commit; schema changes always add a new `V<N+1>__*.sql` migration.
  - Curriculum seed data loads idempotently via application seed service (or `R__` repeatable scripts where static) without duplicating rows on restart.

---

## 5. Backup & Recovery Strategy

- **Production Backups (VPS / Step 18):**
  - Automated daily compressed logical backups (`pg_dump --format=custom --no-owner`) via cron/systemd timer, encrypted and synced off-host (or dedicated backup volume) with 14-day daily + 4-week weekly retention.
  - Pre-deployment manual snapshot before any schema migration rollout.
- **Restore Verification:** Step 18 smoke verification includes testing a dry-run `pg_restore` into a disposable PostgreSQL container to confirm backup integrity and Flyway `schema_history` continuity.
