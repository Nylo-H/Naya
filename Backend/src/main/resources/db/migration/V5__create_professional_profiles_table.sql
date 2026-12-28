CREATE TABLE professional_profiles (
    id                       BIGSERIAL       PRIMARY KEY,
    user_id                  BIGINT          NOT NULL REFERENCES users(id),
    display_name             VARCHAR(150)    NOT NULL,
    biography                TEXT,
    profile_photo            VARCHAR(500),
    city                     VARCHAR(100)    NOT NULL,
    neighborhood             VARCHAR(100),
    professional_status      VARCHAR(30)     NOT NULL,
    verification_status      VARCHAR(30)     NOT NULL DEFAULT 'UNVERIFIED',
    experience_years         INTEGER,
    reliability_score        DECIMAL(3,2),
    completed_bookings_count INTEGER         NOT NULL DEFAULT 0,
    created_at               TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    updated_at               TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    CONSTRAINT uk_professional_profiles_user_id UNIQUE (user_id)
);

CREATE INDEX idx_professional_profiles_city ON professional_profiles (city);
CREATE INDEX idx_professional_profiles_status ON professional_profiles (professional_status);
