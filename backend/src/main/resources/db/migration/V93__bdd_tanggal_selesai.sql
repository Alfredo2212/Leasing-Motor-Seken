-- BDD: status SELESAI + tanggal_selesai (penyelesaian otomatis via EOD Pair 2).
-- Backfill: header AKTIF yang seluruh baris amor sudah POSTED (minimal 1 baris).

ALTER TABLE transaksi_bdd
    DROP CONSTRAINT IF EXISTS ck_transaksi_bdd_status;

ALTER TABLE transaksi_bdd
    ADD CONSTRAINT ck_transaksi_bdd_status CHECK (
        status IN ('MENUNGGU_OTOR', 'AKTIF', 'DITOLAK', 'SELESAI')
    );

ALTER TABLE transaksi_bdd
    ADD COLUMN IF NOT EXISTS tanggal_selesai DATE NULL;

UPDATE transaksi_bdd b
SET
    status = 'SELESAI',
    tanggal_selesai = (
        SELECT MAX(l.tgl_jatuh_tempo)
        FROM transaksi_bdd_amor_lines l
        WHERE l.transaksi_bdd_id = b.id
    ),
    updated_at = NOW()
WHERE b.status = 'AKTIF'
  AND EXISTS (
      SELECT 1
      FROM transaksi_bdd_amor_lines l
      WHERE l.transaksi_bdd_id = b.id
  )
  AND NOT EXISTS (
      SELECT 1
      FROM transaksi_bdd_amor_lines l
      WHERE l.transaksi_bdd_id = b.id
        AND l.status <> 'POSTED'
  );

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_bdd_tanggal_selesai', '1')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
