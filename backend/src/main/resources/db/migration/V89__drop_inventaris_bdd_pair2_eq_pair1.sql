-- Pair 2 Kredit tidak lagi wajib sama dengan Pair 1 Debet (Inventaris + BDD).
-- Free slots: Pair 1 Kredit / Pair 2 Debet / Pair 2 Kredit — leaf bebas dengan exclude Master Transaksi.

ALTER TABLE transaksi_inventaris
    DROP CONSTRAINT IF EXISTS ck_transaksi_inventaris_pair2_kredit;

ALTER TABLE transaksi_bdd
    DROP CONSTRAINT IF EXISTS ck_transaksi_bdd_pair2_kredit;

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_inventaris_bdd_free_pair2_coa', '1')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
