-- PHASE 14.1 — Hak & Limit otorisasi per kode_cabang (Cabang §14).
-- Migrasi: hak/limit existing → salin ke setiap master_cabang (pola UI 000).

-- ── user_hak_otorisasi ──────────────────────────────────────────────────────
CREATE TABLE user_hak_otorisasi_v135 (
    id               BIGSERIAL PRIMARY KEY,
    user_id          BIGINT       NOT NULL,
    jenis_otorisasi  VARCHAR(64)  NOT NULL,
    kode_cabang      CHAR(3)      NOT NULL,
    CONSTRAINT fk_user_hak_v135_user
        FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_user_hak_v135_cabang
        FOREIGN KEY (kode_cabang) REFERENCES master_cabang (kode_cabang),
    CONSTRAINT uq_user_hak_user_jenis_cabang UNIQUE (user_id, jenis_otorisasi, kode_cabang),
    CONSTRAINT ck_user_hak_v135_jenis CHECK (
        jenis_otorisasi IN (
            'DROPPING_KREDIT',
            'OTOR_TRANSAKSI',
            'OTOR_REVERSAL',
            'OTOR_PELUNASAN_DIPERCEPAT',
            'PENGKINIAN_DATA',
            'OTOR_PERSEDIAAN'
        )
    ),
    CONSTRAINT ck_user_hak_v135_kode CHECK (kode_cabang ~ '^[0-9]{3}$' AND kode_cabang <> '000')
);

INSERT INTO user_hak_otorisasi_v135 (user_id, jenis_otorisasi, kode_cabang)
SELECT h.user_id, h.jenis_otorisasi, c.kode_cabang
FROM user_hak_otorisasi h
CROSS JOIN master_cabang c;

DROP TABLE user_hak_otorisasi;
ALTER TABLE user_hak_otorisasi_v135 RENAME TO user_hak_otorisasi;
ALTER SEQUENCE user_hak_otorisasi_v135_id_seq RENAME TO user_hak_otorisasi_id_seq;

CREATE INDEX idx_user_hak_user_id ON user_hak_otorisasi (user_id);
CREATE INDEX idx_user_hak_jenis_cabang ON user_hak_otorisasi (jenis_otorisasi, kode_cabang);

-- ── user_limits ─────────────────────────────────────────────────────────────
CREATE TABLE user_limits_v135 (
    user_id                BIGINT       NOT NULL,
    kode_cabang            CHAR(3)      NOT NULL,
    limit_setoran          NUMERIC(18, 2) NULL,
    limit_penarikan        NUMERIC(18, 2) NULL,
    limit_pemindahbukuan   NUMERIC(18, 2) NULL,
    limit_pendapatan       NUMERIC(18, 2) NULL,
    limit_biaya            NUMERIC(18, 2) NULL,
    limit_kas_kasanah      NUMERIC(18, 2) NULL,
    limit_ledger           NUMERIC(18, 2) NULL,
    limit_reversal         NUMERIC(18, 2) NULL,
    limit_inventaris       NUMERIC(18, 2) NULL,
    limit_bdd              NUMERIC(18, 2) NULL,
    updated_at             TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT pk_user_limits_v135 PRIMARY KEY (user_id, kode_cabang),
    CONSTRAINT fk_user_limits_v135_user
        FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_user_limits_v135_cabang
        FOREIGN KEY (kode_cabang) REFERENCES master_cabang (kode_cabang),
    CONSTRAINT ck_user_limits_v135_kode CHECK (kode_cabang ~ '^[0-9]{3}$' AND kode_cabang <> '000')
);

INSERT INTO user_limits_v135 (
    user_id, kode_cabang,
    limit_setoran, limit_penarikan, limit_pemindahbukuan, limit_pendapatan, limit_biaya,
    limit_kas_kasanah, limit_ledger, limit_reversal, limit_inventaris, limit_bdd,
    updated_at
)
SELECT
    l.user_id, c.kode_cabang,
    l.limit_setoran, l.limit_penarikan, l.limit_pemindahbukuan, l.limit_pendapatan, l.limit_biaya,
    l.limit_kas_kasanah, l.limit_ledger, l.limit_reversal, l.limit_inventaris, l.limit_bdd,
    l.updated_at
FROM user_limits l
CROSS JOIN master_cabang c;

DROP TABLE user_limits;
ALTER TABLE user_limits_v135 RENAME TO user_limits;

CREATE INDEX idx_user_limits_user_id ON user_limits (user_id);

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_hak_limit_per_cabang', 'V135')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
