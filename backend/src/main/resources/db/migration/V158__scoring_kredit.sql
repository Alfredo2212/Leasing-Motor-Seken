-- Scoring Kredit (Pengajuan Kredit / Scoring) + Master / Parameter Scoring (MASTER_SCORING).
-- CORE, tidak di-gate lisensi EDGE. Input, salinan parameter dan hasil hitung disimpan jsonb.
-- Seed parameter harus identik dengan ScoringParameterDefaults (dijaga ScoringParameterSeedTest).

CREATE TABLE scoring_parameter (
    id          SMALLINT     PRIMARY KEY DEFAULT 1,
    data        JSONB        NOT NULL,
    updated_by  BIGINT       NULL REFERENCES users (id),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT ck_scoring_parameter_singleton CHECK (id = 1)
);

CREATE TABLE scoring_nomor_counter (
    tahun      INTEGER PRIMARY KEY,
    last_urut  INTEGER NOT NULL
);

CREATE TABLE scoring_kredit (
    id                  BIGSERIAL      PRIMARY KEY,
    nomor_scoring       VARCHAR(32)    NOT NULL,
    nomor_tahun         INTEGER        NOT NULL,
    nomor_urut          INTEGER        NOT NULL,
    status              VARCHAR(16)    NOT NULL DEFAULT 'DRAFT',
    nama_pemohon        VARCHAR(160)   NOT NULL,
    nominal_permohonan  NUMERIC(18, 2) NULL,
    total_skor          NUMERIC(5, 2)  NULL,
    kesimpulan          VARCHAR(32)    NULL,
    input               JSONB          NOT NULL,
    parameter_snapshot  JSONB          NOT NULL,
    hasil               JSONB          NOT NULL,
    kode_cabang         VARCHAR(3)     NULL,
    created_by_user_id  BIGINT         NULL REFERENCES users (id),
    finalized_at        TIMESTAMPTZ    NULL,
    created_at          TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_scoring_kredit_nomor UNIQUE (nomor_scoring),
    CONSTRAINT uq_scoring_kredit_tahun_urut UNIQUE (nomor_tahun, nomor_urut),
    CONSTRAINT ck_scoring_kredit_status CHECK (status IN ('DRAFT', 'FINAL'))
);

CREATE INDEX idx_scoring_kredit_created_at ON scoring_kredit (created_at DESC);

INSERT INTO scoring_parameter (id, data)
VALUES (1, $scoring_param$
{
  "character": [
    {"label": "Kelengkapan Data Kredit", "tipe": "MANUAL", "bobot": {"TUNGGAL": 40}},
    {"label": "Kejujuran/Terbuka", "tipe": "MANUAL", "bobot": {"TUNGGAL": 20}},
    {"label": "Ketepatan pembayaran angsuran kredit", "tipe": "MANUAL", "bobot": {"TUNGGAL": 40}}
  ],
  "capacity": [
    {"label": "Manajemen SDM", "tipe": "MANUAL", "bobot": {"PERORANGAN": 0, "BADAN_USAHA": 20}},
    {"label": "Kemampuan pengelolaan/pelaksanaan tugas", "tipe": "MANUAL", "bobot": {"PERORANGAN": 100, "BADAN_USAHA": 20}},
    {"label": "Pertumbuhan aset", "tipe": "PERTUMBUHAN_ASET", "bobot": {"PERORANGAN": 0, "BADAN_USAHA": 10}},
    {"label": "Net Profit Margin", "tipe": "NPM", "bobot": {"PERORANGAN": 0, "BADAN_USAHA": 10}},
    {"label": "ISCR", "tipe": "ISCR", "bobot": {"PERORANGAN": 0, "BADAN_USAHA": 10}},
    {"label": "DSCR", "tipe": "DSCR", "bobot": {"PERORANGAN": 0, "BADAN_USAHA": 30}}
  ],
  "capital": [
    {"label": "Tahun Kendaraan", "tipe": "MANUAL", "bobot": {"PENGUSAHA": 40, "NON_PENGUSAHA": 0}},
    {"label": "DP / Taksasi", "tipe": "MANUAL", "bobot": {"PENGUSAHA": 60, "NON_PENGUSAHA": 0}}
  ],
  "condition": [
    {"label": "Pertumbuhan omzet / Kestabilan penjualan", "tipe": "MANUAL", "bobot": {"PENGUSAHA": 30, "NON_PENGUSAHA": 0}},
    {"label": "Faktor konsumen", "tipe": "MANUAL", "bobot": {"PENGUSAHA": 20, "NON_PENGUSAHA": 0}},
    {"label": "Kesinambungan pasokan", "tipe": "MANUAL", "bobot": {"PENGUSAHA": 10, "NON_PENGUSAHA": 0}},
    {"label": "Kecakapan dalam berusaha/bekerja", "tipe": "MANUAL", "bobot": {"PENGUSAHA": 30, "NON_PENGUSAHA": 100}},
    {"label": "Faktor eksternal", "tipe": "MANUAL", "bobot": {"PENGUSAHA": 10, "NON_PENGUSAHA": 0}}
  ],
  "collateral": [
    {"label": "Jenis Agunan", "tipe": "JENIS_AGUNAN", "bobot": {"TUNGGAL": 10}},
    {"label": "Nilai Agunan terhadap Plafon Kredit", "tipe": "RASIO_AGUNAN", "bobot": {"TUNGGAL": 90}}
  ],
  "ambangCapacity": {
    "pertumbuhanAsetPersen": [2, 5, 10, 15],
    "npmPersen": [0.5, 1, 2, 5],
    "iscr": [1, 1.5, 1.8, 2],
    "dscr": [1, 1.2, 1.5, 2]
  },
  "ambangRasioAgunan": [0.8, 0.9, 1, 1.25],
  "jenisAgunan": [
    {"nama": "Tanpa Agunan", "skala": 1},
    {"nama": "Girik", "skala": 2},
    {"nama": "BPKB", "skala": 3},
    {"nama": "SHM", "skala": 4},
    {"nama": "SHGB", "skala": 5},
    {"nama": "Tabungan", "skala": 5},
    {"nama": "Deposito", "skala": 5}
  ],
  "bobotRekap": {
    "ktaPengusaha": {"character": 40, "capacity": 20, "capital": 20, "condition": 20, "collateral": 0},
    "ktaNonPengusaha": {"character": 50, "capacity": 30, "capital": 0, "condition": 20, "collateral": 0},
    "nonKtaPengusaha": {"character": 20, "capacity": 20, "capital": 20, "condition": 20, "collateral": 20},
    "nonKtaNonPengusaha": {"character": 30, "capacity": 30, "capital": 0, "condition": 20, "collateral": 20}
  },
  "batasAtasKategori": [2, 3, 3.8, 4.8, 5],
  "minimumCollateral": 3,
  "faktorPengurangPihakLainPersen": 10,
  "defaultInput": {
    "nilaiLikuidasiPersen": 70,
    "danaTersediaPersen": 30,
    "jangkaWaktuBulan": 24,
    "sukuBungaFlatPerBulanPersen": 2.8
  }
}
$scoring_param$::jsonb)
ON CONFLICT (id) DO NOTHING;

INSERT INTO user_menus (user_id, menu_code)
SELECT u.id, 'MASTER_SCORING'
FROM users u
WHERE u.username = 'admin'
ON CONFLICT (user_id, menu_code) DO NOTHING;

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_scoring_kredit', 'V158')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
