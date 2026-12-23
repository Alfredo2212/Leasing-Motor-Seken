-- INVENTARIS_SETTLE: transaksi_reversals.source_id berubah dari id inventaris ke
-- inventaris_penyelesaian_jejak.id, agar setiap penyelesaian bisa di-reverse sendiri.
-- journal_entries dan snapshot otorisasi tidak disentuh. Jangan edit V155 / V156.
--
-- POSTED       -> satu-satunya jejak reversed milik inventaris itu.
-- Status lain  -> jejak yang aktif saat pengajuan = jejak terakhir yang dibuat sebelum pengajuan
--                 (penyelesaian baru hanya mungkin setelah jejak sebelumnya di-reverse).
-- Baris yang tidak bisa dipastikan menggagalkan migrasi; tidak ada tebakan.

DO $$
DECLARE
    gagal TEXT;
BEGIN
    -- Tulis negatif dulu agar id jejak tidak bentrok dengan id inventaris lama di unique index.
    UPDATE transaksi_reversals r
    SET source_id = -j.id
    FROM inventaris_penyelesaian_jejak j
    WHERE r.source_table = 'INVENTARIS_SETTLE'
      AND r.status = 'POSTED'
      AND j.transaksi_inventaris_id = r.source_id
      AND j.reversed
      AND (SELECT COUNT(*)
           FROM inventaris_penyelesaian_jejak x
           WHERE x.transaksi_inventaris_id = r.source_id
             AND x.reversed) = 1;

    UPDATE transaksi_reversals r
    SET source_id = -j.id
    FROM inventaris_penyelesaian_jejak j
    WHERE r.source_table = 'INVENTARIS_SETTLE'
      AND r.status <> 'POSTED'
      AND j.transaksi_inventaris_id = r.source_id
      AND j.created_at < r.created_at
      -- Pengajuan yang masih menunggu harus menunjuk penyelesaian yang masih hidup.
      AND (r.status <> 'MENUNGGU_OTOR' OR NOT j.reversed)
      AND NOT EXISTS (
          SELECT 1
          FROM inventaris_penyelesaian_jejak x
          WHERE x.transaksi_inventaris_id = r.source_id
            AND x.id <> j.id
            AND x.created_at >= j.created_at
            AND x.created_at <= r.created_at);

    SELECT string_agg(
               format('id=%s inventaris=%s status=%s', id, source_id, status), E'\n' ORDER BY id)
    INTO gagal
    FROM transaksi_reversals
    WHERE source_table = 'INVENTARIS_SETTLE'
      AND source_id > 0;

    IF gagal IS NOT NULL THEN
        RAISE EXCEPTION
            'V157 gagal: jejak penyelesaian untuk bukti reversal berikut tidak dapat dipastikan. Periksa data dulu. Detail: %',
            gagal;
    END IF;

    UPDATE transaksi_reversals
    SET source_id = -source_id
    WHERE source_table = 'INVENTARIS_SETTLE';
END $$;

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_inventaris_settle_reversal_jejak_id', 'V157')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
