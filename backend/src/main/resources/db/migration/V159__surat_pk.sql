-- Surat PK (Pengajuan Kredit / Surat PK, modul add-on SURAT_PK).
-- Menyimpan overwrite dan isian manual per kredit. Data nasabah, kredit, dan agunan tidak diubah.
-- debtor_id dan agunan_id sengaja tanpa FK: keduanya catatan saat disimpan dan dipakai untuk
-- mendeteksi pergantian nasabah atau agunan yang dipindah. Kedua tabel ikut factory wipe.

CREATE TABLE surat_pk (
    loan_contract_id    BIGINT       PRIMARY KEY REFERENCES loan_contracts (id) ON DELETE CASCADE,
    debtor_id           BIGINT       NOT NULL,
    agunan_id           BIGINT       NULL,
    nasabah_diganti     BOOLEAN      NOT NULL DEFAULT FALSE,
    versi               BIGINT       NOT NULL DEFAULT 1,
    updated_by_user_id  BIGINT       NULL REFERENCES users (id),
    updated_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT ck_surat_pk_versi CHECK (versi >= 1)
);

CREATE INDEX idx_surat_pk_debtor ON surat_pk (debtor_id);

-- agunan_id terisi hanya untuk field kendaraan yang menempel ke satu agunan.
-- nilai NULL berarti field sengaja dikosongkan.
CREATE TABLE surat_pk_nilai (
    id                BIGSERIAL    PRIMARY KEY,
    loan_contract_id  BIGINT       NOT NULL REFERENCES surat_pk (loan_contract_id) ON DELETE CASCADE,
    agunan_id         BIGINT       NULL,
    kode_field        VARCHAR(64)  NOT NULL,
    nilai             TEXT         NULL,
    nilai_asli        TEXT         NULL
);

CREATE UNIQUE INDEX uq_surat_pk_nilai
    ON surat_pk_nilai (loan_contract_id, COALESCE(agunan_id, 0), kode_field);
