-- Mode penalty pelunasan per produk (dasar = pokok only; lihat Early Payoff Phase 2+)

ALTER TABLE products
    ADD COLUMN IF NOT EXISTS mode_penalty_pelunasan VARCHAR(64) NULL;

ALTER TABLE products DROP CONSTRAINT IF EXISTS ck_products_mode_penalty_pelunasan;
ALTER TABLE products
    ADD CONSTRAINT ck_products_mode_penalty_pelunasan CHECK (
        mode_penalty_pelunasan IS NULL
        OR mode_penalty_pelunasan IN (
            'SISA_POKOK',
            'SISA_POKOK_EFEKTIF'
        )
    );

-- Default untuk produk existing / null: SISA_POKOK_EFEKTIF
UPDATE products
SET mode_penalty_pelunasan = 'SISA_POKOK_EFEKTIF'
WHERE mode_penalty_pelunasan IS NULL;

ALTER TABLE products
    ALTER COLUMN mode_penalty_pelunasan SET DEFAULT 'SISA_POKOK_EFEKTIF';
