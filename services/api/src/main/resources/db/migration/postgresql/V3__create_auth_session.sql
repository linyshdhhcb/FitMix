CREATE TABLE auth_session (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES app_user (id),
    refresh_token_digest VARCHAR(64) NOT NULL,
    previous_refresh_token_digest VARCHAR(64) NULL,
    client_type VARCHAR(32) NOT NULL,
    device_name VARCHAR(128) NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    last_used_at TIMESTAMP WITH TIME ZONE NOT NULL,
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
    revoked_at TIMESTAMP WITH TIME ZONE NULL
);

CREATE INDEX idx_auth_session_user ON auth_session (user_id, created_at DESC);
