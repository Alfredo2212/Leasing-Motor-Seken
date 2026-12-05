-- Lainnya jual habis tetap AKTIF: kuantitas 0 dan harga 0 boleh.
-- Limit Persediaan per cabang, pola limit_inventaris / limit_bdd.

ALTER TABLE transaksi_persediaan DROP CONSTRAINT ck_persediaan_harga_pos;

ALTER TABLE transaksi_persediaan
    ADD CONSTRAINT ck_persediaan_harga_pos CHECK (
        harga > 0
        OR (jenis = 'LAINNYA' AND kuantitas = 0 AND harga = 0)
    );

ALTER TABLE transaksi_persediaan
    ADD CONSTRAINT ck_persediaan_lainnya_nol CHECK (
        jenis <> 'LAINNYA'
        OR kuantitas IS NULL
        OR kuantitas > 0
        OR (kuantitas = 0 AND harga = 0)
    );

ALTER TABLE user_limits
    ADD COLUMN limit_persediaan NUMERIC(18, 2) NULL;
