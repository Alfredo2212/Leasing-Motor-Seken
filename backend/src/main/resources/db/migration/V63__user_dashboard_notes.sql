-- Dashboard personal home — private sticky note + per-date calendar notes (Phase 2)

CREATE TABLE user_sticky_notes (
    user_id     BIGINT       PRIMARY KEY
        REFERENCES users (id) ON DELETE CASCADE,
    content     TEXT         NOT NULL DEFAULT '',
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE TABLE user_calendar_notes (
    id          BIGSERIAL    PRIMARY KEY,
    user_id     BIGINT       NOT NULL
        REFERENCES users (id) ON DELETE CASCADE,
    note_date   DATE         NOT NULL,
    content     TEXT         NOT NULL DEFAULT '',
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_user_calendar_notes_user_date UNIQUE (user_id, note_date)
);

CREATE INDEX idx_user_calendar_notes_user_range
    ON user_calendar_notes (user_id, note_date);

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_dashboard_notes', '1')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
