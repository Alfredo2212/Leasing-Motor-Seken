-- Phase R1 — longgarkan bukti reverse agar siap jenis non-teller.
-- Teller tetap mengisi source_txn_code + source_kode_transaksi (kode 16 digit).
-- Jangan edit V48.

ALTER TABLE transaksi_reversals
    ALTER COLUMN source_txn_code DROP NOT NULL,
    ALTER COLUMN source_kode_transaksi DROP NOT NULL;
