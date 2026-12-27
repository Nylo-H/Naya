CREATE TABLE audit_logs (
    id            BIGSERIAL    PRIMARY KEY,
    admin_id      BIGINT       NOT NULL,
    admin_email   VARCHAR(255) NOT NULL,
    action        VARCHAR(100) NOT NULL,
    target_type   VARCHAR(50),
    target_id     BIGINT,
    details       TEXT,
    performed_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_audit_logs_admin ON audit_logs (admin_id);
CREATE INDEX idx_audit_logs_time ON audit_logs (performed_at DESC);
