CREATE TABLE email_login_challenge (
    id UUID PRIMARY KEY,
    normalized_email VARCHAR(320) NOT NULL,
    code_digest VARCHAR(64) NOT NULL,
    status VARCHAR(32) NOT NULL,
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
    attempts INTEGER NOT NULL DEFAULT 0,
    sent_at TIMESTAMP WITH TIME ZONE NOT NULL,
    consumed_at TIMESTAMP WITH TIME ZONE NULL
);

CREATE INDEX idx_email_login_challenge_lookup
    ON email_login_challenge (normalized_email, sent_at DESC);
