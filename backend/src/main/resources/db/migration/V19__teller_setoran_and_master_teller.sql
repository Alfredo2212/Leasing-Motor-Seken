-- Section 4A.1 — Teller Setoran + pull-forward Master Teller minimal (gate COA)
-- Master Teller penuh / jurnal AUTO GL = Module 6 (fix nanti)

-- Leaf smoke teller (level 2 di bawah root; leaf selama belum punya anak)
INSERT INTO chart_of_accounts (
    kode, nama, keterangan, level, parent_id, is_root_locked, is_amortisasi, used_flag
)
SELECT
    '110101',
    'Kas Teller (smoke)',
    'Leaf uji setoran TUNAI Section 4A.1 — boleh diganti Module 6',
    2,
    r.id,
    FALSE,
    FALSE,
    FALSE
FROM chart_of_accounts r
WHERE r.kode = '100000'
ON CONFLICT (kode) DO NOTHING;

INSERT INTO chart_of_accounts (
    kode, nama, keterangan, level, parent_id, is_root_locked, is_amortisasi, used_flag
)
SELECT
    '110201',
    'Bank Transfer (smoke)',
    'Leaf uji setoran TRANSFER Section 4A.1 — boleh diganti Module 6',
    2,
    r.id,
    FALSE,
    FALSE,
    FALSE
FROM chart_of_accounts r
WHERE r.kode = '100000'
ON CONFLICT (kode) DO NOTHING;

INSERT INTO chart_of_accounts (
    kode, nama, keterangan, level, parent_id, is_root_locked, is_amortisasi, used_flag
)
SELECT
    '210101',
    'Titipan Nasabah (smoke)',
    'Leaf uji Cr setoran Section 4A.1 — boleh diganti Module 6',
    2,
    r.id,
    FALSE,
    FALSE,
    FALSE
FROM chart_of_accounts r
WHERE r.kode = '200000'
ON CONFLICT (kode) DO NOTHING;

-- Mapping COA Master Teller per user (blueprint §12.14)
CREATE TABLE master_teller_coa_maps (
    id              BIGSERIAL PRIMARY KEY,
    user_id         BIGINT       NOT NULL REFERENCES users (id),
    mapping_code    VARCHAR(32)  NOT NULL,
    coa_debit_id    BIGINT       NULL REFERENCES chart_of_accounts (id),
    coa_credit_id   BIGINT       NULL REFERENCES chart_of_accounts (id),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_by      BIGINT       NULL REFERENCES users (id),
    CONSTRAINT uq_master_teller_user_code UNIQUE (user_id, mapping_code),
    CONSTRAINT ck_master_teller_mapping_code CHECK (
        mapping_code IN (
            'SETORAN_TUNAI',
            'SETORAN_TRANSFER',
            'PELUNASAN_POKOK',
            'PELUNASAN_BUNGA',
            'PELUNASAN_PENALTY',
            'PELUNASAN_DENDA'
        )
    )
);

CREATE INDEX idx_master_teller_user ON master_teller_coa_maps (user_id);

-- Histori setoran teller → saldo titipan
CREATE TABLE teller_deposits (
    id                      BIGSERIAL PRIMARY KEY,
    loan_contract_id        BIGINT         NOT NULL REFERENCES loan_contracts (id),
    user_teller_id          BIGINT         NOT NULL REFERENCES users (id),
    nomor_rekening_kredit   VARCHAR(32)    NOT NULL,
    nominal                 NUMERIC(18, 2) NOT NULL,
    metode                  VARCHAR(16)    NOT NULL,
    keterangan              VARCHAR(1000)  NOT NULL,
    tanggal_setor           DATE           NOT NULL,
    status                  VARCHAR(16)    NOT NULL,
    coa_debit_id            BIGINT         NULL REFERENCES chart_of_accounts (id),
    coa_credit_id           BIGINT         NULL REFERENCES chart_of_accounts (id),
    otorisasi_request_id    BIGINT         NULL,
    created_at              TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    CONSTRAINT ck_teller_deposits_nominal CHECK (nominal > 0),
    CONSTRAINT ck_teller_deposits_metode CHECK (metode IN ('TUNAI', 'TRANSFER')),
    CONSTRAINT ck_teller_deposits_status CHECK (status IN ('POSTED', 'REVERSED'))
);

CREATE INDEX idx_teller_deposits_loan ON teller_deposits (loan_contract_id);
CREATE INDEX idx_teller_deposits_teller_tgl ON teller_deposits (user_teller_id, tanggal_setor);
CREATE INDEX idx_teller_deposits_norek ON teller_deposits (nomor_rekening_kredit);
CREATE INDEX idx_teller_deposits_status ON teller_deposits (status);

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_teller_setoran', '4A.1')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
