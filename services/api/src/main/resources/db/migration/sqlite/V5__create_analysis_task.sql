CREATE TABLE analysis_task (
    id TEXT NOT NULL PRIMARY KEY,
    user_id TEXT NOT NULL REFERENCES app_user (id),
    source_object_key TEXT NOT NULL UNIQUE,
    source_filename TEXT NOT NULL,
    media_type TEXT NOT NULL,
    size_bytes INTEGER NOT NULL,
    status TEXT NOT NULL,
    created_at TEXT NOT NULL,
    updated_at TEXT NOT NULL
);

CREATE TABLE analysis_result (
    id TEXT NOT NULL PRIMARY KEY,
    task_id TEXT NOT NULL REFERENCES analysis_task (id) ON DELETE CASCADE,
    result_type TEXT NOT NULL,
    status TEXT NOT NULL,
    object_key TEXT,
    error_code TEXT,
    attempt_count INTEGER NOT NULL DEFAULT 0,
    created_at TEXT NOT NULL,
    updated_at TEXT NOT NULL,
    UNIQUE (task_id, result_type)
);

CREATE INDEX idx_analysis_task_user ON analysis_task (user_id, created_at DESC);
CREATE INDEX idx_analysis_result_task ON analysis_result (task_id);
