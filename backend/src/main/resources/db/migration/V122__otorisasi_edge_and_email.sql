-- PHASE 8.1 / 8.2 — meta via Edge + tracking sync otor + master Otorisasi Email

ALTER TABLE otorisasi_requests
    ADD COLUMN IF NOT EXISTS via_edge BOOLEAN NOT NULL DEFAULT FALSE;

CREATE TABLE IF NOT EXISTS otorisasi_edge_sync (
    request_id          BIGINT       PRIMARY KEY,
    state               VARCHAR(32)  NOT NULL,
    confirm_ok          BOOLEAN,
    confirm_message     VARCHAR(512),
    last_error          VARCHAR(512),
    updated_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_otor_edge_sync_req
        FOREIGN KEY (request_id) REFERENCES otorisasi_requests (id),
    CONSTRAINT ck_otor_edge_sync_state CHECK (
        state IN (
            'NEED_PUSH',
            'ON_EDGE',
            'NEED_REMOVE',
            'NEED_CONFIRM',
            'DONE'
        )
    )
);

CREATE INDEX IF NOT EXISTS idx_otor_edge_sync_state
    ON otorisasi_edge_sync (state);

CREATE TABLE IF NOT EXISTS otorisasi_email_settings (
    id                  SMALLINT     PRIMARY KEY,
    master_on           BOOLEAN      NOT NULL DEFAULT FALSE,
    request_core        BOOLEAN      NOT NULL DEFAULT FALSE,
    request_edge        BOOLEAN      NOT NULL DEFAULT FALSE,
    status_core         BOOLEAN      NOT NULL DEFAULT FALSE,
    status_edge         BOOLEAN      NOT NULL DEFAULT FALSE,
    updated_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

INSERT INTO otorisasi_email_settings (id, master_on, request_core, request_edge, status_core, status_edge)
VALUES (1, FALSE, FALSE, FALSE, FALSE, FALSE)
ON CONFLICT (id) DO NOTHING;

CREATE TABLE IF NOT EXISTS otorisasi_email_log (
    request_id          BIGINT       NOT NULL,
    kind                VARCHAR(32)  NOT NULL,
    sent_at             TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    PRIMARY KEY (request_id, kind),
    CONSTRAINT ck_otor_email_log_kind CHECK (
        kind IN ('REQUEST_CORE', 'REQUEST_EDGE', 'STATUS_CORE', 'STATUS_EDGE')
    )
);

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_otorisasi_edge_email', '8.1-8.2')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
