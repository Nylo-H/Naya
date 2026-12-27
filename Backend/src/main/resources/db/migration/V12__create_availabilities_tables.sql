CREATE TABLE weekly_schedules (
    id            BIGSERIAL    PRIMARY KEY,
    provider_type VARCHAR(20)  NOT NULL,
    provider_id   BIGINT       NOT NULL,
    active        BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);
CREATE UNIQUE INDEX idx_weekly_schedule_active_provider
    ON weekly_schedules (provider_type, provider_id) WHERE active = TRUE;

CREATE TABLE day_of_week_slots (
    id                   BIGSERIAL    PRIMARY KEY,
    weekly_schedule_id   BIGINT       NOT NULL REFERENCES weekly_schedules(id),
    day_of_week          VARCHAR(15)  NOT NULL,
    start_time           TIME         NOT NULL,
    end_time             TIME         NOT NULL,
    CONSTRAINT chk_slot_time CHECK (start_time < end_time)
);

CREATE TABLE availability_exceptions (
    id            BIGSERIAL    PRIMARY KEY,
    provider_type VARCHAR(20)  NOT NULL,
    provider_id   BIGINT       NOT NULL,
    date          DATE         NOT NULL,
    is_available  BOOLEAN      NOT NULL,
    start_time    TIME,
    end_time      TIME,
    reason        VARCHAR(255),
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_avail_exception_provider ON availability_exceptions (provider_type, provider_id, date);
