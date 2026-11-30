-- SQLite can only add one column per ALTER TABLE statement.
ALTER TABLE outfit_work ADD COLUMN provider TEXT;
ALTER TABLE outfit_work ADD COLUMN model TEXT;
ALTER TABLE outfit_work ADD COLUMN output_size_bytes INTEGER NOT NULL DEFAULT 0;

CREATE TABLE outfit_work_reference (
    id TEXT NOT NULL PRIMARY KEY,
    work_id TEXT NOT NULL REFERENCES outfit_work (id) ON DELETE CASCADE,
    role TEXT NOT NULL,
    object_key TEXT NOT NULL UNIQUE,
    filename TEXT NOT NULL,
    media_type TEXT NOT NULL,
    size_bytes INTEGER NOT NULL,
    UNIQUE (work_id, role)
);

CREATE INDEX idx_outfit_work_reference_work ON outfit_work_reference (work_id);
