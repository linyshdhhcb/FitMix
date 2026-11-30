CREATE TABLE analysis_library_item (
    result_id TEXT NOT NULL PRIMARY KEY REFERENCES analysis_result (id) ON DELETE CASCADE,
    saved_at TEXT NOT NULL
);
