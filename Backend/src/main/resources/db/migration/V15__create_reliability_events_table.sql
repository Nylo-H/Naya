CREATE TABLE reliability_events (
    id               BIGSERIAL    PRIMARY KEY,
    professional_id  BIGINT       NOT NULL REFERENCES professional_profiles(id),
    event_type       VARCHAR(40)  NOT NULL,
    source_id        VARCHAR(100) NOT NULL,
    score_impact     DECIMAL(4,2) NOT NULL,
    notes            TEXT,
    occurred_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT uk_reliability_event UNIQUE (professional_id, event_type, source_id)
);
CREATE INDEX idx_reliability_prof ON reliability_events (professional_id);
