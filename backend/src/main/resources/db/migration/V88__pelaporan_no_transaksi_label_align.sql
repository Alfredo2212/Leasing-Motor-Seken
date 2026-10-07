-- Penyelarasan tampilan pelaporan (tanpa perubahan skema):
-- - Kolom bukti mutasi di Jurnal / Buku Besar / Nasabah / Transaksi memakai aturan
--   No. Transaksi: kodeTransaksi bila ada, else fallback slug jenis + stempel waktu
--   (lihat TransaksiNoBuktiHelper). Label UI seragam: "No. Transaksi".
-- - No. Referensi Internal kredit (REF/YYYY/XXXXX) tetap identitas kontrak
--   (Nominatif / Kredit) — bukan nomor bukti transaksi.
-- Migrasi dummy agar Flyway mencatat keputusan produk ini.
SELECT 1;
