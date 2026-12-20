-- Baseline schema migration (Stage 0).
-- Audit log table satisfies subject V.6 (Platform, Device, Application Version).
-- V2 will add users, social_accounts, email_tokens, refresh_tokens, friendships, devices.

CREATE TABLE audit_logs (
    id          BIGSERIAL    PRIMARY KEY,
    user_id     UUID         NULL,
    method      VARCHAR(10)  NOT NULL,
    path        VARCHAR(255) NOT NULL,
    status_code INT          NOT NULL,
    platform    VARCHAR(64)  NOT NULL DEFAULT 'unknown',
    device      VARCHAR(128) NOT NULL DEFAULT 'unknown',
    app_version VARCHAR(32)  NOT NULL DEFAULT 'unknown',
    ip_address  VARCHAR(64)  NULL,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_audit_logs_created_at ON audit_logs (created_at DESC);
CREATE INDEX idx_audit_logs_user_id ON audit_logs (user_id);
