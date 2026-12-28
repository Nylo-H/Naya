CREATE TABLE notifications (
    id          BIGSERIAL    PRIMARY KEY,
    user_id     BIGINT       NOT NULL REFERENCES users(id),
    type        VARCHAR(40)  NOT NULL,
    title       VARCHAR(255) NOT NULL,
    message     TEXT         NOT NULL,
    read        BOOLEAN      NOT NULL DEFAULT FALSE,
    source_id   VARCHAR(100),
    channel     VARCHAR(20)  NOT NULL DEFAULT 'IN_APP',
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_notifications_user ON notifications (user_id, read);
CREATE UNIQUE INDEX idx_notifications_dedup ON notifications (user_id, type, source_id)
    WHERE source_id IS NOT NULL;
