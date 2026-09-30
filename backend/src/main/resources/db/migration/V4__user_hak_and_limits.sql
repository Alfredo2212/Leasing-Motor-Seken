-- Phase 1.3.2 — HAK OTORISASI + Limit User (tiga sumbu terpisah dari menu)
-- Jenis HAK MVP: DROPPING_KREDIT | OTOR_TRANSAKSI | OTOR_REVERSAL | OTOR_PELUNASAN_DIPERCEPAT
-- Limit: NULL = kosong → nanti semua nominal wajib otor (SA juga boleh diisi)

CREATE TABLE user_hak_otorisasi (
    id               BIGSERIAL PRIMARY KEY,
    user_id          BIGINT       NOT NULL,
    jenis_otorisasi  VARCHAR(64)  NOT NULL,
    CONSTRAINT fk_user_hak_user
        FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT uq_user_hak_user_jenis UNIQUE (user_id, jenis_otorisasi),
    CONSTRAINT ck_user_hak_jenis CHECK (
        jenis_otorisasi IN (
            'DROPPING_KREDIT',
            'OTOR_TRANSAKSI',
            'OTOR_REVERSAL',
            'OTOR_PELUNASAN_DIPERCEPAT'
        )
    )
);

CREATE INDEX idx_user_hak_user_id ON user_hak_otorisasi (user_id);

CREATE TABLE user_limits (
    user_id          BIGINT PRIMARY KEY,
    limit_teller     NUMERIC(18, 2) NULL,
    limit_reversal   NUMERIC(18, 2) NULL,
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_user_limits_user
        FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);

-- Seed SA: semua 4 HAK (idempotent)
INSERT INTO user_hak_otorisasi (user_id, jenis_otorisasi)
SELECT u.id, h.jenis
FROM users u
CROSS JOIN (
    VALUES
        ('DROPPING_KREDIT'),
        ('OTOR_TRANSAKSI'),
        ('OTOR_REVERSAL'),
        ('OTOR_PELUNASAN_DIPERCEPAT')
) AS h(jenis)
WHERE u.username = 'admin'
ON CONFLICT (user_id, jenis_otorisasi) DO NOTHING;

-- Seed SA: row user_limits ada; nilai NULL = kosong (bukan 0)
INSERT INTO user_limits (user_id, limit_teller, limit_reversal)
SELECT u.id, NULL, NULL
FROM users u
WHERE u.username = 'admin'
ON CONFLICT (user_id) DO NOTHING;

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_access_hak_limit', '1.3.2')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
