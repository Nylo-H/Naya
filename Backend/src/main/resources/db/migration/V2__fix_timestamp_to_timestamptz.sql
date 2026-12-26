-- Fix: Hibernate 6 maps java.time.Instant to TIMESTAMPTZ, not TIMESTAMP
ALTER TABLE _schema_version_check
    ALTER COLUMN applied_at TYPE TIMESTAMPTZ;
