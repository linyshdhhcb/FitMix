CREATE TABLE email_login_challenge (
    id TEXT NOT NULL PRIMARY KEY,
    normalized_email TEXT NOT NULL,
    code_digest TEXT NOT NULL,
    status TEXT NOT NULL,
    expires_at TEXT NOT NULL,
    attempts INTEGER NOT NULL DEFAULT 0,
    sent_at TEXT NOT NULL,
    consumed_at TEXT
);

CREATE INDEX idx_email_login_challenge_lookup
    ON email_login_challenge (normalized_email, sent_at DESC);
