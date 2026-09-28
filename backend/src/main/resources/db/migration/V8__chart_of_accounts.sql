-- Phase 1.4.4 — Chart of Account seed 5 root terkunci
-- Leaf/mapping penuh = Module 6; Phase ini hanya roots + stub Master Teller/Kredit

CREATE TABLE chart_of_accounts (
    id               BIGSERIAL PRIMARY KEY,
    kode             VARCHAR(6)    NOT NULL,
    nama             VARCHAR(128)  NOT NULL,
    keterangan       VARCHAR(255)  NULL,
    level            SMALLINT      NOT NULL,
    parent_id        BIGINT        NULL,
    is_root_locked   BOOLEAN       NOT NULL DEFAULT FALSE,
    is_amortisasi    BOOLEAN       NOT NULL DEFAULT FALSE,
    used_flag        BOOLEAN       NOT NULL DEFAULT FALSE,
    created_at       TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_coa_kode UNIQUE (kode),
    CONSTRAINT ck_coa_kode_digit CHECK (kode ~ '^[0-9]{6}$'),
    CONSTRAINT ck_coa_level CHECK (level BETWEEN 1 AND 5),
    CONSTRAINT fk_coa_parent
        FOREIGN KEY (parent_id) REFERENCES chart_of_accounts (id)
);

CREATE INDEX idx_coa_parent_id ON chart_of_accounts (parent_id);
CREATE INDEX idx_coa_level ON chart_of_accounts (level);

-- Seed HANYA 5 root (idempotent)
INSERT INTO chart_of_accounts (kode, nama, keterangan, level, parent_id, is_root_locked, is_amortisasi, used_flag)
VALUES
    ('100000', 'ASET',      'Harta perusahaan (kas, bank, piutang, …)', 1, NULL, TRUE, FALSE, FALSE),
    ('200000', 'KEWAJIBAN', 'Kewajiban / titipan / hutang', 1, NULL, TRUE, FALSE, FALSE),
    ('300000', 'MODAL',     'Ekuitas pemilik', 1, NULL, TRUE, FALSE, FALSE),
    ('400000', 'PENDAPATAN','Pendapatan bunga, denda, penalty, …', 1, NULL, TRUE, FALSE, FALSE),
    ('500000', 'BEBAN',     'Beban operasional & terkait', 1, NULL, TRUE, FALSE, FALSE)
ON CONFLICT (kode) DO NOTHING;

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_coa', '1.4.4')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
