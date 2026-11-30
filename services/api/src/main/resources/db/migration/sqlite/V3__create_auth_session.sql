CREATE TABLE auth_session (
    id TEXT NOT NULL PRIMARY KEY,
    user_id TEXT NOT NULL REFERENCES app_user (id),
    refresh_token_digest TEXT NOT NULL,
    previous_refresh_token_digest TEXT,
    client_type TEXT NOT NULL,
    device_name TEXT,
    created_at TEXT NOT NULL,
    last_used_at TEXT NOT NULL,
    expires_at TEXT NOT NULL,
    revoked_at TEXT
);

CREATE INDEX idx_auth_session_user ON auth_session (user_id, created_at DESC);
