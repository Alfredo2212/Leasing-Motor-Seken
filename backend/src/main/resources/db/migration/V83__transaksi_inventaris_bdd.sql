-- Transaksi Inventaris / BDD + baris jadwal amortisasi flat (otorisasi & EOD Pair 2 di phase berikutnya).

CREATE TABLE IF NOT EXISTS transaksi_inventaris (
    id                          BIGSERIAL PRIMARY KEY,
    nomor_inventaris            VARCHAR(16)    NULL,
    jenis                       VARCHAR(24)    NOT NULL,
    user_transaksi_id           BIGINT         NOT NULL REFERENCES users (id),
    keterangan                  VARCHAR(1000)  NOT NULL,
    nominal                     NUMERIC(18, 2) NOT NULL,
    jangka_waktu_bulan          INT            NOT NULL,
    amor_mulai                  VARCHAR(32)    NOT NULL,
    tanggal_set                 DATE           NOT NULL,
    status                      VARCHAR(24)    NOT NULL,
    coa_pair1_debet_id          BIGINT         NOT NULL REFERENCES chart_of_accounts (id),
    coa_pair1_kredit_id         BIGINT         NOT NULL REFERENCES chart_of_accounts (id),
    coa_pair2_debet_id          BIGINT         NOT NULL REFERENCES chart_of_accounts (id),
    coa_pair2_kredit_id         BIGINT         NOT NULL REFERENCES chart_of_accounts (id),
    master_parent_coa_id        BIGINT         NOT NULL REFERENCES chart_of_accounts (id),
    otorisasi_request_id        BIGINT         NULL,
    pair1_journal_entry_id      BIGINT         NULL,
    created_at                  TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at                  TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    CONSTRAINT ck_transaksi_inventaris_jenis CHECK (
        jenis IN ('BERWUJUD', 'TIDAK_BERWUJUD')
    ),
    CONSTRAINT ck_transaksi_inventaris_nominal CHECK (nominal > 0),
    CONSTRAINT ck_transaksi_inventaris_jangka CHECK (jangka_waktu_bulan >= 1 AND jangka_waktu_bulan <= 600),
    CONSTRAINT ck_transaksi_inventaris_amor_mulai CHECK (
        amor_mulai IN ('AKHIR_BULAN_INI', 'AKHIR_BULAN_BERIKUTNYA')
    ),
    CONSTRAINT ck_transaksi_inventaris_status CHECK (
        status IN ('MENUNGGU_OTOR', 'AKTIF', 'DITOLAK')
    ),
    CONSTRAINT ck_transaksi_inventaris_pair2_kredit CHECK (
        coa_pair2_kredit_id = coa_pair1_debet_id
    )
);

CREATE UNIQUE INDEX uq_transaksi_inventaris_nomor
    ON transaksi_inventaris (nomor_inventaris)
    WHERE nomor_inventaris IS NOT NULL;

CREATE INDEX idx_transaksi_inventaris_user_tgl
    ON transaksi_inventaris (user_transaksi_id, tanggal_set);

CREATE INDEX idx_transaksi_inventaris_status
    ON transaksi_inventaris (status);

CREATE INDEX idx_transaksi_inventaris_otor
    ON transaksi_inventaris (otorisasi_request_id)
    WHERE otorisasi_request_id IS NOT NULL;

CREATE TABLE IF NOT EXISTS transaksi_inventaris_amor_lines (
    id                          BIGSERIAL PRIMARY KEY,
    transaksi_inventaris_id     BIGINT         NOT NULL REFERENCES transaksi_inventaris (id),
    no_bulan                    INT            NOT NULL,
    tgl_jatuh_tempo             DATE           NOT NULL,
    nominal                     NUMERIC(18, 2) NOT NULL,
    status                      VARCHAR(16)    NOT NULL DEFAULT 'PENDING',
    journal_entry_id            BIGINT         NULL,
    eod_run_id                  BIGINT         NULL,
    posted_at                   TIMESTAMPTZ    NULL,
    created_at                  TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    CONSTRAINT ck_trx_inv_amor_no CHECK (no_bulan >= 1),
    CONSTRAINT ck_trx_inv_amor_nominal CHECK (nominal > 0),
    CONSTRAINT ck_trx_inv_amor_status CHECK (status IN ('PENDING', 'POSTED')),
    CONSTRAINT uq_trx_inv_amor_no UNIQUE (transaksi_inventaris_id, no_bulan)
);

CREATE INDEX idx_trx_inv_amor_jt_status
    ON transaksi_inventaris_amor_lines (tgl_jatuh_tempo, status);

CREATE TABLE IF NOT EXISTS transaksi_bdd (
    id                          BIGSERIAL PRIMARY KEY,
    user_transaksi_id           BIGINT         NOT NULL REFERENCES users (id),
    keterangan                  VARCHAR(1000)  NOT NULL,
    nominal                     NUMERIC(18, 2) NOT NULL,
    jangka_waktu_bulan          INT            NOT NULL,
    amor_mulai                  VARCHAR(32)    NOT NULL,
    tanggal_set                 DATE           NOT NULL,
    status                      VARCHAR(24)    NOT NULL,
    coa_pair1_debet_id          BIGINT         NOT NULL REFERENCES chart_of_accounts (id),
    coa_pair1_kredit_id         BIGINT         NOT NULL REFERENCES chart_of_accounts (id),
    coa_pair2_debet_id          BIGINT         NOT NULL REFERENCES chart_of_accounts (id),
    coa_pair2_kredit_id         BIGINT         NOT NULL REFERENCES chart_of_accounts (id),
    master_parent_coa_id        BIGINT         NOT NULL REFERENCES chart_of_accounts (id),
    otorisasi_request_id        BIGINT         NULL,
    pair1_journal_entry_id      BIGINT         NULL,
    created_at                  TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at                  TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    CONSTRAINT ck_transaksi_bdd_nominal CHECK (nominal > 0),
    CONSTRAINT ck_transaksi_bdd_jangka CHECK (jangka_waktu_bulan >= 1 AND jangka_waktu_bulan <= 600),
    CONSTRAINT ck_transaksi_bdd_amor_mulai CHECK (
        amor_mulai IN ('AKHIR_BULAN_INI', 'AKHIR_BULAN_BERIKUTNYA')
    ),
    CONSTRAINT ck_transaksi_bdd_status CHECK (
        status IN ('MENUNGGU_OTOR', 'AKTIF', 'DITOLAK')
    ),
    CONSTRAINT ck_transaksi_bdd_pair2_kredit CHECK (
        coa_pair2_kredit_id = coa_pair1_debet_id
    )
);

CREATE INDEX idx_transaksi_bdd_user_tgl
    ON transaksi_bdd (user_transaksi_id, tanggal_set);

CREATE INDEX idx_transaksi_bdd_status
    ON transaksi_bdd (status);

CREATE INDEX idx_transaksi_bdd_otor
    ON transaksi_bdd (otorisasi_request_id)
    WHERE otorisasi_request_id IS NOT NULL;

CREATE TABLE IF NOT EXISTS transaksi_bdd_amor_lines (
    id                          BIGSERIAL PRIMARY KEY,
    transaksi_bdd_id            BIGINT         NOT NULL REFERENCES transaksi_bdd (id),
    no_bulan                    INT            NOT NULL,
    tgl_jatuh_tempo             DATE           NOT NULL,
    nominal                     NUMERIC(18, 2) NOT NULL,
    status                      VARCHAR(16)    NOT NULL DEFAULT 'PENDING',
    journal_entry_id            BIGINT         NULL,
    eod_run_id                  BIGINT         NULL,
    posted_at                   TIMESTAMPTZ    NULL,
    created_at                  TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    CONSTRAINT ck_trx_bdd_amor_no CHECK (no_bulan >= 1),
    CONSTRAINT ck_trx_bdd_amor_nominal CHECK (nominal > 0),
    CONSTRAINT ck_trx_bdd_amor_status CHECK (status IN ('PENDING', 'POSTED')),
    CONSTRAINT uq_trx_bdd_amor_no UNIQUE (transaksi_bdd_id, no_bulan)
);

CREATE INDEX idx_trx_bdd_amor_jt_status
    ON transaksi_bdd_amor_lines (tgl_jatuh_tempo, status);

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_transaksi_inventaris_bdd', 'V83')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
