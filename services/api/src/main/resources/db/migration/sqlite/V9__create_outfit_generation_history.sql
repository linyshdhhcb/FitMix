CREATE TABLE outfit_generation_run (
    id TEXT NOT NULL PRIMARY KEY,
    user_id TEXT NOT NULL REFERENCES app_user (id),
    prompt TEXT NOT NULL,
    status TEXT NOT NULL CHECK (status IN ('PROCESSING', 'COMPLETED', 'FAILED')),
    error_code TEXT,
    created_at TEXT NOT NULL,
    finished_at TEXT
);

CREATE INDEX idx_outfit_generation_run_user ON outfit_generation_run (user_id, created_at DESC, id DESC);

INSERT INTO outfit_generation_run (id, user_id, prompt, status, created_at, finished_at)
SELECT id, user_id, prompt, 'COMPLETED', created_at, created_at FROM outfit_work;
