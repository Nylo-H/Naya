CREATE TABLE salons (
    id                  BIGSERIAL    PRIMARY KEY,
    name                VARCHAR(200) NOT NULL,
    description         TEXT,
    logo                VARCHAR(500),
    city                VARCHAR(100) NOT NULL,
    neighborhood        VARCHAR(100),
    address             VARCHAR(300),
    phone_number        VARCHAR(20),
    owner_id            BIGINT       NOT NULL REFERENCES users(id),
    verification_status VARCHAR(30)  NOT NULL DEFAULT 'UNVERIFIED',
    active              BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_salons_city ON salons (city);
CREATE INDEX idx_salons_owner ON salons (owner_id);

CREATE TABLE salon_members (
    id                       BIGSERIAL   PRIMARY KEY,
    salon_id                 BIGINT      NOT NULL REFERENCES salons(id),
    professional_profile_id  BIGINT      NOT NULL REFERENCES professional_profiles(id),
    role                     VARCHAR(20) NOT NULL,
    status                   VARCHAR(20) NOT NULL DEFAULT 'INVITED',
    joined_at                TIMESTAMPTZ,
    created_at               TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at               TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uk_salon_members UNIQUE (salon_id, professional_profile_id)
);
CREATE INDEX idx_salon_members_salon ON salon_members (salon_id);
CREATE INDEX idx_salon_members_profile ON salon_members (professional_profile_id);
