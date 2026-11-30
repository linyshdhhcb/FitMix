CREATE TABLE outfit_work (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES app_user (id),
    object_key VARCHAR(512) NOT NULL UNIQUE,
    media_type VARCHAR(64) NOT NULL,
    prompt TEXT NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_outfit_work_user ON outfit_work (user_id, created_at DESC);
