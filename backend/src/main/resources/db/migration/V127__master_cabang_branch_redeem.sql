-- PHASE 10.1 — Master Cabang + log redeem lisensi BRANCH (seat ketat).

CREATE TABLE master_cabang (
    kode_cabang   CHAR(3)       NOT NULL,
    nama          VARCHAR(128)  NULL,
    aktif         BOOLEAN       NOT NULL DEFAULT FALSE,
    created_at    TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    CONSTRAINT pk_master_cabang PRIMARY KEY (kode_cabang),
    CONSTRAINT ck_master_cabang_kode CHECK (kode_cabang ~ '^[0-9]{3}$')
);

CREATE INDEX idx_master_cabang_aktif ON master_cabang (aktif);

-- Seed pusat MVP (termasuk bersama Lisensi CORE).
INSERT INTO master_cabang (kode_cabang, nama, aktif)
VALUES ('001', 'Pusat', TRUE)
ON CONFLICT (kode_cabang) DO NOTHING;

CREATE TABLE license_branch_redeems (
    id            BIGSERIAL     PRIMARY KEY,
    seat          INTEGER       NOT NULL,
    nonce         VARCHAR(256)  NOT NULL,
    kode_cabang   CHAR(3)       NOT NULL REFERENCES master_cabang (kode_cabang),
    redeemed_at   TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_license_branch_redeems_nonce UNIQUE (nonce),
    CONSTRAINT uq_license_branch_redeems_seat UNIQUE (seat),
    CONSTRAINT ck_license_branch_redeems_seat CHECK (seat >= 2)
);

CREATE INDEX idx_license_branch_redeems_kode ON license_branch_redeems (kode_cabang);

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_master_cabang_branch_redeem', 'V127')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
