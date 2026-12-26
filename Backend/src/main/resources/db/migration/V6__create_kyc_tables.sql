CREATE TABLE kyc_submissions (
    id                       BIGSERIAL    PRIMARY KEY,
    professional_profile_id  BIGINT       NOT NULL REFERENCES professional_profiles(id),
    status                   VARCHAR(20)  NOT NULL DEFAULT 'PENDING',
    review_note              TEXT,
    reviewed_by              BIGINT       REFERENCES users(id),
    reviewed_at              TIMESTAMPTZ,
    created_at               TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at               TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE TABLE kyc_documents (
    id                 BIGSERIAL    PRIMARY KEY,
    kyc_submission_id  BIGINT       NOT NULL REFERENCES kyc_submissions(id),
    document_type      VARCHAR(30)  NOT NULL,
    document_url       VARCHAR(500) NOT NULL,
    original_file_name VARCHAR(255) NOT NULL,
    uploaded_at        TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_kyc_submissions_profile ON kyc_submissions (professional_profile_id);
CREATE INDEX idx_kyc_submissions_status ON kyc_submissions (status);
