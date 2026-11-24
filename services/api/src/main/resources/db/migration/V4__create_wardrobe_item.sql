CREATE TABLE wardrobe_item (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES app_user (id),
    original_filename VARCHAR(255) NOT NULL,
    original_object_key VARCHAR(512) NOT NULL UNIQUE,
    media_type VARCHAR(64) NOT NULL,
    size_bytes BIGINT NOT NULL,
    status VARCHAR(32) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_wardrobe_item_user ON wardrobe_item (user_id, created_at DESC);
