-- Foundation migration: validates Flyway is operational
-- This table will be dropped when real domain entities arrive in Phase 2

CREATE TABLE _schema_version_check (
    id         BIGSERIAL    PRIMARY KEY,
    applied_at TIMESTAMP    NOT NULL DEFAULT NOW()
);
