-- Produk dummy smoke bukan data instalasi. Katalog produk mulai kosong.
-- Kontrak yang masih menunjuk produk ini dilepas dulu (product_id boleh null).
-- Baris jenis biaya produk ikut terhapus lewat ON DELETE CASCADE.

UPDATE loan_contracts
   SET product_id = NULL
 WHERE product_id IN (SELECT id FROM products WHERE kode = 'PRD-SMOKE');

DELETE FROM products
 WHERE kode = 'PRD-SMOKE';

DELETE FROM app_meta
 WHERE meta_key = 'seed_produk_smoke';

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_drop_prd_smoke', 'V103')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
