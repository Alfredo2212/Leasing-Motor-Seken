-- Dashboard common realtime chat — persist forever; UI shows last 30 days (Phase 4)

CREATE TABLE dashboard_chat_messages (
    id          BIGSERIAL    PRIMARY KEY,
    user_id     BIGINT       NOT NULL
        REFERENCES users (id) ON DELETE CASCADE,
    body        TEXT         NOT NULL,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    deleted_at  TIMESTAMPTZ  NULL
);

CREATE INDEX idx_dashboard_chat_messages_created
    ON dashboard_chat_messages (created_at)
    WHERE deleted_at IS NULL;

CREATE INDEX idx_dashboard_chat_messages_user
    ON dashboard_chat_messages (user_id, created_at);

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_dashboard_chat', '1')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
