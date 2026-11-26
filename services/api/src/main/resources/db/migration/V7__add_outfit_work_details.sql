ALTER TABLE outfit_work
    ADD COLUMN provider VARCHAR(128),
    ADD COLUMN model VARCHAR(128),
    ADD COLUMN output_size_bytes BIGINT NOT NULL DEFAULT 0;

CREATE TABLE outfit_work_reference (
    id UUID PRIMARY KEY,
    work_id UUID NOT NULL REFERENCES outfit_work (id) ON DELETE CASCADE,
    role VARCHAR(32) NOT NULL,
    object_key VARCHAR(512) NOT NULL UNIQUE,
    filename VARCHAR(255) NOT NULL,
    media_type VARCHAR(64) NOT NULL,
    size_bytes BIGINT NOT NULL,
    UNIQUE (work_id, role)
);

CREATE INDEX idx_outfit_work_reference_work ON outfit_work_reference (work_id);
