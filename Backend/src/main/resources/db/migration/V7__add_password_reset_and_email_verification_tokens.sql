ALTER TABLE users
    ADD COLUMN email_verification_token          VARCHAR(255),
    ADD COLUMN email_verification_token_expires_at TIMESTAMPTZ,
    ADD COLUMN password_reset_token              VARCHAR(255),
    ADD COLUMN password_reset_token_expires_at   TIMESTAMPTZ;
