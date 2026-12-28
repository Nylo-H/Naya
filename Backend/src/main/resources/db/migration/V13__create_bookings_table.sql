CREATE TABLE bookings (
    id                   BIGSERIAL    PRIMARY KEY,
    reference            VARCHAR(36)  NOT NULL,
    client_id            BIGINT       NOT NULL REFERENCES users(id),
    professional_id      BIGINT       NOT NULL REFERENCES professional_profiles(id),
    salon_id             BIGINT       REFERENCES salons(id),
    service_id           BIGINT       NOT NULL REFERENCES haircare_services(id),
    start_at             TIMESTAMPTZ  NOT NULL,
    end_at               TIMESTAMPTZ  NOT NULL,
    booking_status       VARCHAR(30)  NOT NULL DEFAULT 'PENDING',
    total_price          BIGINT       NOT NULL,
    currency             VARCHAR(5)   NOT NULL DEFAULT 'XAF',
    duration_minutes     INTEGER      NOT NULL,
    client_note          TEXT,
    cancellation_reason  TEXT,
    created_at           TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at           TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT uk_bookings_reference UNIQUE (reference),
    CONSTRAINT chk_booking_times CHECK (start_at < end_at)
);
CREATE INDEX idx_bookings_client ON bookings (client_id);
CREATE INDEX idx_bookings_professional ON bookings (professional_id);
CREATE INDEX idx_bookings_start ON bookings (start_at);
