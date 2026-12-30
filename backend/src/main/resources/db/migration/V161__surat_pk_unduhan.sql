-- Riwayat unduhan Surat PK. Menempel langsung ke kredit karena unduhan boleh dilakukan sebelum
-- Surat PK pernah disimpan. Ikut terhapus saat draft kredit dihapus dan saat factory wipe.
CREATE TABLE surat_pk_unduhan (
    id                BIGSERIAL    PRIMARY KEY,
    loan_contract_id  BIGINT       NOT NULL REFERENCES loan_contracts (id) ON DELETE CASCADE,
    user_id           BIGINT       NULL REFERENCES users (id),
    diunduh_pada      TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_surat_pk_unduhan_kredit ON surat_pk_unduhan (loan_contract_id, diunduh_pada DESC, id DESC);
