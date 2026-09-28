-- Phase 1.4.3 — Master Parameter (Auto Debet, JTO, Hari Libur, Kolek, Pelunasan)
-- Seed idempotent; engine EOD/auto debet belum diimplementasi

-- Auto Debet (singleton)
CREATE TABLE auto_debet_settings (
    id                SMALLINT       PRIMARY KEY DEFAULT 1,
    thresh_denda_pct  NUMERIC(8, 4)  NOT NULL,
    mode_denda        VARCHAR(64)    NOT NULL,
    updated_at        TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    CONSTRAINT ck_auto_debet_singleton CHECK (id = 1),
    CONSTRAINT ck_auto_debet_mode CHECK (
        mode_denda IN (
            'SISA_PB',
            'FULL_SAMPAI_SALAH_SATU_NOL',
            'FULL_SAMPAI_KEDUANYA_NOL'
        )
    )
);

INSERT INTO auto_debet_settings (id, thresh_denda_pct, mode_denda)
VALUES (1, 0.5, 'SISA_PB')
ON CONFLICT (id) DO NOTHING;

-- JTO (singleton) — default HITUNG_LIBUR_NORMAL
CREATE TABLE jto_settings (
    id           SMALLINT     PRIMARY KEY DEFAULT 1,
    mode_jto     VARCHAR(64)  NOT NULL,
    updated_at   TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT ck_jto_singleton CHECK (id = 1),
    CONSTRAINT ck_jto_mode CHECK (
        mode_jto IN ('HITUNG_LIBUR_NORMAL', 'WADAH_TUNGGAK_LIBUR')
    )
);

INSERT INTO jto_settings (id, mode_jto)
VALUES (1, 'HITUNG_LIBUR_NORMAL')
ON CONFLICT (id) DO NOTHING;

-- Hari libur — libur_fix (pola minggu; 1=Senin … 7=Minggu ISO)
CREATE TABLE libur_fix (
    day_of_week  SMALLINT PRIMARY KEY,
    CONSTRAINT ck_libur_fix_dow CHECK (day_of_week BETWEEN 1 AND 7)
);

-- Seed Sabtu(6) + Minggu(7)
INSERT INTO libur_fix (day_of_week) VALUES (6)
ON CONFLICT (day_of_week) DO NOTHING;
INSERT INTO libur_fix (day_of_week) VALUES (7)
ON CONFLICT (day_of_week) DO NOTHING;

CREATE TABLE libur_tambahan (
    tanggal  DATE PRIMARY KEY
);

CREATE TABLE hari_masuk_override (
    tanggal  DATE PRIMARY KEY
);

-- Kolektibilitas KOL1–5 (tetap 5 baris)
CREATE TABLE kolektibilitas (
    kol                  SMALLINT       PRIMARY KEY,
    hari_min             INT            NOT NULL,
    hari_max             INT            NULL,
    ppka_pct             NUMERIC(8, 4)  NULL,
    urutan_pemotongan    VARCHAR(16)    NOT NULL,
    updated_at           TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    CONSTRAINT ck_kolek_kol CHECK (kol BETWEEN 1 AND 5),
    CONSTRAINT ck_kolek_hari CHECK (
        hari_min >= 0
        AND (hari_max IS NULL OR hari_max >= hari_min)
    ),
    CONSTRAINT ck_kolek_urutan CHECK (
        urutan_pemotongan IN (
            'P-B-D', 'P-D-B', 'B-P-D', 'B-D-P', 'D-P-B', 'D-B-P'
        )
    )
);

INSERT INTO kolektibilitas (kol, hari_min, hari_max, ppka_pct, urutan_pemotongan)
VALUES
    (1, 0,   30,  NULL, 'P-B-D'),
    (2, 31,  90,  NULL, 'P-B-D'),
    (3, 91,  180, NULL, 'P-B-D'),
    (4, 181, 360, NULL, 'P-B-D'),
    (5, 361, NULL, NULL, 'P-B-D')
ON CONFLICT (kol) DO NOTHING;

-- Pelunasan Dipercepat (singleton)
CREATE TABLE pelunasan_dipercepat_settings (
    id                     SMALLINT       PRIMARY KEY DEFAULT 1,
    mode_bunga             VARCHAR(64)    NOT NULL,
    penalty_pct_default    NUMERIC(8, 4)  NOT NULL,
    updated_at             TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    CONSTRAINT ck_pelunasan_singleton CHECK (id = 1),
    CONSTRAINT ck_pelunasan_mode_bunga CHECK (
        mode_bunga IN (
            'BUNGA_SAMPAI_JTO_LEWAT',
            'BUNGA_SAMPAI_AKHIR_KONTRAK',
            'BUNGA_PROPORSIONAL'
        )
    ),
    CONSTRAINT ck_pelunasan_penalty CHECK (penalty_pct_default >= 0)
);

INSERT INTO pelunasan_dipercepat_settings (id, mode_bunga, penalty_pct_default)
VALUES (1, 'BUNGA_SAMPAI_JTO_LEWAT', 1)
ON CONFLICT (id) DO NOTHING;

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_master_parameter', '1.4.3')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
