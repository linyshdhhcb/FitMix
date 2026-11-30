CREATE TABLE analysis_task (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES app_user (id),
    source_object_key VARCHAR(512) NOT NULL UNIQUE,
    source_filename VARCHAR(255) NOT NULL,
    media_type VARCHAR(64) NOT NULL,
    size_bytes BIGINT NOT NULL,
    status VARCHAR(32) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE TABLE analysis_result (
    id UUID PRIMARY KEY,
    task_id UUID NOT NULL REFERENCES analysis_task (id) ON DELETE CASCADE,
    result_type VARCHAR(32) NOT NULL,
    status VARCHAR(32) NOT NULL,
    object_key VARCHAR(512) NULL,
    error_code VARCHAR(64) NULL,
    attempt_count INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    UNIQUE (task_id, result_type)
);

CREATE INDEX idx_analysis_task_user ON analysis_task (user_id, created_at DESC);
CREATE INDEX idx_analysis_result_task ON analysis_result (task_id);
