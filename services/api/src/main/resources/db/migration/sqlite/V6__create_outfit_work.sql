CREATE TABLE outfit_work (
    id TEXT NOT NULL PRIMARY KEY,
    user_id TEXT NOT NULL REFERENCES app_user (id),
    object_key TEXT NOT NULL UNIQUE,
    media_type TEXT NOT NULL,
    prompt TEXT NOT NULL,
    created_at TEXT NOT NULL
);

CREATE INDEX idx_outfit_work_user ON outfit_work (user_id, created_at DESC);
