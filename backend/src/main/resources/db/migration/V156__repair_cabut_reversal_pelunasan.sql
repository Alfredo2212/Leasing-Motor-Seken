-- Perbaiki bukti yang tersangkut MENUNGGU_OTOR padahal request otorisasinya sudah dicabut.
-- Hanya status bukti; jurnal, saldo, dan baris POSTED tidak disentuh.

UPDATE transaksi_reversals t
SET status = 'DIBATALKAN',
    updated_at = NOW()
FROM otorisasi_requests r
WHERE r.id = t.otorisasi_request_id
  AND r.status = 'DIBATALKAN'
  AND t.status = 'MENUNGGU_OTOR';

UPDATE transaksi_early_payoffs t
SET status = 'DIBATALKAN',
    updated_at = NOW()
FROM otorisasi_requests r
WHERE r.id = t.otorisasi_request_id
  AND r.status = 'DIBATALKAN'
  AND t.status = 'MENUNGGU_OTOR';

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_repair_cabut_reversal_pelunasan', 'V156')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
