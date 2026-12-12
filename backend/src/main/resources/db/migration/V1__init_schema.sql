-- =============================================================================
-- AlgoViz Java — Initial Relational Schema (PostgreSQL 16 + Flyway)
-- Matches docs/DATABASE_DESIGN.md (21 tables, constraints, indexes, FTS RAG)
-- =============================================================================

-- 1. Identity & Access
CREATE TABLE users (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    email               VARCHAR(255) NOT NULL,
    username            VARCHAR(50)  NOT NULL,
    password_hash       VARCHAR(100) NOT NULL,
    display_name        VARCHAR(100) NOT NULL,
    bio                 TEXT         NULL,
    role                VARCHAR(20)  NOT NULL DEFAULT 'STUDENT',
    active              BOOLEAN      NOT NULL DEFAULT TRUE,
    theme_preference    VARCHAR(10)  NOT NULL DEFAULT 'SYSTEM',
    daily_goal_minutes  INTEGER      NOT NULL DEFAULT 30,
    leaderboard_opt_in  BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_users_email UNIQUE (email),
    CONSTRAINT uq_users_username UNIQUE (username),
    CONSTRAINT chk_users_role CHECK (role IN ('STUDENT', 'INSTRUCTOR', 'ADMIN')),
    CONSTRAINT chk_users_theme CHECK (theme_preference IN ('LIGHT', 'DARK', 'SYSTEM')),
    CONSTRAINT chk_users_daily_goal CHECK (daily_goal_minutes BETWEEN 5 AND 480)
);

CREATE INDEX idx_users_role_active ON users (role, active);

-- 2. Algorithm Metadata & Visualizer Registry (created before lessons for FK)
CREATE TABLE algorithms (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    slug                VARCHAR(100) NOT NULL,
    name                VARCHAR(150) NOT NULL,
    category            VARCHAR(30)  NOT NULL,
    priority_tier       VARCHAR(5)   NOT NULL,
    description         TEXT         NOT NULL,
    time_complexity     VARCHAR(100) NOT NULL,
    space_complexity    VARCHAR(100) NOT NULL,
    reference_java_code TEXT         NOT NULL,
    default_input_json  JSONB        NOT NULL,
    max_input_size      INTEGER      NOT NULL DEFAULT 30,
    is_ds_lab           BOOLEAN      NOT NULL DEFAULT FALSE,
    published           BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_algorithms_slug UNIQUE (slug),
    CONSTRAINT chk_algorithms_category CHECK (category IN ('SORTING', 'SEARCHING', 'LINEAR_DS', 'TREE', 'GRAPH')),
    CONSTRAINT chk_algorithms_priority CHECK (priority_tier IN ('P0', 'P1', 'P2')),
    CONSTRAINT chk_algorithms_max_input CHECK (max_input_size BETWEEN 1 AND 100)
);

CREATE INDEX idx_algorithms_cat_pub ON algorithms (category, published, priority_tier);

-- 3. Courses, Topics & Lessons
CREATE TABLE courses (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    slug        VARCHAR(100) NOT NULL,
    title       VARCHAR(200) NOT NULL,
    description TEXT         NOT NULL,
    difficulty  VARCHAR(20)  NOT NULL,
    sort_order  INTEGER      NOT NULL DEFAULT 0,
    status      VARCHAR(20)  NOT NULL DEFAULT 'DRAFT',
    created_by  UUID         NULL,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_courses_slug UNIQUE (slug),
    CONSTRAINT fk_courses_created_by FOREIGN KEY (created_by) REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT chk_courses_difficulty CHECK (difficulty IN ('BEGINNER', 'INTERMEDIATE', 'ADVANCED')),
    CONSTRAINT chk_courses_status CHECK (status IN ('DRAFT', 'PUBLISHED'))
);

CREATE INDEX idx_courses_status_order ON courses (status, sort_order);

CREATE TABLE topics (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    course_id   UUID         NOT NULL,
    slug        VARCHAR(100) NOT NULL,
    title       VARCHAR(200) NOT NULL,
    description TEXT         NOT NULL,
    sort_order  INTEGER      NOT NULL DEFAULT 0,
    status      VARCHAR(20)  NOT NULL DEFAULT 'DRAFT',
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_topics_slug UNIQUE (slug),
    CONSTRAINT fk_topics_course FOREIGN KEY (course_id) REFERENCES courses (id) ON DELETE CASCADE,
    CONSTRAINT chk_topics_status CHECK (status IN ('DRAFT', 'PUBLISHED'))
);

CREATE INDEX idx_topics_course_order ON topics (course_id, sort_order, status);

CREATE TABLE lessons (
    id                    UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    topic_id              UUID         NOT NULL,
    slug                  VARCHAR(120) NOT NULL,
    title                 VARCHAR(200) NOT NULL,
    content_markdown      TEXT         NOT NULL,
    time_complexity       VARCHAR(100) NULL,
    space_complexity      VARCHAR(100) NULL,
    reference_java_code   TEXT         NOT NULL,
    linked_algorithm_slug VARCHAR(100) NULL,
    sort_order            INTEGER      NOT NULL DEFAULT 0,
    status                VARCHAR(20)  NOT NULL DEFAULT 'DRAFT',
    created_by            UUID         NULL,
    created_at            TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at            TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_lessons_slug UNIQUE (slug),
    CONSTRAINT fk_lessons_topic FOREIGN KEY (topic_id) REFERENCES topics (id) ON DELETE CASCADE,
    CONSTRAINT fk_lessons_algorithm FOREIGN KEY (linked_algorithm_slug) REFERENCES algorithms (slug) ON DELETE SET NULL,
    CONSTRAINT fk_lessons_created_by FOREIGN KEY (created_by) REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT chk_lessons_status CHECK (status IN ('DRAFT', 'PUBLISHED'))
);

CREATE INDEX idx_lessons_topic_order ON lessons (topic_id, sort_order, status);
CREATE INDEX idx_lessons_algo_slug ON lessons (linked_algorithm_slug);

CREATE TABLE lesson_completions (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id      UUID        NOT NULL,
    lesson_id    UUID        NOT NULL,
    completed_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_lesson_completions_user_lesson UNIQUE (user_id, lesson_id),
    CONSTRAINT fk_lesson_completions_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_lesson_completions_lesson FOREIGN KEY (lesson_id) REFERENCES lessons (id) ON DELETE CASCADE
);

CREATE INDEX idx_lesson_completions_user ON lesson_completions (user_id, completed_at DESC);

-- 4. RAG Knowledge Chunks (PostgreSQL FTS)
CREATE TABLE rag_knowledge_chunks (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    lesson_id        UUID         NULL,
    algorithm_slug   VARCHAR(100) NULL,
    title            VARCHAR(200) NOT NULL,
    chunk_index      INTEGER      NOT NULL,
    content_markdown TEXT         NOT NULL,
    search_vector    TSVECTOR     GENERATED ALWAYS AS (
        to_tsvector('english', coalesce(title, '') || ' ' || content_markdown)
    ) STORED,
    metadata_json    JSONB        NOT NULL DEFAULT '{}'::jsonb,
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_rag_chunks_lesson FOREIGN KEY (lesson_id) REFERENCES lessons (id) ON DELETE CASCADE
);

CREATE INDEX idx_rag_chunks_fts ON rag_knowledge_chunks USING GIN (search_vector);
CREATE INDEX idx_rag_chunks_lesson ON rag_knowledge_chunks (lesson_id, chunk_index);
CREATE INDEX idx_rag_chunks_algo ON rag_knowledge_chunks (algorithm_slug);

-- 5. Practice Coding Challenges & Sandbox Execution
CREATE TABLE coding_challenges (
    id                   UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    topic_id             UUID         NOT NULL,
    slug                 VARCHAR(120) NOT NULL,
    title                VARCHAR(200) NOT NULL,
    description_markdown TEXT         NOT NULL,
    difficulty           VARCHAR(20)  NOT NULL,
    starter_code         TEXT         NOT NULL,
    method_signature     VARCHAR(255) NOT NULL,
    time_limit_ms        INTEGER      NOT NULL DEFAULT 3000,
    memory_limit_mb      INTEGER      NOT NULL DEFAULT 256,
    status               VARCHAR(20)  NOT NULL DEFAULT 'DRAFT',
    created_by           UUID         NULL,
    created_at           TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at           TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_challenges_slug UNIQUE (slug),
    CONSTRAINT fk_challenges_topic FOREIGN KEY (topic_id) REFERENCES topics (id) ON DELETE CASCADE,
    CONSTRAINT fk_challenges_created_by FOREIGN KEY (created_by) REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT chk_challenges_difficulty CHECK (difficulty IN ('EASY', 'MEDIUM', 'HARD')),
    CONSTRAINT chk_challenges_time_limit CHECK (time_limit_ms BETWEEN 500 AND 10000),
    CONSTRAINT chk_challenges_memory_limit CHECK (memory_limit_mb BETWEEN 64 AND 512),
    CONSTRAINT chk_challenges_status CHECK (status IN ('DRAFT', 'PUBLISHED'))
);

CREATE INDEX idx_challenges_topic_diff_status ON coding_challenges (topic_id, difficulty, status);

CREATE TABLE challenge_test_cases (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    challenge_id    UUID        NOT NULL,
    ordinal         INTEGER     NOT NULL,
    input_payload   TEXT        NOT NULL,
    expected_output TEXT        NOT NULL,
    is_hidden       BOOLEAN     NOT NULL DEFAULT TRUE,
    explanation     TEXT        NULL,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_test_cases_challenge_ordinal UNIQUE (challenge_id, ordinal),
    CONSTRAINT fk_test_cases_challenge FOREIGN KEY (challenge_id) REFERENCES coding_challenges (id) ON DELETE CASCADE
);

CREATE INDEX idx_test_cases_challenge_hidden ON challenge_test_cases (challenge_id, is_hidden, ordinal);

CREATE TABLE execution_jobs (
    id                   UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id              UUID        NOT NULL,
    job_type             VARCHAR(20) NOT NULL,
    challenge_id         UUID        NULL,
    source_code          TEXT        NOT NULL,
    stdin_payload        TEXT        NULL,
    status               VARCHAR(30) NOT NULL,
    stdout_text          TEXT        NULL,
    stderr_text          TEXT        NULL,
    compile_error_text   TEXT        NULL,
    exit_code            INTEGER     NULL,
    execution_time_ms    INTEGER     NULL,
    memory_used_kb       INTEGER     NULL,
    verdict_summary_json JSONB       NULL,
    created_at           TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at           TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    completed_at         TIMESTAMPTZ NULL,
    CONSTRAINT fk_exec_jobs_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_exec_jobs_challenge FOREIGN KEY (challenge_id) REFERENCES coding_challenges (id) ON DELETE SET NULL,
    CONSTRAINT chk_exec_jobs_type CHECK (job_type IN ('FREEFORM', 'CHALLENGE')),
    CONSTRAINT chk_exec_jobs_status CHECK (status IN (
        'QUEUED', 'COMPILING', 'RUNNING', 'COMPLETED', 'COMPILE_ERROR',
        'WRONG_ANSWER', 'RUNTIME_ERROR', 'TIMEOUT', 'SECURITY_VIOLATION'
    ))
);

CREATE INDEX idx_exec_jobs_user_created ON execution_jobs (user_id, created_at DESC);
CREATE INDEX idx_exec_jobs_status_created ON execution_jobs (status, created_at);

CREATE TABLE challenge_submissions (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id           UUID        NOT NULL,
    challenge_id      UUID        NOT NULL,
    execution_job_id  UUID        NOT NULL,
    source_code       TEXT        NOT NULL,
    verdict           VARCHAR(30) NOT NULL,
    passed_tests      INTEGER     NOT NULL DEFAULT 0,
    total_tests       INTEGER     NOT NULL DEFAULT 0,
    execution_time_ms INTEGER     NULL,
    submitted_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_submissions_exec_job UNIQUE (execution_job_id),
    CONSTRAINT fk_submissions_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_submissions_challenge FOREIGN KEY (challenge_id) REFERENCES coding_challenges (id) ON DELETE CASCADE,
    CONSTRAINT fk_submissions_exec_job FOREIGN KEY (execution_job_id) REFERENCES execution_jobs (id) ON DELETE CASCADE,
    CONSTRAINT chk_submissions_verdict CHECK (verdict IN (
        'PENDING', 'ACCEPTED', 'WRONG_ANSWER', 'COMPILE_ERROR',
        'RUNTIME_ERROR', 'TIMEOUT', 'SECURITY_VIOLATION'
    ))
);

CREATE INDEX idx_submissions_user_challenge ON challenge_submissions (user_id, challenge_id, submitted_at DESC);
CREATE INDEX idx_submissions_user_verdict ON challenge_submissions (user_id, verdict);

CREATE TABLE code_drafts (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id       UUID        NOT NULL,
    context_type  VARCHAR(20) NOT NULL,
    challenge_id  UUID        NULL,
    source_code   TEXT        NOT NULL,
    stdin_payload TEXT        NULL,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_code_drafts_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_code_drafts_challenge FOREIGN KEY (challenge_id) REFERENCES coding_challenges (id) ON DELETE CASCADE,
    CONSTRAINT chk_code_drafts_context CHECK (context_type IN ('SANDBOX', 'CHALLENGE'))
);

CREATE UNIQUE INDEX uq_drafts_sandbox ON code_drafts (user_id) WHERE context_type = 'SANDBOX';
CREATE UNIQUE INDEX uq_drafts_challenge ON code_drafts (user_id, challenge_id) WHERE context_type = 'CHALLENGE';

-- 6. MCQ Assessments (P1)
CREATE TABLE quizzes (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    topic_id          UUID         NOT NULL,
    slug              VARCHAR(120) NOT NULL,
    title             VARCHAR(200) NOT NULL,
    description       TEXT         NULL,
    passing_score_pct INTEGER      NOT NULL DEFAULT 70,
    status            VARCHAR(20)  NOT NULL DEFAULT 'DRAFT',
    created_by        UUID         NULL,
    created_at        TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_quizzes_slug UNIQUE (slug),
    CONSTRAINT fk_quizzes_topic FOREIGN KEY (topic_id) REFERENCES topics (id) ON DELETE CASCADE,
    CONSTRAINT fk_quizzes_created_by FOREIGN KEY (created_by) REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT chk_quizzes_passing_pct CHECK (passing_score_pct BETWEEN 1 AND 100),
    CONSTRAINT chk_quizzes_status CHECK (status IN ('DRAFT', 'PUBLISHED'))
);

CREATE INDEX idx_quizzes_topic_status ON quizzes (topic_id, status);

CREATE TABLE quiz_questions (
    id                   UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    quiz_id              UUID        NOT NULL,
    ordinal              INTEGER     NOT NULL,
    question_markdown    TEXT        NOT NULL,
    options_json         JSONB       NOT NULL,
    correct_option_id    VARCHAR(50) NOT NULL,
    explanation_markdown TEXT        NOT NULL,
    created_at           TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at           TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_quiz_questions_ordinal UNIQUE (quiz_id, ordinal),
    CONSTRAINT fk_quiz_questions_quiz FOREIGN KEY (quiz_id) REFERENCES quizzes (id) ON DELETE CASCADE
);

CREATE TABLE quiz_attempts (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id         UUID        NOT NULL,
    quiz_id         UUID        NOT NULL,
    answers_json    JSONB       NOT NULL,
    score_pct       INTEGER     NOT NULL,
    correct_count   INTEGER     NOT NULL,
    total_questions INTEGER     NOT NULL,
    passed          BOOLEAN     NOT NULL,
    submitted_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_quiz_attempts_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_quiz_attempts_quiz FOREIGN KEY (quiz_id) REFERENCES quizzes (id) ON DELETE CASCADE,
    CONSTRAINT chk_quiz_attempts_score CHECK (score_pct BETWEEN 0 AND 100)
);

CREATE INDEX idx_quiz_attempts_user_quiz ON quiz_attempts (user_id, quiz_id, submitted_at DESC);

-- 7. AI Quotas & Usage Telemetry (P1)
CREATE TABLE ai_quota_config (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    config_key         VARCHAR(50) NOT NULL,
    daily_user_limit   INTEGER     NOT NULL DEFAULT 25,
    daily_global_limit INTEGER     NOT NULL DEFAULT 500,
    max_prompt_chars   INTEGER     NOT NULL DEFAULT 4000,
    cache_ttl_seconds  INTEGER     NOT NULL DEFAULT 86400,
    ai_enabled         BOOLEAN     NOT NULL DEFAULT TRUE,
    updated_by         UUID        NULL,
    created_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_ai_quota_key UNIQUE (config_key),
    CONSTRAINT fk_ai_quota_updated_by FOREIGN KEY (updated_by) REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT chk_ai_quota_user_limit CHECK (daily_user_limit >= 0),
    CONSTRAINT chk_ai_quota_global_limit CHECK (daily_global_limit >= 0),
    CONSTRAINT chk_ai_quota_prompt_chars CHECK (max_prompt_chars BETWEEN 200 AND 16000)
);

INSERT INTO ai_quota_config (config_key, daily_user_limit, daily_global_limit, max_prompt_chars, cache_ttl_seconds, ai_enabled)
VALUES ('DEFAULT', 25, 500, 4000, 86400, TRUE)
ON CONFLICT (config_key) DO NOTHING;

CREATE TABLE ai_usage_logs (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id          UUID        NOT NULL,
    mode             VARCHAR(40) NOT NULL,
    lesson_id        UUID        NULL,
    challenge_id     UUID        NULL,
    provider_used    VARCHAR(20) NOT NULL,
    tokens_estimated INTEGER     NOT NULL DEFAULT 0,
    latency_ms       INTEGER     NOT NULL DEFAULT 0,
    status           VARCHAR(30) NOT NULL,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_ai_usage_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_ai_usage_lesson FOREIGN KEY (lesson_id) REFERENCES lessons (id) ON DELETE SET NULL,
    CONSTRAINT fk_ai_usage_challenge FOREIGN KEY (challenge_id) REFERENCES coding_challenges (id) ON DELETE SET NULL,
    CONSTRAINT chk_ai_usage_mode CHECK (mode IN (
        'EXPLAIN_CODE', 'EXPLAIN_ALGORITHM', 'HINT', 'DEBUG_ERROR', 'GENERATE_PRACTICE_QUESTION'
    )),
    CONSTRAINT chk_ai_usage_provider CHECK (provider_used IN ('GEMINI', 'CACHE', 'FALLBACK')),
    CONSTRAINT chk_ai_usage_status CHECK (status IN ('SUCCESS', 'FALLBACK_QUOTA', 'FALLBACK_ERROR', 'BLOCKED'))
);

CREATE INDEX idx_ai_usage_user_created ON ai_usage_logs (user_id, created_at DESC);
CREATE INDEX idx_ai_usage_provider_created ON ai_usage_logs (provider_used, created_at DESC);

-- 8. Gamification (P2 Buffer) & Admin Audit Logs (P1)
CREATE TABLE user_gamification_stats (
    user_id             UUID PRIMARY KEY,
    total_xp            INTEGER     NOT NULL DEFAULT 0,
    current_streak_days INTEGER     NOT NULL DEFAULT 0,
    longest_streak_days INTEGER     NOT NULL DEFAULT 0,
    last_active_date    DATE        NULL,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_gamification_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT chk_gamification_xp CHECK (total_xp >= 0)
);

CREATE TABLE badges (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    code            VARCHAR(50)  NOT NULL,
    name            VARCHAR(100) NOT NULL,
    description     TEXT         NOT NULL,
    criteria_type   VARCHAR(40)  NOT NULL,
    threshold_value INTEGER      NOT NULL,
    xp_reward       INTEGER      NOT NULL DEFAULT 0,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_badges_code UNIQUE (code)
);

CREATE TABLE user_badges (
    id         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id    UUID        NOT NULL,
    badge_id   UUID        NOT NULL,
    awarded_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_user_badges_user_badge UNIQUE (user_id, badge_id),
    CONSTRAINT fk_user_badges_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_user_badges_badge FOREIGN KEY (badge_id) REFERENCES badges (id) ON DELETE CASCADE
);

CREATE TABLE audit_logs (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    actor_user_id  UUID         NULL,
    action         VARCHAR(80)  NOT NULL,
    target_type    VARCHAR(50)  NOT NULL,
    target_id      VARCHAR(100) NOT NULL,
    details_json   JSONB        NOT NULL DEFAULT '{}'::jsonb,
    correlation_id VARCHAR(64)  NULL,
    created_at     TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_audit_logs_actor FOREIGN KEY (actor_user_id) REFERENCES users (id) ON DELETE SET NULL
);

CREATE INDEX idx_audit_logs_actor_created ON audit_logs (actor_user_id, created_at DESC);
CREATE INDEX idx_audit_logs_target ON audit_logs (target_type, target_id, created_at DESC);
