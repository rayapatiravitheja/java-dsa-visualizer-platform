-- =============================================================================
-- AlgoViz Java — Expand Algorithm Categories & Metadata (14-category taxonomy)
-- Preserves SEARCHING & LINEAR_DS in CHECK constraint for query backward compat
-- =============================================================================

ALTER TABLE algorithms
    DROP CONSTRAINT IF EXISTS chk_algorithms_category;

ALTER TABLE algorithms
    ADD CONSTRAINT chk_algorithms_category CHECK (category IN (
        'ARRAYS_TECHNIQUES',
        'SORTING',
        'STRINGS',
        'LINKED_LIST',
        'STACK_QUEUE',
        'TREE',
        'GRAPH',
        'DYNAMIC_PROGRAMMING',
        'GREEDY',
        'BACKTRACKING',
        'BIT_MANIPULATION',
        'MATHEMATICAL',
        'COMPUTATIONAL_GEOMETRY',
        'CONCURRENCY_ADVANCED',
        'SEARCHING',
        'LINEAR_DS'
    ));

ALTER TABLE algorithms
    ADD COLUMN IF NOT EXISTS sub_category VARCHAR(100) NULL,
    ADD COLUMN IF NOT EXISTS trace_supported BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS stable BOOLEAN NULL,
    ADD COLUMN IF NOT EXISTS java_note TEXT NULL,
    ADD COLUMN IF NOT EXISTS display_order INTEGER NOT NULL DEFAULT 0;

CREATE INDEX IF NOT EXISTS idx_algorithms_cat_order
    ON algorithms (category, published, display_order, name);
