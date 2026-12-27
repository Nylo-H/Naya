CREATE TABLE haircare_services (
    id               BIGSERIAL    PRIMARY KEY,
    name             VARCHAR(200) NOT NULL,
    description      TEXT,
    category         VARCHAR(30)  NOT NULL,
    price            BIGINT       NOT NULL,
    currency         VARCHAR(5)   NOT NULL DEFAULT 'XAF',
    duration_minutes INTEGER      NOT NULL,
    image_url        VARCHAR(500),
    provider_type    VARCHAR(20)  NOT NULL,
    provider_id      BIGINT       NOT NULL,
    active           BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_price_positive CHECK (price > 0),
    CONSTRAINT chk_duration_positive CHECK (duration_minutes > 0)
);
CREATE INDEX idx_services_provider ON haircare_services (provider_type, provider_id);
CREATE INDEX idx_services_category ON haircare_services (category);
