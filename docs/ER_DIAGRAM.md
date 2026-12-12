# AlgoViz Java — Entity-Relationship Diagram

**Document ID:** AVJ-DOC-14  
**Version:** 1.0  
**Date:** 2026-12-05  
**Project:** AlgoViz Java – AI-Powered Interactive Java Data Structures and Algorithms Learning Platform  
**Author:** Individual Capstone Developer  
**Status:** Approved & Implemented (Step 7 Baseline)  

---

## 1. Complete Relational ER Diagram

This diagram visualizes all 21 relational tables, primary/foreign keys, and cardinalities defined in [DATABASE_DESIGN.md](file:///c:/Users/theja/Desktop/Java-Based%20Bytes%20Algorithms/docs/DATABASE_DESIGN.md).

```mermaid
erDiagram
    users {
        uuid id PK
        varchar email UK
        varchar username UK
        varchar password_hash
        varchar display_name
        varchar role
        boolean active
        timestamptz created_at
        timestamptz updated_at
    }

    courses {
        uuid id PK
        varchar slug UK
        varchar title
        varchar difficulty
        integer sort_order
        varchar status
        uuid created_by FK
        timestamptz created_at
    }

    topics {
        uuid id PK
        uuid course_id FK
        varchar slug UK
        varchar title
        integer sort_order
        varchar status
    }

    algorithms {
        uuid id PK
        varchar slug UK
        varchar name
        varchar category
        varchar priority_tier
        integer max_input_size
        boolean is_ds_lab
        boolean published
    }

    lessons {
        uuid id PK
        uuid topic_id FK
        varchar slug UK
        varchar title
        varchar linked_algorithm_slug FK
        integer sort_order
        varchar status
        uuid created_by FK
    }

    lesson_completions {
        uuid id PK
        uuid user_id FK
        uuid lesson_id FK
        timestamptz completed_at
    }

    rag_knowledge_chunks {
        uuid id PK
        uuid lesson_id FK
        varchar algorithm_slug
        varchar title
        integer chunk_index
        tsvector search_vector
    }

    coding_challenges {
        uuid id PK
        uuid topic_id FK
        varchar slug UK
        varchar title
        varchar difficulty
        integer time_limit_ms
        integer memory_limit_mb
        varchar status
        uuid created_by FK
    }

    challenge_test_cases {
        uuid id PK
        uuid challenge_id FK
        integer ordinal
        boolean is_hidden
    }

    execution_jobs {
        uuid id PK
        uuid user_id FK
        varchar job_type
        uuid challenge_id FK
        varchar status
        integer exit_code
        integer execution_time_ms
        timestamptz created_at
    }

    challenge_submissions {
        uuid id PK
        uuid user_id FK
        uuid challenge_id FK
        uuid execution_job_id FK
        varchar verdict
        integer passed_tests
        integer total_tests
        timestamptz submitted_at
    }

    code_drafts {
        uuid id PK
        uuid user_id FK
        varchar context_type
        uuid challenge_id FK
        timestamptz updated_at
    }

    quizzes {
        uuid id PK
        uuid topic_id FK
        varchar slug UK
        varchar title
        integer passing_score_pct
        varchar status
        uuid created_by FK
    }

    quiz_questions {
        uuid id PK
        uuid quiz_id FK
        integer ordinal
        varchar correct_option_id
    }

    quiz_attempts {
        uuid id PK
        uuid user_id FK
        uuid quiz_id FK
        integer score_pct
        boolean passed
        timestamptz submitted_at
    }

    ai_quota_config {
        uuid id PK
        varchar config_key UK
        integer daily_user_limit
        integer daily_global_limit
        boolean ai_enabled
        uuid updated_by FK
    }

    ai_usage_logs {
        uuid id PK
        uuid user_id FK
        varchar mode
        uuid lesson_id FK
        uuid challenge_id FK
        varchar provider_used
        integer tokens_estimated
        varchar status
        timestamptz created_at
    }

    user_gamification_stats {
        uuid user_id PK
        integer total_xp
        integer current_streak_days
        integer longest_streak_days
        date last_active_date
    }

    badges {
        uuid id PK
        varchar code UK
        varchar name
        integer threshold_value
        integer xp_reward
    }

    user_badges {
        uuid id PK
        uuid user_id FK
        uuid badge_id FK
        timestamptz awarded_at
    }

    audit_logs {
        uuid id PK
        uuid actor_user_id FK
        varchar action
        varchar target_type
        varchar target_id
        timestamptz created_at
    }

    users ||--o{ courses : "authors"
    users ||--o{ lessons : "authors"
    users ||--o{ coding_challenges : "authors"
    users ||--o{ quizzes : "authors"
    users ||--o{ lesson_completions : "completes"
    users ||--o{ execution_jobs : "submits"
    users ||--o{ challenge_submissions : "records"
    users ||--o{ code_drafts : "saves"
    users ||--o{ quiz_attempts : "attempts"
    users ||--o{ ai_usage_logs : "queries"
    users ||--o{ ai_quota_config : "updates"
    users ||--o| user_gamification_stats : "tracks_p2"
    users ||--o{ user_badges : "earns_p2"
    users ||--o{ audit_logs : "triggers"

    courses ||--o{ topics : "contains"
    topics ||--o{ lessons : "contains"
    topics ||--o{ coding_challenges : "includes"
    topics ||--o{ quizzes : "assesses"

    algorithms ||--o{ lessons : "visualized_in"
    lessons ||--o{ lesson_completions : "completed_by"
    lessons ||--o{ rag_knowledge_chunks : "indexed_for_rag"
    lessons ||--o{ ai_usage_logs : "context_for"

    coding_challenges ||--o{ challenge_test_cases : "defines"
    coding_challenges ||--o{ execution_jobs : "runs_in"
    coding_challenges ||--o{ challenge_submissions : "receives"
    coding_challenges ||--o{ code_drafts : "drafted_for"
    coding_challenges ||--o{ ai_usage_logs : "context_for"

    execution_jobs ||--o| challenge_submissions : "backs"
    quizzes ||--o{ quiz_questions : "contains"
    quizzes ||--o{ quiz_attempts : "evaluated_in"
    badges ||--o{ user_badges : "granted_as"
```

---

## 2. ER Validation Checklist

| Check | Result | Verification Summary |
| :--- | :---: | :--- |
| **15-Module Coverage** | Pass | Every persistent module from `MODULE_SPECIFICATIONS.md` has owning tables (`user/auth`, `course`, `lesson`, `algorithm`, `execution`, `ai`, `challenge`, `assessment`, `gamification`, `admin`). |
| **Referential Integrity** | Pass | All 21 tables define explicit PKs and FK relationships (`ON DELETE CASCADE` for owned sub-resources, `ON DELETE SET NULL` for audit/author references). |
| **No Hidden Data Leakage** | Pass | `challenge_test_cases.is_hidden` and `quiz_questions.correct_option_id` are isolated cleanly for service-layer projection filtering. |
| **IDOR & Duplicate Prevention** | Pass | `UUID` PKs across domain tables + composite unique constraints on `lesson_completions(user_id, lesson_id)` and `user_badges(user_id, badge_id)`. |
| **RAG Search Support** | Pass | `rag_knowledge_chunks.search_vector` (`TSVECTOR` + GIN index) enables zero-extra-infra full-text RAG retrieval. |
| **Step 7 Migration Deferral** | Pass | Zero `.sql` Flyway files created in Step 7; schema is ready for `V1__init_schema.sql` creation in Step 10. |
