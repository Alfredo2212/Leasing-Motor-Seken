-- Rincian ABA Giro + unique norek demand-deposit (Tabungan & Giro).
-- shared by Tabungan & Giro: one AKTIF per leaf; norek unik per (jenis, coa_id) semua status.
-- Deposito tetap pakai uq_rincian_aba_deposito_coa_norek (tidak diubah).

-- =============================================================================
-- PRECONDITION: gagal keras jika ada duplikat norek per leaf (jangan drop data).
-- Diagnostic (jalankan manual jika migrasi gagal):
--   SELECT jenis, coa_id, nomor_rekening, COUNT(*) AS cnt, array_agg(id ORDER BY id) AS ids
--   FROM rincian_aba
--   WHERE jenis IN ('TABUNGAN', 'GIRO')
--   GROUP BY jenis, coa_id, nomor_rekening
--   HAVING COUNT(*) > 1;
-- =============================================================================
DO $$
DECLARE
    dup_tabungan TEXT;
    dup_giro TEXT;
BEGIN
    SELECT string_agg(
               format('coa_id=%s norek=%s count=%s ids=%s',
                      coa_id, nomor_rekening, cnt, ids),
               E'\n'
           )
    INTO dup_tabungan
    FROM (
        SELECT coa_id,
               nomor_rekening,
               COUNT(*) AS cnt,
               array_agg(id ORDER BY id)::TEXT AS ids
        FROM rincian_aba
        WHERE jenis = 'TABUNGAN'
        GROUP BY coa_id, nomor_rekening
        HAVING COUNT(*) > 1
    ) d;

    IF dup_tabungan IS NOT NULL THEN
        RAISE EXCEPTION
            'V75 precondition gagal: duplikat nomor_rekening TABUNGAN per coa_id. Perbaiki data dulu (jangan drop diam-diam). Detail:%s%s',
            E'\n', dup_tabungan;
    END IF;

    SELECT string_agg(
               format('coa_id=%s norek=%s count=%s ids=%s',
                      coa_id, nomor_rekening, cnt, ids),
               E'\n'
           )
    INTO dup_giro
    FROM (
        SELECT coa_id,
               nomor_rekening,
               COUNT(*) AS cnt,
               array_agg(id ORDER BY id)::TEXT AS ids
        FROM rincian_aba
        WHERE jenis = 'GIRO'
        GROUP BY coa_id, nomor_rekening
        HAVING COUNT(*) > 1
    ) d;

    IF dup_giro IS NOT NULL THEN
        RAISE EXCEPTION
            'V75 precondition gagal: duplikat nomor_rekening GIRO per coa_id. Perbaiki data dulu (jangan drop diam-diam). Detail:%s%s',
            E'\n', dup_giro;
    END IF;
END $$;

-- Giro: maksimal satu baris AKTIF per leaf (mirror Tabungan).
CREATE UNIQUE INDEX uq_rincian_aba_aktif_coa_giro
    ON rincian_aba (coa_id)
    WHERE status = 'AKTIF' AND jenis = 'GIRO';

-- Tabungan & Giro: nomor rekening unik per leaf lintas semua status (reuse NONAKTIF dilarang).
CREATE UNIQUE INDEX uq_rincian_aba_tabungan_coa_norek
    ON rincian_aba (coa_id, nomor_rekening)
    WHERE jenis = 'TABUNGAN';

CREATE UNIQUE INDEX uq_rincian_aba_giro_coa_norek
    ON rincian_aba (coa_id, nomor_rekening)
    WHERE jenis = 'GIRO';

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_rincian_aba_giro_and_demand_norek', 'V75')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
