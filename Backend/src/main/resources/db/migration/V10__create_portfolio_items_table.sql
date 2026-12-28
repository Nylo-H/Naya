CREATE TABLE portfolio_items (
    id                       BIGSERIAL    PRIMARY KEY,
    professional_profile_id  BIGINT       NOT NULL REFERENCES professional_profiles(id),
    title                    VARCHAR(200) NOT NULL,
    description              TEXT,
    image_url                VARCHAR(500) NOT NULL,
    category                 VARCHAR(30),
    created_at               TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_portfolio_profile ON portfolio_items (professional_profile_id);
CREATE INDEX idx_portfolio_category ON portfolio_items (professional_profile_id, category);
