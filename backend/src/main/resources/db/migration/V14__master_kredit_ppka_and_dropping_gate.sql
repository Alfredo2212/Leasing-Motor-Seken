-- Phase 3.2.1 — Mapping PPKA 3 leaf (singleton) + leaf smoke untuk uji gate dropping
-- Nama tabel mengikuti blueprint: master_kredit_ppka_coa
-- Master Kredit penuh (jenis biaya Pair 1/2) = Module 6

-- Leaf smoke PPKA (level 2 di bawah root; dianggap leaf selama belum punya anak)
INSERT INTO chart_of_accounts (
    kode, nama, keterangan, level, parent_id, is_root_locked, is_amortisasi, used_flag
)
SELECT
    '110901',
    'Aset Pencadangan PPKA (smoke)',
    'Leaf uji gate dropping Section 3.2 — boleh diganti Module 6',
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
    '510901',
    'Beban Pencadangan PPKA (smoke)',
    'Leaf uji gate dropping Section 3.2 — boleh diganti Module 6',
    2,
    r.id,
    FALSE,
    FALSE,
    FALSE
FROM chart_of_accounts r
WHERE r.kode = '500000'
ON CONFLICT (kode) DO NOTHING;

INSERT INTO chart_of_accounts (
    kode, nama, keterangan, level, parent_id, is_root_locked, is_amortisasi, used_flag
)
SELECT
    '410901',
    'Pendapatan Pemulihan PPKA (smoke)',
    'Leaf uji gate dropping Section 3.2 — boleh diganti Module 6',
    2,
    r.id,
    FALSE,
    FALSE,
    FALSE
FROM chart_of_accounts r
WHERE r.kode = '400000'
ON CONFLICT (kode) DO NOTHING;

CREATE TABLE master_kredit_ppka_coa (
    id                            SMALLINT PRIMARY KEY DEFAULT 1,
    coa_aset_pencadangan_id       BIGINT NULL,
    coa_beban_pencadangan_id      BIGINT NULL,
    coa_pendapatan_pemulihan_id   BIGINT NULL,
    updated_at                    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT ck_master_kredit_ppka_singleton CHECK (id = 1),
    CONSTRAINT fk_ppka_coa_aset
        FOREIGN KEY (coa_aset_pencadangan_id) REFERENCES chart_of_accounts (id),
    CONSTRAINT fk_ppka_coa_beban
        FOREIGN KEY (coa_beban_pencadangan_id) REFERENCES chart_of_accounts (id),
    CONSTRAINT fk_ppka_coa_pendapatan
        FOREIGN KEY (coa_pendapatan_pemulihan_id) REFERENCES chart_of_accounts (id)
);

-- Singleton kosong (gate drop akan gagal sampai diisi)
INSERT INTO master_kredit_ppka_coa (id)
VALUES (1)
ON CONFLICT (id) DO NOTHING;

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_master_kredit_ppka', '3.2.1')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
