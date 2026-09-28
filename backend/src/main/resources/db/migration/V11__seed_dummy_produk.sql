-- Prep Section 3.1 — seed produk dummy untuk smoke form kredit
-- Idempotent: ON CONFLICT (kode) DO NOTHING

INSERT INTO products (kode, nama, aktif, keterangan)
VALUES (
    'PRD-SMOKE',
    'Kredit Motor Seken (Smoke)',
    TRUE,
    'Seed dummy untuk smoke Section 3.1 — boleh dipakai di form kredit draft'
)
ON CONFLICT (kode) DO NOTHING;

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('seed_produk_smoke', '3.1-prep')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
