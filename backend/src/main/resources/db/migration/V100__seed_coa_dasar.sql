-- COA dasar untuk instalasi baru, disalin dari backup motokredit-20261009-162255.
-- Login Security Administrator tetap seed V2 (admin / Admin@123).
--
-- Upsert berdasarkan kode. used_flag tidak ditimpa (baris baru = false)
-- supaya akun yang belum pernah dijurnal tetap bisa dihapus.
-- Keterangan sisa uji ('uji Module 6.1' / 'pengganti …') dikosongkan.
-- Lima root tetap terkunci; nama dan keterangan root diselaraskan.

UPDATE chart_of_accounts SET is_coa_laba_rugi = FALSE WHERE is_coa_laba_rugi = TRUE;
UPDATE chart_of_accounts SET is_coa_laba_rugi_tahun_lalu = FALSE WHERE is_coa_laba_rugi_tahun_lalu = TRUE;

CREATE TEMP TABLE coa_dasar_seed (
    kode                          VARCHAR(6)  PRIMARY KEY,
    nama                          VARCHAR(128) NOT NULL,
    keterangan                    VARCHAR(255) NULL,
    level                         SMALLINT    NOT NULL,
    parent_kode                   VARCHAR(6)  NULL,
    is_amortisasi                 BOOLEAN     NOT NULL,
    is_coa_laba_rugi              BOOLEAN     NOT NULL,
    is_coa_laba_rugi_tahun_lalu   BOOLEAN     NOT NULL
);

INSERT INTO coa_dasar_seed (kode, nama, keterangan, level, parent_kode, is_amortisasi, is_coa_laba_rugi, is_coa_laba_rugi_tahun_lalu)
VALUES
    ('100000', 'ASET', 'Harta perusahaan (kas, bank, piutang, …)', 1, NULL, FALSE, FALSE, FALSE),
    ('200000', 'KEWAJIBAN', 'Kewajiban / titipan / hutang', 1, NULL, FALSE, FALSE, FALSE),
    ('300000', 'EKUITAS', 'Ekuitas pemilik', 1, NULL, FALSE, FALSE, FALSE),
    ('400000', 'PENDAPATAN', 'Pendapatan bunga, denda, penalty, …', 1, NULL, FALSE, FALSE, FALSE),
    ('500000', 'BEBAN', 'Beban operasional & terkait', 1, NULL, FALSE, FALSE, FALSE),
    ('110000', 'KAS', NULL, 2, '100000', FALSE, FALSE, FALSE),
    ('120000', 'PENEMPATAN PADA BANK LAIN', NULL, 2, '100000', FALSE, FALSE, FALSE),
    ('130000', 'KREDIT YANG DIBERIKAN', NULL, 2, '100000', FALSE, FALSE, FALSE),
    ('140000', 'PPKA', NULL, 2, '100000', FALSE, FALSE, FALSE),
    ('150000', 'ASET TETAP DAN INVENTARIS', NULL, 2, '100000', FALSE, FALSE, FALSE),
    ('190000', 'ASET LAIN LAIN', NULL, 2, '100000', FALSE, FALSE, FALSE),
    ('210000', 'TITIPAN NASABAH', NULL, 2, '200000', FALSE, FALSE, FALSE),
    ('220000', 'TITIPAN SEGERA', NULL, 2, '200000', FALSE, FALSE, FALSE),
    ('230000', 'TITIPAN LAINNYA', NULL, 2, '200000', FALSE, FALSE, FALSE),
    ('310000', 'MODAL', NULL, 2, '300000', FALSE, FALSE, FALSE),
    ('320000', 'LABA RUGI', NULL, 2, '300000', FALSE, FALSE, FALSE),
    ('410000', 'PENDAPATAN OPERASIONAL', NULL, 2, '400000', FALSE, FALSE, FALSE),
    ('420000', 'PENDAPATAN NON OPERASIONAL', NULL, 2, '400000', FALSE, FALSE, FALSE),
    ('510000', 'BEBAN OPERASIONAL', NULL, 2, '500000', FALSE, FALSE, FALSE),
    ('520000', 'BEBAN NON OPERASIONAL', NULL, 2, '500000', FALSE, FALSE, FALSE),
    ('111000', 'KAS', NULL, 3, '110000', FALSE, FALSE, FALSE),
    ('112000', 'KAS TELLER', NULL, 3, '110000', FALSE, FALSE, FALSE),
    ('121000', 'PENEMPATAN PADA BANK LAIN', NULL, 3, '120000', FALSE, FALSE, FALSE),
    ('131000', 'KREDIT YANG DIBERIKAN', NULL, 3, '130000', FALSE, FALSE, FALSE),
    ('141000', 'PPKA', NULL, 3, '140000', FALSE, FALSE, FALSE),
    ('151000', 'ASET TETAP DAN INVENTARIS', NULL, 3, '150000', FALSE, FALSE, FALSE),
    ('152000', 'INVENTARIS TIDAK BERWUJUD', NULL, 3, '150000', FALSE, FALSE, FALSE),
    ('191000', 'BIAYA DIBAYAR DIMUKA', NULL, 3, '190000', FALSE, FALSE, FALSE),
    ('192000', 'PERSEDIAAN', NULL, 3, '190000', FALSE, FALSE, FALSE),
    ('211000', 'TITIPAN NASABAH', NULL, 3, '210000', FALSE, FALSE, FALSE),
    ('221000', 'TITPAN PAJAK', NULL, 3, '220000', FALSE, FALSE, FALSE),
    ('222000', 'TITIPAN ASURANSI', NULL, 3, '220000', FALSE, FALSE, FALSE),
    ('231000', 'TITIPAN LAINNYA', NULL, 3, '230000', FALSE, FALSE, FALSE),
    ('311000', 'MODAL', NULL, 3, '310000', FALSE, FALSE, FALSE),
    ('321000', 'LABA RUGI', NULL, 3, '320000', FALSE, FALSE, FALSE),
    ('411000', 'PENDAPATAN BUNGA', NULL, 3, '410000', FALSE, FALSE, FALSE),
    ('412000', 'PENDAPATAN LAINNYA', NULL, 3, '410000', FALSE, FALSE, FALSE),
    ('421000', 'PENDAPATAN NON OPERASIONAL', NULL, 3, '420000', FALSE, FALSE, FALSE),
    ('511000', 'BEBAN GAJI', NULL, 3, '510000', FALSE, FALSE, FALSE),
    ('512000', 'BEBAN PENYUSUTAN', NULL, 3, '510000', FALSE, FALSE, FALSE),
    ('513000', 'BEBAN PPKA', NULL, 3, '510000', FALSE, FALSE, FALSE),
    ('514000', 'BEBAN DIBAYAR DIMUKA', NULL, 3, '510000', FALSE, FALSE, FALSE),
    ('515000', 'BEBAN BARANG DAN JASA', NULL, 3, '510000', FALSE, FALSE, FALSE),
    ('516000', 'TAKSIRAN PAJAK PENGHASILAN', NULL, 3, '510000', FALSE, FALSE, FALSE),
    ('521000', 'BEBAN NON OPERASIONAL', NULL, 3, '520000', FALSE, FALSE, FALSE),
    ('111100', 'KAS KHASANAH', NULL, 4, '111000', FALSE, FALSE, FALSE),
    ('112100', 'KAS TELLER', NULL, 4, '112000', FALSE, FALSE, FALSE),
    ('121100', 'GIRO', NULL, 4, '121000', FALSE, FALSE, FALSE),
    ('121200', 'TABUNGAN', NULL, 4, '121000', FALSE, FALSE, FALSE),
    ('121300', 'DEPOSITO', NULL, 4, '121000', FALSE, FALSE, FALSE),
    ('131100', 'BAKI DEBET', NULL, 4, '131000', FALSE, FALSE, FALSE),
    ('131200', 'PROVIS (AMOR)', NULL, 4, '131000', TRUE, FALSE, FALSE),
    ('131300', 'BIAYA TRANSAKSI AMOR', NULL, 4, '131000', TRUE, FALSE, FALSE),
    ('141100', 'PPKA', NULL, 4, '141000', FALSE, FALSE, FALSE),
    ('151100', 'TANAH DAN BANGUNAN', NULL, 4, '151000', FALSE, FALSE, FALSE),
    ('151200', 'KENDARAAN', NULL, 4, '151000', FALSE, FALSE, FALSE),
    ('151300', 'INVENTARIS', NULL, 4, '151000', FALSE, FALSE, FALSE),
    ('152100', 'INVENTARIS TIDAK BERWUJUD', NULL, 4, '152000', FALSE, FALSE, FALSE),
    ('191100', 'BIAYA DIBAYAR DIMUKA', NULL, 4, '191000', FALSE, FALSE, FALSE),
    ('192100', 'PERSEDIAAN', NULL, 4, '192000', FALSE, FALSE, FALSE),
    ('211100', 'TITIPAN NASABAH HDR', NULL, 4, '211000', FALSE, FALSE, FALSE),
    ('221100', 'TITIPAN PAJAK', NULL, 4, '221000', FALSE, FALSE, FALSE),
    ('222100', 'TITIPAN ASURANSI', NULL, 4, '222000', FALSE, FALSE, FALSE),
    ('231100', 'TITIPAN LAINNYA', NULL, 4, '231000', FALSE, FALSE, FALSE),
    ('311100', 'MODAL DASAR', NULL, 4, '311000', FALSE, FALSE, FALSE),
    ('311200', 'MODAL YG BLM DISETOR', NULL, 4, '311000', FALSE, FALSE, FALSE),
    ('321100', 'LABA RUGI TAHUN LALU', NULL, 4, '321000', FALSE, FALSE, FALSE),
    ('321200', 'LABA RUGI TAHUN BERJALAN', NULL, 4, '321000', FALSE, FALSE, FALSE),
    ('411100', 'PENDAPATAN BUNGA KREDIT', NULL, 4, '411000', FALSE, FALSE, FALSE),
    ('411200', 'PENDAPATAN BUNGA ABA', NULL, 4, '411000', FALSE, FALSE, FALSE),
    ('411300', 'PENDAPATAN PROVISI', NULL, 4, '411000', FALSE, FALSE, FALSE),
    ('411400', 'PENDAPATAN BIAYA TRANSAKSI', NULL, 4, '411000', FALSE, FALSE, FALSE),
    ('412100', 'PENDAPATAN LAINNYA', NULL, 4, '412000', FALSE, FALSE, FALSE),
    ('421100', 'PENDAPATAN NON OPERASIONAL', NULL, 4, '421000', FALSE, FALSE, FALSE),
    ('511100', 'BEBAN GAJI', NULL, 4, '511000', FALSE, FALSE, FALSE),
    ('512100', 'BEBAN PENYUSUTANASET TETAP DAN INVENTARIS', NULL, 4, '512000', FALSE, FALSE, FALSE),
    ('512200', 'BEBAN PENYUSUTAN INVENTARIS TIDAK BERWUJUD', NULL, 4, '512000', FALSE, FALSE, FALSE),
    ('513100', 'BEBAN PPKA', NULL, 4, '513000', FALSE, FALSE, FALSE),
    ('514100', 'BEBAN DIBAYAR DIMUKA ASURANSI', NULL, 4, '514000', FALSE, FALSE, FALSE),
    ('515100', 'BEBAN BARANG DAN JASA', NULL, 4, '515000', FALSE, FALSE, FALSE),
    ('516100', 'TAKSIRAN PAJAK PENGHASILAN', NULL, 4, '516000', FALSE, FALSE, FALSE),
    ('521100', 'BEBAN NON OPERASIONAL', NULL, 4, '521000', FALSE, FALSE, FALSE),
    ('111101', 'KAS KHASANAH', NULL, 5, '111100', FALSE, FALSE, FALSE),
    ('112101', 'KAS TELLER A', NULL, 5, '112100', FALSE, FALSE, FALSE),
    ('112102', 'KAS TELLER B', NULL, 5, '112100', FALSE, FALSE, FALSE),
    ('121101', 'GIRO BCA', NULL, 5, '121100', FALSE, FALSE, FALSE),
    ('121102', 'GIRO BNI', NULL, 5, '121100', FALSE, FALSE, FALSE),
    ('121103', 'GIRO MANDIRI', NULL, 5, '121100', FALSE, FALSE, FALSE),
    ('121201', 'TABUNGAN CIMB', NULL, 5, '121200', FALSE, FALSE, FALSE),
    ('121301', 'DEPOSITO BRI', NULL, 5, '121300', FALSE, FALSE, FALSE),
    ('131101', 'KREDIT MOTOR', NULL, 5, '131100', FALSE, FALSE, FALSE),
    ('131201', 'PROVISI AMOR', NULL, 5, '131200', TRUE, FALSE, FALSE),
    ('131301', 'BIAYA TRANSAKSI AMOR', NULL, 5, '131300', TRUE, FALSE, FALSE),
    ('141101', 'PPKA ABA (-)', NULL, 5, '141100', FALSE, FALSE, FALSE),
    ('141102', 'PPKA KREDIT (-)', NULL, 5, '141100', FALSE, FALSE, FALSE),
    ('151101', 'TANAH DAN BANGUNAN', NULL, 5, '151100', FALSE, FALSE, FALSE),
    ('151102', 'AKUM TANAH DAN BANGUNAN (-)', NULL, 5, '151100', FALSE, FALSE, FALSE),
    ('151201', 'KENDARAAN MOBIL', NULL, 5, '151200', FALSE, FALSE, FALSE),
    ('151202', 'AKUM KENDARAAN MOBIL (-)', NULL, 5, '151200', FALSE, FALSE, FALSE),
    ('151203', 'KENDARAAN MOTOR', NULL, 5, '151200', FALSE, FALSE, FALSE),
    ('151204', 'AKUM KENDARAAN MOTOR (-)', NULL, 5, '151200', FALSE, FALSE, FALSE),
    ('151301', 'INVENTARIS', NULL, 5, '151300', FALSE, FALSE, FALSE),
    ('151302', 'AKUM INVENTARIS (-)', NULL, 5, '151300', FALSE, FALSE, FALSE),
    ('152101', 'INVENTARIS TIDAK BERWUJUD', NULL, 5, '152100', FALSE, FALSE, FALSE),
    ('152102', 'AKUM INVENTARIS TIDAK BERWUJUD (-)', NULL, 5, '152100', FALSE, FALSE, FALSE),
    ('191101', 'BDD ASURANSI GEDUNG', NULL, 5, '191100', FALSE, FALSE, FALSE),
    ('191102', 'BDD ASURANSI KENDARAAN', NULL, 5, '191100', FALSE, FALSE, FALSE),
    ('192101', 'MATERAI', NULL, 5, '192100', FALSE, FALSE, FALSE),
    ('192102', 'HELM', NULL, 5, '192100', FALSE, FALSE, FALSE),
    ('192103', 'JAKET', NULL, 5, '192100', FALSE, FALSE, FALSE),
    ('211101', 'TITIPAN NASABAH', NULL, 5, '211100', FALSE, FALSE, FALSE),
    ('221101', 'PAJAK PASAL 21', NULL, 5, '221100', FALSE, FALSE, FALSE),
    ('221102', 'PAJAK PASAL 23', NULL, 5, '221100', FALSE, FALSE, FALSE),
    ('221103', 'PAJAK PASAL 25', NULL, 5, '221100', FALSE, FALSE, FALSE),
    ('222101', 'TITIPAN ASURANSI JIWA', NULL, 5, '222100', FALSE, FALSE, FALSE),
    ('222102', 'TITIPAN ASURANSI UMUM', NULL, 5, '222100', FALSE, FALSE, FALSE),
    ('231101', 'UTANG PAJAK', NULL, 5, '231100', FALSE, FALSE, FALSE),
    ('231102', 'TDP', NULL, 5, '231100', FALSE, FALSE, FALSE),
    ('231103', 'TITIPAN LAINNYA', NULL, 5, '231100', FALSE, FALSE, FALSE),
    ('311101', 'MODAL TUAN A', NULL, 5, '311100', FALSE, FALSE, FALSE),
    ('311102', 'MODAL TUAN B', NULL, 5, '311100', FALSE, FALSE, FALSE),
    ('311201', 'MODAL YG BLM DISETOR TUAN A (-)', NULL, 5, '311200', FALSE, FALSE, FALSE),
    ('311202', 'MODAL YG BLM DISETOR TUAN B (-)', NULL, 5, '311200', FALSE, FALSE, FALSE),
    ('321101', 'LABA RUGI TAHUN LALU', NULL, 5, '321100', FALSE, FALSE, TRUE),
    ('321201', 'LABA RUGI TAHUN BERJALAN', NULL, 5, '321200', FALSE, TRUE, FALSE),
    ('411101', 'PENDAPATAN BUNGA KREDIT MOTOR', NULL, 5, '411100', FALSE, FALSE, FALSE),
    ('411201', 'PENDAPATAN BUNGA GIRO', NULL, 5, '411200', FALSE, FALSE, FALSE),
    ('411202', 'PENDAPATAN BUNGA TABUNGAN', NULL, 5, '411200', FALSE, FALSE, FALSE),
    ('411203', 'PENDAPATAN BUNGA DEPOSITO', NULL, 5, '411200', FALSE, FALSE, FALSE),
    ('411301', 'PENDAPATAN PROVISI AMOR', NULL, 5, '411300', FALSE, FALSE, FALSE),
    ('411302', 'PENDAPATAN PROVISI NON AMOR', NULL, 5, '411300', FALSE, FALSE, FALSE),
    ('411401', 'PENDAPATAN BIAYA TRANSAKSI AMOR', NULL, 5, '411400', FALSE, FALSE, FALSE),
    ('412101', 'PENDAPATAN DENDA', NULL, 5, '412100', FALSE, FALSE, FALSE),
    ('412102', 'PENDAPATAN PENALTY', NULL, 5, '412100', FALSE, FALSE, FALSE),
    ('412103', 'PENDAPATAN ADMINISTRASI', NULL, 5, '412100', FALSE, FALSE, FALSE),
    ('412104', 'PEMULIHAN PPKA', NULL, 5, '412100', FALSE, FALSE, FALSE),
    ('412105', 'PENDAPATAN LAINNYA', NULL, 5, '412100', FALSE, FALSE, FALSE),
    ('421101', 'PENDAPATAN NON OPERASIONAL LAINNYA', NULL, 5, '421100', FALSE, FALSE, FALSE),
    ('511101', 'BEBAN GAJI POKOK', NULL, 5, '511100', FALSE, FALSE, FALSE),
    ('511102', 'BEBAN TUNJANGAN', NULL, 5, '511100', FALSE, FALSE, FALSE),
    ('512101', 'BEBAN PENYUSUTAN GEDUNG', NULL, 5, '512100', FALSE, FALSE, FALSE),
    ('512102', 'BEBAN PENYUSUTAN KENDARAAN', NULL, 5, '512100', FALSE, FALSE, FALSE),
    ('512103', 'BEBAN PENYUSUTAN INVENTARIS', NULL, 5, '512100', FALSE, FALSE, FALSE),
    ('512201', 'BEBAN PENYUSUTAN INVENTARIS TIDAK BERWUJUD', NULL, 5, '512200', FALSE, FALSE, FALSE),
    ('513101', 'BEBAN PPKA', NULL, 5, '513100', FALSE, FALSE, FALSE),
    ('514101', 'BEBAN DIBAYAR DIMUKA ASURANSI', NULL, 5, '514100', FALSE, FALSE, FALSE),
    ('515101', 'BEBAN LISTRIK', NULL, 5, '515100', FALSE, FALSE, FALSE),
    ('515102', 'BEBAN PDAM', NULL, 5, '515100', FALSE, FALSE, FALSE),
    ('515103', 'BEBAN ADMIN BANK', NULL, 5, '515100', FALSE, FALSE, FALSE),
    ('515104', 'BEBAN KOMISI', NULL, 5, '515100', FALSE, FALSE, FALSE),
    ('515105', 'BEBAN LAINNYA', NULL, 5, '515100', FALSE, FALSE, FALSE),
    ('516101', 'TAKSIRAN PAJAK PENGHASILAN', NULL, 5, '516100', FALSE, FALSE, FALSE),
    ('521101', 'BEBAN NON OPERASIONAL SUMBANGAN', NULL, 5, '521100', FALSE, FALSE, FALSE),
    ('521102', 'BEBAN NON OPERASIONAL LAINNYA', NULL, 5, '521100', FALSE, FALSE, FALSE);

-- Root: nama + keterangan saja. is_root_locked tidak diubah.
UPDATE chart_of_accounts AS c
SET nama = s.nama,
    keterangan = s.keterangan,
    updated_at = NOW()
FROM coa_dasar_seed s
WHERE c.kode = s.kode
  AND s.level = 1;

-- L2–L5 berurutan supaya parent sudah ada saat insert pertama.
-- Level 2
INSERT INTO chart_of_accounts (
    kode, nama, keterangan, level, parent_id,
    is_root_locked, is_amortisasi, used_flag, is_aktif,
    is_coa_laba_rugi, is_coa_laba_rugi_tahun_lalu
)
SELECT
    s.kode,
    s.nama,
    s.keterangan,
    s.level,
    p.id,
    FALSE,
    s.is_amortisasi,
    FALSE,
    TRUE,
    s.is_coa_laba_rugi,
    s.is_coa_laba_rugi_tahun_lalu
FROM coa_dasar_seed s
JOIN chart_of_accounts p ON p.kode = s.parent_kode
WHERE s.level = 2
ON CONFLICT (kode) DO UPDATE
SET nama = EXCLUDED.nama,
    keterangan = EXCLUDED.keterangan,
    level = EXCLUDED.level,
    parent_id = EXCLUDED.parent_id,
    is_amortisasi = EXCLUDED.is_amortisasi,
    is_aktif = TRUE,
    is_coa_laba_rugi = EXCLUDED.is_coa_laba_rugi,
    is_coa_laba_rugi_tahun_lalu = EXCLUDED.is_coa_laba_rugi_tahun_lalu,
    updated_at = NOW();

-- Level 3
INSERT INTO chart_of_accounts (
    kode, nama, keterangan, level, parent_id,
    is_root_locked, is_amortisasi, used_flag, is_aktif,
    is_coa_laba_rugi, is_coa_laba_rugi_tahun_lalu
)
SELECT
    s.kode,
    s.nama,
    s.keterangan,
    s.level,
    p.id,
    FALSE,
    s.is_amortisasi,
    FALSE,
    TRUE,
    s.is_coa_laba_rugi,
    s.is_coa_laba_rugi_tahun_lalu
FROM coa_dasar_seed s
JOIN chart_of_accounts p ON p.kode = s.parent_kode
WHERE s.level = 3
ON CONFLICT (kode) DO UPDATE
SET nama = EXCLUDED.nama,
    keterangan = EXCLUDED.keterangan,
    level = EXCLUDED.level,
    parent_id = EXCLUDED.parent_id,
    is_amortisasi = EXCLUDED.is_amortisasi,
    is_aktif = TRUE,
    is_coa_laba_rugi = EXCLUDED.is_coa_laba_rugi,
    is_coa_laba_rugi_tahun_lalu = EXCLUDED.is_coa_laba_rugi_tahun_lalu,
    updated_at = NOW();

-- Level 4
INSERT INTO chart_of_accounts (
    kode, nama, keterangan, level, parent_id,
    is_root_locked, is_amortisasi, used_flag, is_aktif,
    is_coa_laba_rugi, is_coa_laba_rugi_tahun_lalu
)
SELECT
    s.kode,
    s.nama,
    s.keterangan,
    s.level,
    p.id,
    FALSE,
    s.is_amortisasi,
    FALSE,
    TRUE,
    s.is_coa_laba_rugi,
    s.is_coa_laba_rugi_tahun_lalu
FROM coa_dasar_seed s
JOIN chart_of_accounts p ON p.kode = s.parent_kode
WHERE s.level = 4
ON CONFLICT (kode) DO UPDATE
SET nama = EXCLUDED.nama,
    keterangan = EXCLUDED.keterangan,
    level = EXCLUDED.level,
    parent_id = EXCLUDED.parent_id,
    is_amortisasi = EXCLUDED.is_amortisasi,
    is_aktif = TRUE,
    is_coa_laba_rugi = EXCLUDED.is_coa_laba_rugi,
    is_coa_laba_rugi_tahun_lalu = EXCLUDED.is_coa_laba_rugi_tahun_lalu,
    updated_at = NOW();

-- Level 5
INSERT INTO chart_of_accounts (
    kode, nama, keterangan, level, parent_id,
    is_root_locked, is_amortisasi, used_flag, is_aktif,
    is_coa_laba_rugi, is_coa_laba_rugi_tahun_lalu
)
SELECT
    s.kode,
    s.nama,
    s.keterangan,
    s.level,
    p.id,
    FALSE,
    s.is_amortisasi,
    FALSE,
    TRUE,
    s.is_coa_laba_rugi,
    s.is_coa_laba_rugi_tahun_lalu
FROM coa_dasar_seed s
JOIN chart_of_accounts p ON p.kode = s.parent_kode
WHERE s.level = 5
ON CONFLICT (kode) DO UPDATE
SET nama = EXCLUDED.nama,
    keterangan = EXCLUDED.keterangan,
    level = EXCLUDED.level,
    parent_id = EXCLUDED.parent_id,
    is_amortisasi = EXCLUDED.is_amortisasi,
    is_aktif = TRUE,
    is_coa_laba_rugi = EXCLUDED.is_coa_laba_rugi,
    is_coa_laba_rugi_tahun_lalu = EXCLUDED.is_coa_laba_rugi_tahun_lalu,
    updated_at = NOW();

DROP TABLE coa_dasar_seed;

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_coa_dasar', '1')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
