CREATE TABLE reviews (
    id               BIGSERIAL   PRIMARY KEY,
    booking_id       BIGINT      NOT NULL REFERENCES bookings(id),
    client_id        BIGINT      NOT NULL REFERENCES users(id),
    professional_id  BIGINT      NOT NULL REFERENCES professional_profiles(id),
    rating           SMALLINT    NOT NULL,
    comment          TEXT,
    status           VARCHAR(20) NOT NULL DEFAULT 'PUBLISHED',
    created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uk_reviews_booking UNIQUE (booking_id),
    CONSTRAINT chk_rating CHECK (rating BETWEEN 1 AND 5)
);
CREATE INDEX idx_reviews_professional ON reviews (professional_id);
