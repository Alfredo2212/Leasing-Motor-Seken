# Surat PK

Spesifikasi dan rencana implementasi Surat PK. Untuk mulai mengerjakan, buka bagian 0.

Yang sudah diputus ditandai **PUTUS**. Yang masih terbuka ditandai **TANYA**. Yang baru usulan, belum dikunci, ditandai **USULAN**.

Sumber file yang dicek: `Surat-surat FINAL MSN COBA.xlsx` (dicek 29 Desember 2026; sheet lain dicek 30 Desember 2026).

Nama kerja sebelumnya: Surat Perjanjian Kredit. Nama menu yang dipakai sekarang: **Surat PK**.

---

## 0. Rencana implementasi

Bagian 0 adalah urutan pengerjaan. Bagian 1–10 adalah spesifikasi. Bagian 11 berisi semua pertanyaan terbuka. Bagian 12 adalah log diskusi.

### 0.1 Cara memakai dokumen ini

1. Kerjakan satu phase per sesi, misalnya "kerjakan PHASE 1.1".
2. Sebelum mulai, cek baris **Putuskan dulu**. Jika masih ada pertanyaan terbuka di bagian 11, tanyakan dulu.
3. Baca rujukan di **Spesifikasi**. Hanya yang bertanda **PUTUS** yang mengikat. **USULAN** perlu dikonfirmasi.
4. Jangan mengerjakan isi phase lain.
5. Jika spesifikasi bentrok dengan kode, berhenti dan tanya.
6. Setelah selesai, jalankan **Selesai jika**, perbarui status di 0.2, dan catat hasilnya di phase itu.

Aturan umum:

- Teks UI, pesan API, dan validasi dalam Bahasa Indonesia.
- Migrasi selalu file Flyway baru. Cek nomor terakhir di zona terkait saat phase dikerjakan. CORE dan HQ punya urutan sendiri.
- Setiap tabel baru yang berisi data Surat PK langsung didaftarkan ke `FactoryWipeService.CLEAR_TABLES` di phase yang sama (lihat 10.6).
- Ikuti aturan pemisahan modul di 10.7.
- Jangan menaikkan `VERSION` sampai rilis diminta.
- Jangan merilis ke klien sebelum Section 5 selesai.

### 0.2 Daftar phase

| Phase | Judul | Prasyarat | Status |
|---|---|---|---|
| 1.1 | Prototipe pengisian Excel | – | Selesai |
| 1.2 | Template kerja | 1.1 | Selesai |
| 1.3 | Katalog field dan penulis Excel | 1.2 | Selesai |
| 2.1 | Saklar modul, menu, dan akses | 1.3 | Selesai |
| 2.2 | Pencarian kredit dan pemuatan data | 2.1 | Selesai |
| 2.3 | Preview dan unduh Excel | 2.2 | Selesai |
| 3.1 | Simpan, overwrite, revert | 2.3 | Selesai |
| 3.2 | Pilihan multi-agunan | 3.1 | Selesai |
| 3.3 | Kasus tepi data tersimpan | 3.2 | Selesai |
| 4.1 | Pengaturan mapping di Master Kredit | 3.3 | Selesai |
| 4.2 | Status, ringkasan, dan peringatan | 4.1 | Selesai |
| 4.3 | Salin data dan riwayat unduhan | 4.1 | Selesai |
| 5.1 | Lisensi modul di CORE | 2.1 | Selesai |
| 5.2 | Penerbitan lisensi modul di HQ | 5.1 | Selesai |
| 5.3 | Format dan pemasangan paket EVANA | 4.1, 5.2 | Selesai |
| 5.4 | Paket add-on di HQ | 5.3 | Selesai |
| 6.1 | Template final dan jawaban klien | 1.2 | Menunggu persetujuan klien |
| 6.2 | Uji regresi | 4.2, 4.3, 5.4, 6.1 | Selesai |
| 6.3 | Uji terima klien | 6.2 | Menunggu persetujuan klien |

Hasil yang bisa dicoba: unduhan pertama setelah 2.3, fitur lengkap di lingkungan dev setelah Section 4, siap dipasang di klien setelah 6.3.

Pertanyaan untuk klien (6.1) sebaiknya dikirim sejak awal, karena jawabannya bisa lama. Daftarnya ada di 3.4.

### Section 1 — Fondasi Excel

#### PHASE 1.1 — Prototipe pengisian Excel

- **Putuskan dulu:** tidak ada.
- **Spesifikasi:** 3.1, 6.5.
- **Cakupan:** program atau tes kecil dengan Apache POI (sudah ada di `backend/pom.xml`) yang membuka salinan workbook dan mengisi beberapa sel Inputan: teks, NIK, angka, tanggal, dan sel kosong.
- **Di luar cakupan:** menu, database, endpoint.
- **Langkah:**
  1. Tulis ke salinan. File COBA asli tidak diubah.
  2. Pertahankan style sel dan pastikan `fullCalcOnLoad` tetap aktif.
  3. Ganti `J8` dengan tanggal tetap hanya untuk uji.
  4. Buka hasilnya di Microsoft Excel desktop.
- **Selesai jika:** 10 sheet ada, sheet hidden tetap hidden, logo, kotak teks, merged cell, dan area cetak utuh, rumus terhitung ulang, dan tidak ada peringatan perbaikan file. Catat hasil dan nama bulan yang muncul di `R8`/`R10`.
- **Stop & tanya jika:** POI merusak atau menghilangkan isi workbook.
- **Hasil (30 Desember 2026):** lulus. Diuji dengan Apache POI 5.4.0 dan Microsoft Excel desktop 16.0 berbahasa Inggris dengan format regional AS. Program uji tidak disimpan; pemeriksaannya diteruskan di tes 1.3.
  - 10 sheet ada, `Ringkasan_SPSB` dan `Logo` tetap hidden. Logo, kotak teks, merged cell, area cetak, page break, dan data validation utuh. Tidak ada peringatan perbaikan file.
  - Teks, NIK 16 digit, nol di depan, angka, tanggal, dan sel kosong tertulis benar. `K50`, terbilang, dan sheet lain terhitung ulang.
  - Dengan `J8` = 17 Agustus 2026, `R8` = `Senin, tanggal 17 Bulan August Tahun 2026` dan `R10` = `17 August 2026`. Nama hari Indonesia, nama bulan mengikuti bahasa Excel.
  - `fullCalcOnLoad` ternyata belum aktif di file COBA, jadi penulis Excel selalu mengaktifkannya.
  - POI memberi style kolom ke 14 sel kosong tanpa isi di `Kwitansi`, `Persetujuan_SB`, dan `Kw_kosong`. Yang berubah hanya font dan perataan sel kosong itu.
  - Format lain yang bergantung locale: `R45:R52` memakai `TEXT(...,"0.00")` dan tampil `20000000.00` di mesin uji (cache file: `10.500.000`). `J35`/`J37` dan `BAST_BPKB!J20`/`J22` memakai format tanggal bawaan Excel.

#### PHASE 1.2 — Template kerja

- **Putuskan dulu:** W-1, W-8 (sudah dijawab).
- **Spesifikasi:** 3.1, 3.2.
- **Cakupan:** salinan template untuk pengembangan.
- **Di luar cakupan:** perbaikan isi surat dari klien (6.1).
- **Langkah:**
  1. Kosongkan sel isian Inputan di salinan kerja, sesuai W-8.
  2. Arahkan `[1]Inputan!` ke `Inputan!` dan hapus external link, sesuai W-1.
  3. Simpan di lokasi lokal di luar `backend/src/main/resources`, supaya tidak ikut `app.jar`.
- **Selesai jika:** Excel tidak meminta pembaruan tautan dan sheet Penjamin mengikuti Inputan.
- **Hasil (30 Desember 2026):** lulus.
  - Template kerja ada di `data/suratpk/template-surat-pk.xlsx`, di luar git. Buat ulang dengan `python scripts/suratpk/siapkan_template.py`.
  - 51 sel isian Inputan dikosongkan. `J8` dan `J18` tetap rumus di template.
  - Lima rumus Penjamin membaca `Inputan!` dan external link dihapus. Sisa teks contoh di shared string dan cache hasil rumus ikut dibuang.
  - Excel tidak lagi menemukan tautan luar, dan `Penjamin!C22`, `A40`, `R70` mengikuti Inputan.
  - Sisa data contoh di sheet lain (3.2) masih ada, menunggu 6.1.

#### PHASE 1.3 — Katalog field dan penulis Excel

- **Putuskan dulu:** H-1, P-2, P-7, K-1, T-1 (sudah dijawab).
- **Spesifikasi:** 6.
- **Cakupan:** paket `com.motokredit.suratpk`.
- **Di luar cakupan:** pembacaan database, UI.
- **Langkah:**
  1. Definisikan tiap field: kode tetap, bagian, label, sel, tipe, dan jenis (jelas / ambigu / manual).
  2. Buat penulis Excel yang mengisi semua sel katalog dan menolak menimpa rumus di luar pengecualian yang disetujui.
  3. Buat formatter: tanggal terbilang `J9`, TTL, alamat, merk/tipe, pemecahan jatuh tempo.
- **Selesai jika:** tes unit lulus untuk tiap tipe, NIK 16 digit dan nol di depan utuh, serta rumus tidak berubah.
- **Hasil (30 Desember 2026):** 19 tes unit lulus. Hasil penulis juga dibuka di Excel.
  - Katalog 53 field di `suratpk.model.SuratPkField`. Nama konstanta adalah kode tetap.
  - `SuratPkIsian` memvalidasi nilai. Bentuk teks bakunya angka bertitik desimal dan tanggal ISO.
  - `SuratPkExcelWriter` menulis semua sel katalog. Field yang tidak diisi dianggap kosong. `J8` wajib diisi. `J18` tetap rumus kecuali diberi nilai atau sengaja dikosongkan.
  - `SuratPkFormatter` menyusun tanggal terbilang, TTL, alamat, merk/tipe, dan pecahan jatuh tempo. Bagian yang kosong dilewati.
  - Satu tes memakai template kerja lokal dan dilewati jika file itu tidak ada.

### Section 2 — Unduhan dasar

#### PHASE 2.1 — Saklar modul, menu, dan akses

- **Putuskan dulu:** M-2, M-4, M-6 (sudah dijawab).
- **Spesifikasi:** 9, 10.3, 10.7.
- **Cakupan:** pemeriksaan modul dan kerangka menu.
- **Di luar cakupan:** lisensi sungguhan (5.1), tab Master (4.1).
- **Langkah:**
  1. Buat antarmuka pemeriksaan modul dengan implementasi sementara khusus dev. Default mati, dan tidak bisa dinyalakan di build produksi.
  2. Tambah kode menu di `MenuCodes`, `MenuLabels`, dan `frontend/src/access/menuCatalog.ts`.
  3. Saring di `MenuAccessService` (`hasMenu`, `requireMenu`, `resolveMenus`) dan katalog `UserAdminController`.
  4. Kirim status modul ke frontend mengikuti pola `edgeLicensed`, karena `hasMenu` meloloskan superadmin.
  5. Tambah route di `App.tsx`, kartu di `PengajuanHubPage.tsx`, dan cek `AppShell.tsx`.
- **Selesai jika:** saat mati, menu tidak terlihat dan endpoint ditolak, termasuk untuk superadmin. Saat hidup, menu mengikuti hak akses. Menu lain tidak berubah.
- **Hasil (30 Desember 2026):** lulus. 6 tes unit dan uji di backend serta browser.
  - Pemeriksaan umum ada di `com.motokredit.addon.AddonModuleCheck` (`requireModule("SURAT_PK")`).
  - Saklar dev `ADDON_DEV_MODULES=SURAT_PK`, default mati. Cara mudah: `python scripts/suratpk/jalankan_dev.py`. `mvn spring-boot:run` tidak jalan dengan konfigurasi jar tipis saat ini, jadi skrip itu menjalankan `target/classes`. Saklar dan skrip ini sudah dihapus di 5.1.
  - Saklar hanya dihormati bila backend berjalan dari folder kelas. Saat berjalan dari jar, saklar diabaikan.
  - Menu `PENGAJUAN_SURAT_PK` di `/pengajuan/surat-pk`, setelah Scoring. Tanpa migrasi seed, sama seperti Scoring: superadmin otomatis, user lain diberi lewat Aktifkan Menu.
  - Saat modul mati, pemberian menu baru ditolak dan pemberian lama yang tersembunyi dipertahankan.
  - Status modul dikirim sebagai `activeModules` di status lisensi dan tersedia lewat `useBranding()`.

#### PHASE 2.2 — Pencarian kredit dan pemuatan data

- **Putuskan dulu:** U-1, U-3, U-5, K-5 (sudah dijawab).
- **Spesifikasi:** 4.3, 5, 6, 8, 9.
- **Cakupan:** endpoint baca milik Surat PK.
- **Di luar cakupan:** simpan, pilihan multi-agunan.
- **Langkah:**
  1. Endpoint cari kredit dengan `LaporanScopeService` dan `OperasionalListCabangSupport`, seperti `LoanContractController`.
  2. Endpoint detail yang memuat nasabah, kredit, agunan COMPLETE, dan tanggal sistem dari `SystemDateService`.
  3. Hitung nilai asli memakai mapping default. Simpan logika sumber di satu tempat agar 4.1 tinggal menyambungkan pilihan.
  4. Ambil default khusus klien dari konfigurasi dev sementara.
- **Selesai jika:** user dengan menu Surat PK saja bisa mencari kredit, kredit di luar cakupan cabang ditolak, dan tes mapping lulus.
- **Stop & tanya jika:** perlu mengubah perilaku service Kredit, Nasabah, atau Agunan.
- **Hasil (30 Desember 2026):** lulus. 13 tes unit dan uji API di backend.
  - `GET /api/pengajuan/surat-pk/kredit?q=&cabang=` dan `GET /api/pengajuan/surat-pk/kredit/{id}`.
  - Filter cabang daftar sama dengan menu Kredit. Detail dan unduhan menerima kredit dari cabang mana pun dalam cakupan user.
  - `SuratPkMapper` menghitung semua nilai asli. `SuratPkMappingKey` dan `SuratPkSumber` baru memuat sumber default dan Isi manual. Tiga sel jatuh tempo berbagi satu pilihan.
  - Default klien dibaca lewat `SuratPkPaket` dari `data/suratpk/default-surat-pk.json`, dibuat oleh `siapkan_template.py`. Tanpa file itu, Bertempat kosong. Sejak 5.3 default dibaca dari paket yang terpasang.
  - Kode Kredit, Nasabah, dan Agunan tidak diubah. Cabang kredit dan nama wilayah dibaca langsung dari repository karena service yang ada tidak menyediakannya.
  - Dua atau lebih agunan COMPLETE: data kendaraan kosong sampai 3.2.
  - Bila semua komponen penghasilan kosong, `K26` dibiarkan kosong. Nilai sumber yang tidak didukung Excel dilewati.

#### PHASE 2.3 — Preview dan unduh Excel

- **Putuskan dulu:** U-6, U-20, U-26 (sudah dijawab).
- **Spesifikasi:** 4.2, 7.
- **Cakupan:** halaman baca-saja dan tombol Unduh Excel di `frontend/src/pages/pengajuan/suratpk`.
- **Di luar cakupan:** edit dan indikator status lengkap.
- **Langkah:**
  1. Halaman pilih kredit dan preview per bagian.
  2. Endpoint unduh. Ganti karakter `/` pada no. referensi dan karakter terlarang lain di nama file.
- **Selesai jika:** alur pilih kredit sampai unduh berjalan di browser, termasuk untuk kredit dengan data kosong.
- **Hasil (30 Desember 2026):** lulus. Diuji di browser dengan user yang hanya punya menu Surat PK dan dengan superadmin, memakai salinan database sementara.
  - `GET /api/pengajuan/surat-pk/kredit/{id}/excel`. Contoh nama file: `Surat-PK-Budi Santoso-REF-2026-09101.xlsx`.
  - Preview satu halaman per bagian, menampilkan nilai dan sumber tiap field. `J18` menampilkan hasil rumus salin Alamat KTP.
  - Hasil unduhan dibuka di Excel dan rumusnya terhitung ulang. Template yang hilang hanya menggagalkan unduhan dengan pesan jelas.
  - 724 tes backend dan build frontend lulus.

### Section 3 — Pengeditan

#### PHASE 3.1 — Simpan, overwrite, revert

- **Putuskan dulu:** S-1, S-2, G-7, H-2 (sudah dijawab).
- **Spesifikasi:** 4.2, 4.4, 7, 8.3.
- **Cakupan:** penyimpanan per kredit dan pengeditan di layar.
- **Migrasi:** tabel data Surat PK dan nilai per field. Rancang skema agar muat untuk G-7 dan 3.3.
- **Langkah:**
  1. Simpan kode field, nilai, nilai asli saat disimpan, ID nasabah, agunan, penyimpan terakhir, dan versi baris.
  2. Daftarkan tabel ke factory wipe dan pastikan hapus draft kredit tetap jalan.
  3. Validasi tipe input. Simpan hanya untuk cabang home.
  4. UI edit, penanda diubah, revert, Simpan, dan info penyimpan terakhir.
  5. Unduhan memakai nilai tersimpan.
- **Selesai jika:** nilai bertahan setelah muat ulang, revert mengembalikan nilai terkini, data master tidak berubah, dan user cabang lain hanya bisa melihat dan mengunduh.
- **Hasil (30 Desember 2026):** lulus. Diuji dengan tes unit, API, dan browser pada salinan database sementara.
  - Migrasi `V159__surat_pk.sql`: tabel `surat_pk` dan `surat_pk_nilai`, keduanya masuk `FactoryWipeService.CLEAR_TABLES`. `debtor_id` dan `agunan_id` tanpa FK.
  - `PUT /api/pengajuan/surat-pk/kredit/{id}` hanya menerima field yang diubah. Penyimpanan lewat `SuratPkRepository` (JDBC).
  - Simpan memakai aturan cabang home yang sama dengan menu Kredit. User cabang lain melihat tampilan baca-saja.
  - Angka tidak boleh negatif. Hari jatuh tempo 1–31, Tahun dan Jangka waktu bilangan bulat. Mengosongkan field manual menghapus isiannya.
  - `GET /api/pengajuan/surat-pk/hari-tanggal` menghitung pratinjau `J9` saat `J8` diubah.
  - Nama file unduhan tetap memakai nama nasabah dari data master.
  - Peringatan perubahan belum disimpan berlaku untuk tombol Kembali, breadcrumb, dan muat ulang atau tutup tab. Navigasi lewat sidebar belum dicegat.

#### PHASE 3.2 — Pilihan multi-agunan

- **Putuskan dulu:** G-1 s/d G-6, G-8 (sudah dijawab).
- **Spesifikasi:** 8.
- **Cakupan:** pemilihan satu agunan dan penyimpanannya.
- **Selesai jika:** kasus 0, 1, dan 2+ agunan, penambahan agunan, pergantian pilihan, dan agunan yang dipindah berjalan sesuai keputusan.
- **Hasil (30 Desember 2026):** lulus. Diuji dengan tes unit, API, dan browser.
  - `GET /api/pengajuan/surat-pk/kredit/{id}?agunanId=` menampilkan pratinjau agunan lain. Pilihan tersimpan setelah Simpan.
  - Mengganti agunan saat ada perubahan kendaraan yang belum disimpan meminta konfirmasi. Perubahan di luar kendaraan dipertahankan.
  - Nilai kendaraan milik agunan yang dipindah tetap tersimpan di kredit asal dan tidak dipakai.

#### PHASE 3.3 — Kasus tepi data tersimpan

- **Putuskan dulu:** S-3, S-4 (sudah dijawab).
- **Spesifikasi:** 4.4, 10.6.
- **Cakupan:** pergantian nasabah, penanda nilai asli berubah, simpan bersamaan, hapus draft, factory wipe.
- **Selesai jika:** tiap kasus punya tes. Nilai nasabah lama tidak pernah ikut terunduh. `FactoryWipeClearTablesTest` dan tes wipe terkait lulus.
- **Hasil (30 Desember 2026):** lulus. 740 tes backend dan build frontend lulus. Hapus draft lewat API dan perintah TRUNCATE wipe diuji di database sementara.
  - Nilai DATA PENYEWA milik nasabah lama dihapus saat Surat PK dibuka, diunduh, atau disimpan. Simpanan dari form nasabah lama ditolak.
  - Pemberitahuan pergantian nasabah dan perubahan agunan tampil sampai Surat PK disimpan lagi.
  - Penanda nilai asli berubah membandingkan data sumber. Penanda hilang bila field dikembalikan atau diubah lalu disimpan.

### Section 4 — Pengaturan dan kelengkapan layar

#### PHASE 4.1 — Pengaturan mapping di Master Kredit

- **Putuskan dulu:** K-2, T-2 (sudah dijawab).
- **Spesifikasi:** 4.1, 5, 10.6.
- **Migrasi:** tabel pengaturan mapping, ikut factory wipe.
- **Langkah:**
  1. Implementasikan semua pilihan sumber yang disetujui.
  2. Endpoint mapping dijaga `MASTER_KREDIT` dan pemeriksaan modul.
  3. Tambah tab di `MasterKreditLayout` (`frontend/src/pages/master/MasterGroupPages.tsx`).
  4. Jika belum ada pengaturan tersimpan, pakai default paket.
- **Selesai jika:** perubahan mapping langsung terlihat di Surat PK, overwrite tetap dipertahankan, dan tab tersembunyi saat modul mati.
- **Hasil (30 Desember 2026):** lulus. Diuji dengan tes unit, API, dan browser pada salinan database sementara, termasuk saat modul mati.
  - Migrasi `V160__surat_pk_mapping.sql`: tabel `surat_pk_mapping` dan `surat_pk_mapping_versi`, keduanya masuk `FactoryWipeService.CLEAR_TABLES`.
  - `GET` dan `PUT /api/master/kredit/surat-pk`, dijaga `MASTER_KREDIT` dan pemeriksaan modul. Tab ada di `/master/kredit/surat-pk`, halamannya di `frontend/src/pages/pengajuan/suratpk`.
  - Hanya baris yang berbeda dari default paket yang disimpan. Tiap baris bisa dikembalikan ke bawaan. Halaman menampilkan pengubah terakhir, dan simpanan bersamaan ditolak.
  - Pokok, Bunga, Administrasi, dan Uang sewa tampil tanpa dropdown karena hanya punya Isi manual.
  - `J18` yang dipetakan ke Isi manual kini benar-benar kosong dan tidak lagi menyalin Alamat KTP.

#### PHASE 4.2 — Status, ringkasan, dan peringatan

- **Putuskan dulu:** P-6, D-2, U-7 s/d U-9, U-11 s/d U-18, U-21, U-22, U-24, U-25 (sudah dijawab).
- **Spesifikasi:** 5.1, 7.
- **Cakupan:** indikator kelengkapan dan peringatan sebelum unduh.
- **Selesai jika:** hitungan status benar dan unduh tetap bisa dilakukan saat ada data kosong.
- **Hasil (30 Desember 2026):** lulus. Diuji dengan tes unit backend dan frontend, serta di browser.
  - Backend menandai field opsional dan asal datanya. Hitungan status ada di `suratPkForm.ts` supaya ikut berubah saat diketik.
  - Rumus `K50` dihitung ulang di layar. Bila template nanti mengubah rumus itu, `totalSewaBeli` dan pemeriksaan di `SuratPkExcelWriter` harus ikut diubah.
  - Muat ulang mempertahankan perubahan yang belum disimpan. Bila orang lain sudah menyimpan, user diminta memilih untuk membuangnya.
  - Pada Simpan & Unduh, Adm dari nama penyimpan dihitung terisi.

#### PHASE 4.3 — Salin data dan riwayat unduhan

- **Putuskan dulu:** U-4 (sudah dijawab).
- **Spesifikasi:** 4.4.
- **Migrasi:** tabel riwayat unduhan jika U-4 disetujui, ikut factory wipe.
- **Langkah:** tombol salin hanya mengisi form, dan tersimpan setelah Simpan. Sumber salinan harus dalam cakupan cabang user.
- **Selesai jika:** salin hanya muncul bila ada data sebelumnya, dan riwayat tercatat jika dipakai.
- **Hasil (30 Desember 2026):** lulus. 754 tes backend, tes frontend, dan build frontend lulus. Hapus draft lewat API dan perintah TRUNCATE wipe diuji di database sementara.
  - Sumber salinan ikut dikirim di respons detail sebagai `salinan`, hanya untuk user yang boleh menyimpan.
  - Migrasi `V161__surat_pk_unduhan.sql`: tabel `surat_pk_unduhan`, menempel ke kredit dan ikut factory wipe. Unduhan yang gagal tidak dicatat.
  - `GET /api/pengajuan/surat-pk/kredit/{id}/riwayat` mengembalikan 20 unduhan terakhir.

### Section 5 — Paket EVANA

#### PHASE 5.1 — Lisensi modul di CORE

- **Putuskan dulu:** L-2, L-4 (sudah dijawab).
- **Spesifikasi:** 10.
- **Migrasi:** tabel aktivasi modul, tidak ikut factory wipe.
- **Langkah:**
  1. Tambah jenis lisensi di `LicenseKind`, `LicenseTokenClaims`, `LicenseTokenVerifier`, `LicenseService`.
  2. Ganti implementasi dev dari 2.1 dengan pemeriksaan lisensi yang terikat mesin.
  3. Tampilkan status modul di `frontend/src/pages/setting/LisensiPage.tsx`.
- **Selesai jika:** kunci untuk mesin lain ditolak, dan kunci CORE, EDGE, BRANCH lama tetap berfungsi.
- **Hasil (30 Desember 2026):** lulus. Diuji dengan tes unit, API, dan browser pada salinan database sementara.
  - Jenis lisensi `MODULE` dengan klaim `paket` dan `fitur`. Aturannya mengikuti EDGE: CORE harus aktif, token ditukar dalam 1 jam, sekali pakai, terikat mesin, dan berlaku tanpa batas setelah aktif.
  - Token yang lebih baru untuk paket yang sama menggantikan daftar fiturnya. Token yang lebih lama dari yang aktif ditolak.
  - Migrasi `V162__license_module_redeems.sql`: tabel `license_module_redeems`, tidak ikut factory wipe. Token disimpan utuh dan tanda tangannya diperiksa ulang saat dibaca.
  - `LicensedAddonModuleCheck` menggantikan saklar dev. `ADDON_DEV_MODULES` dan `scripts/suratpk/jalankan_dev.py` dihapus.
  - Tab Add-on di Setting → Lisensi (`AddonPanel.tsx`). Hanya superadmin yang bisa mengaktifkan dan memasang. User lain dengan menu Lisensi hanya melihat status, dan tab itu muncul bila ada lisensi add-on.
  - `GET /api/setting/addon` dan `POST /api/setting/addon/lisensi`. Endpoint publik `/api/public/license/unlock` menolak token `MODULE`.

#### PHASE 5.2 — Penerbitan lisensi modul di HQ

- **Putuskan dulu:** tidak ada, mengikuti L-4.
- **Spesifikasi:** 10.4.
- **Migrasi:** migrasi HQ untuk memperluas `ck_hq_license_kind`.
- **Langkah:** perbarui `HqLicenseSigner`, `HqLicenseIssueService`, dan form penerbitan di frontend HQ. Cek juga `tools/license/issue-license.py`.
- **Selesai jika:** kunci terbitan HQ diterima CORE dan tercatat di riwayat perusahaan.
- **Hasil (30 Desember 2026):** lulus. Diuji dengan tes unit, API, dan browser.
  - Migrasi HQ `V7__hq_license_module.sql` menambah jenis `MODULE` serta kolom `addon_paket` dan `addon_fitur`.
  - Form penerbitan HQ punya jenis MODULE (add-on) dengan nama paket dan pilihan fitur. Daftar fitur ada di `HqAddonCatalog` dan dibaca lewat `GET /api/licenses/addon-fitur`.
  - Riwayat, filter, dan ekspor CSV memuat paket dan fitur.
  - `tools/license/issue-license.py` menerima `--kind MODULE --paket NAMA --fitur SURAT_PK` dan kini bisa jalan di Windows.

#### PHASE 5.3 — Format dan pemasangan paket EVANA

- **Putuskan dulu:** L-3, L-5 (sudah dijawab).
- **Spesifikasi:** 10.2–10.7.
- **Migrasi:** tabel paket, template, dan default. Tidak ikut factory wipe.
- **Langkah:**
  1. Tetapkan isi zip dan manifest.
  2. Validasi tanda tangan, kecocokan dengan lisensi, versi minimum, ukuran, dan daftar file.
  3. Pastikan template punya sheet dan sel yang diharapkan katalog.
  4. Ganti template dan default dev dengan isi paket.
- **Selesai jika:** pemasangan mengaktifkan Surat PK, paket rusak atau diubah ditolak, dan pembaruan paket tidak menghapus data klien.
- **Hasil (30 Desember 2026):** lulus. Diuji dengan tes unit, API, dan browser, termasuk backup/restore dan factory wipe.
  - Migrasi `V163__addon_paket.sql`: tabel `addon_paket`, `addon_fitur`, dan `addon_berkas`. Isi paket disimpan di database dan tidak ikut factory wipe.
  - Format dan aturan pemasangan ada di 10.2–10.4. Endpoint `POST /api/setting/addon/paket`.
  - Fitur baru cukup menambah kode di `AddonModules` dan satu `AddonFiturHandler`. Untuk Surat PK handler-nya `SuratPkAddonFitur`, dan `AddonSuratPkPaket` menggantikan pembaca file dev.
  - Template diperiksa saat dipasang: sheet `Inputan` ada, tanpa makro dan tautan luar, sel katalog tidak berisi rumus terlarang atau tertutup sel gabungan, `J18` berisi `=J16`, dan `K50` berisi `=K45-K46+K49+K48`. Default mapping memakai validasi yang sama dengan Master Kredit.
  - Isi yang rusak di database hanya mematikan fitur itu. Memasang ulang versi yang sama memperbaikinya.

#### PHASE 5.4 — Paket add-on di HQ

- **Putuskan dulu:** L-6 (sudah dijawab).
- **Spesifikasi:** 10.4.
- **Migrasi:** migrasi HQ untuk memperluas `ck_hq_package_kind`.
- **Langkah:** dukung paket add-on di `HqPackageArchiveCatalog`, `HqPackageService`, dan UI HQ.
- **Selesai jika:** paket add-on bisa diberikan ke satu perusahaan dan tercatat, tanpa mengganggu rantai patch biasa.
- **Hasil (30 Desember 2026):** lulus. 767 tes CORE, 33 tes HQ, 42 tes frontend, serta build frontend CORE dan HQ lulus.
  - Paket dirakit dengan `tools/addon/buat_paket.py` ke `releases/patches/archive/`.
  - Migrasi HQ `V8__hq_package_addon.sql` menambah jenis `ADDON` dan kolom `addon_paket`.
  - Jenis Add-on di tab Package HQ. `GET /api/packages/addons?companyId=` hanya menampilkan paket yang pernah diterbitkan lisensi `MODULE`-nya untuk perusahaan itu. Unduhan untuk perusahaan lain ditolak.
  - `HqAddonArchive` memeriksa tanda tangan, nama file, dan isi arsip. Arsip yang bermasalah ditandai tidak valid dan tidak bisa diunduh.
  - Katalog dan unduhan patch Delta/Full tidak terpengaruh.

### Section 6 — Rilis

#### PHASE 6.1 — Template final dan jawaban klien

- **Putuskan dulu:** W-3, W-5, W-6, W-7, W-9, C-1 (dijawab internal, menunggu konfirmasi klien).
- **Spesifikasi:** 3, 5.1.
- **Cakupan:** terapkan jawaban klien ke template final. Bila rumus `J18` atau `K50` berubah, sesuaikan pemeriksaan di `SuratPkExcelWriter` dan perhitungan di layar.
- **Selesai jika:** template final disetujui klien dan bebas data contoh.
- **Stop & tanya jika:** jawaban klien butuh fitur baru, misalnya penomoran ID_COS khusus. Tambahkan sebagai phase tersendiri.
- **Hasil (30 Desember 2026):** template bersih siap, menunggu jawaban dan persetujuan klien (lihat 3.4). Diuji di Microsoft Excel desktop dan dengan `SuratPkTemplateTest`.
  - `python scripts/suratpk/siapkan_template.py` kini juga membersihkan sisa data contoh di sheet lain dan menerapkan perbaikan di bawah. Hasilnya tetap di `data/suratpk/template-surat-pk.xlsx`. Skrip ini khusus untuk tata letak file COBA. Template baru sampai ke instalasi setelah paket EVANA dirakit ulang dengan `tools/addon/buat_paket.py`.
  - Tahun di `SPSB_Baru!O4` mengikuti tahun `J8`.
  - Tabel angsuran `Kwitansi!Y7:Y42` dan `AB7:AB42` dihitung dari tanggal jatuh tempo pertama, jangka waktu, dan uang sewa, maksimal 36 angsuran. Tanggal 29–31 dibatasi akhir bulan. Bulan dikenali dari nama Indonesia (termasuk singkatan, `Agt`, `Nopember`) atau angka 1–12. Bila isian tidak valid, tanggal jatuh tempo kosong.
  - Hari terlambat di `Kwitansi!AA7:AA42` bernilai 0 selama tanggal jatuh tempo atau tanggal pembayaran kosong. `H13` bernilai 0 sebelum angsuran dipilih supaya terbilang `G9` tidak `#VALUE!`.
  - Salah ketik `sembilan AE6belas` dibetulkan di `L51` dan empat kwitansi. Rentang lookup `H14` dan `H15` disamakan ke `X7:AF42`.
  - Nama bulan di `R8`, `R10`, dan `BAST_BPKB!J20`/`J22` selalu Indonesia. `R45:R50` dan `R52` selalu berformat `10.500.000`.
  - Rumus `J18` dan `K50` tidak berubah, jadi kode aplikasi tidak diubah.

#### PHASE 6.2 — Uji regresi

- **Spesifikasi:** 10.7.
- **Selesai jika:** tes backend dan build frontend lulus, aktivasi CORE dan hapus draft berjalan, instalasi tanpa EVANA tidak menampilkan apa pun selain tab Add-on untuk superadmin, dan `app.jar` tidak berisi template klien.
- **Hasil (30 Desember 2026):** lulus, dijalankan sebelum 6.1 disetujui klien. Ulangi bila jawaban klien mengubah kode.
  - 770 tes CORE, 33 tes HQ, 44 tes frontend, dan build frontend lulus.
  - Di database sementara: aktivasi CORE, kunci EDGE dan BRANCH, alur lisensi dan paket dari HQ ke CORE, backup/restore, dan factory wipe berjalan. Hapus draft lewat API ikut menghapus data Surat PK dan riwayatnya.
  - Tanpa EVANA, endpoint Surat PK ditolak dan menu, tab Master, serta panduan bantuan tidak tampil. Yang tersisa hanya tab Add-on untuk superadmin. Membuka langsung alamat `/pengajuan/surat-pk` menampilkan pesan akses ditolak yang menyebut nama menu.
  - `app.jar` tidak berisi workbook, template, atau teks khusus klien.

#### PHASE 6.3 — Uji terima klien

- **Putuskan dulu:** M-5 (sudah dijawab).
- **Spesifikasi:** keputusan no. 34.
- **Langkah:** masukkan kasus contoh, unduh, bandingkan dan cetak semua sheet. Tambah panduan Pusat Bantuan jika disetujui, dan sembunyikan saat modul mati.
- **Selesai jika:** staff klien menyetujui hasil cetak.
- **Hasil (30 Desember 2026):** uji internal lulus, menunggu persetujuan staff klien.
  - Kasus contoh COBA dimasukkan ke database sementara. 24 field terisi otomatis dan sama persis. Tanggal, ID_COS, dan pekerjaan dioverwrite, sisanya diisi manual. Ke-53 field lalu sama dengan contoh. Unduhan dicoba di browser.
  - Semua sel di 10 sheet dibandingkan di Excel. Ke-169 sel yang berbeda hanya berasal dari pembersihan, perbaikan rumus, dan tautan luar yang sudah dihapus. Tidak ada sel error.
  - Jumlah halaman cetak, area cetak, dan jumlah gambar tiap sheet sama dengan file asli. Di komputer uji, tata letak kedua file sama-sama meluber, misalnya `SPSB_Baru` menjadi 16 halaman, jadi perlu dicek di komputer klien. Hasilnya ada di `data/suratpk/uji-terima/` (di luar git).
  - Temuan: ID_COS bawaan `REF/2026/09103` terpotong di `SPSB_Baru!L4` dan tercetak `F/2026/09103`.
  - Panduan Pusat Bantuan `surat-pk` dan `mapping-surat-pk` ditambahkan. Panduan dengan `addonModule` disembunyikan saat modul mati, termasuk untuk superadmin.

### Di luar versi pertama

- Sistem plugin yang membawa kode di dalam paket.
- Upload template oleh staff.
- Output PDF.
- Lebih dari satu kendaraan per unduhan (G-8).

---

## 1. Tujuan

Ada dua layar:

1. **Master Kredit → tab Surat PK**  
   Pengaturan mapping sumber data, hanya untuk field yang ambigu.
2. **Pengajuan Kredit → Surat PK**  
   Pilih satu kredit, lihat Inputan terisi, overwrite jika perlu, Simpan, lalu unduh Excel.

Staff membuka file Excel itu dan mencetak seperti kebiasaan sekarang.

Fokus tahap ini: sheet **Inputan**. Sheet surat lain membaca Inputan.

Yang penting di layar sebelum unduh: kelihatan bagian mana yang sudah terisi, bagian mana yang belum, dan cara mengisi bagian itu.

Modul ini dikirim sebagai bagian dari paket add-on **EVANA**, khusus untuk klien ini. Lihat bagian 10.

---

## 2. Keputusan terkunci

| No | Topik | Keputusan |
|---|---|---|
| 1 | Sumber data | **PUTUS.** Ambil dari kredit yang dipilih di aplikasi. |
| 2 | Kapan boleh unduh | **PUTUS.** Selalu boleh unduh, meski data belum lengkap. |
| 3 | Tanggal | **PUTUS untuk sekarang.** Pakai tanggal sistem. |
| 4 | Field yang tidak ada di aplikasi | **PUTUS.** Jangan diisi otomatis dari database. Staff isi dan Simpan di layar Surat PK. |
| 5 | Hasil unduhan | **PUTUS.** Excel saja. |
| 6 | Template | **PUTUS.** Workbook ini dipakai terus sebagai template. |
| 7 | Rumus | **PUTUS.** Sel yang sudah rumus dibiarkan. Aplikasi hanya mengisi sel tanpa rumus. Pengecualian: `J8` selalu diganti tanggal sistem, dan `J18` ditimpa jika mapping-nya bukan salin KTP atau dioverwrite staff. |
| 8 | Nama menu cetak | **PUTUS.** **Surat PK**, di Pengajuan Kredit, sekitar Scoring. |
| 9 | Nama tab master | **PUTUS.** **Master Kredit → Surat PK**. |
| 10 | Mapping ambigu | **PUTUS.** Dropdown katalog sumber, bukan cari bebas tabel/kolom database. |
| 11 | Siapa ubah mapping | **PUTUS.** Siapa pun yang punya menu **MASTER_KREDIT**. |
| 12 | Siapa pakai Surat PK | **PUTUS.** Siapa pun yang punya menu Surat PK. |
| 13 | Overwrite | **PUTUS.** Hanya untuk surat kredit itu. Tidak mengubah Nasabah / Kredit / Agunan. |
| 14 | Data asli berubah setelah overwrite | **PUTUS.** Overwrite tetap dipakai sampai di-revert. |
| 15 | Simpan | **PUTUS.** Tombol **Simpan**. Tidak auto-save tiap sel. |
| 16 | Layar cetak | **PUTUS.** Preview, overwrite, ubah overwrite, revert, Simpan, Unduh Excel. |
| 17 | Sheet hidden | **PUTUS.** `Ringkasan_SPSB` dan `Logo` ikut diunduh. |
| 18 | Sample data COBA | **PUTUS.** File COBA asli dibiarkan. Sel isian Inputan di template kerja dikosongkan (W-8). Sisa di sheet lain dibersihkan di 6.1 (W-6). |
| 19 | Nama file unduhan | **PUTUS.** `Surat-PK-{nama}-{noRef}.xlsx`. |
| 20 | Lisensi menu | **PUTUS.** Aktif lewat lisensi paket add-on EVANA, tidak di-gate EDGE. |
| 21 | Agunan yang boleh jadi sumber | **PUTUS.** Hanya agunan **COMPLETE**. |
| 22 | Jika tepat 1 agunan COMPLETE | **PUTUS.** Isi otomatis, tanpa picker. |
| 23 | Pemilik modul | **PUTUS.** Paket add-on **EVANA** khusus klien ini, dikirim terpisah di atas Xentrix biasa. |
| 24 | Perubahan template | **PUTUS.** Template dianggap tetap. Tidak perlu fitur upload template untuk staff. |
| 25 | Cakupan produk | **PUTUS.** Semua produk kredit dan semua jenis kendaraan. |
| 26 | Nasabah di draft diganti | **PUTUS.** Nilai nasabah dan pasangan yang tersimpan dihapus, user diberi tahu. |
| 27 | Cetak ulang | **PUTUS.** Tetap data live. Beri penanda jika nilai asli di balik overwrite berubah. |
| 28 | Edit setelah ACTIVE | **PUTUS.** Tetap boleh. Catat siapa dan kapan terakhir menyimpan. |
| 29 | Kredit berikutnya nasabah sama | **PUTUS.** Tombol **Salin dari Surat PK sebelumnya** untuk data pasangan dan tanggungan. |
| 30 | Isian di sheet lain | **PUTUS.** Staff mungkin mengetik manual di sheet lain. Di versi pertama tetap diketik di Excel (W-9). |
| 31 | ID_COS | **PUTUS.** Tanyakan arti format `05260032` ke klien (C-1). |
| 32 | Akses cabang | **PUTUS.** Lihat dan unduh sesuai cakupan cabang menu Kredit. Simpan hanya cabang home. |
| 33 | Aplikasi pembuka | **PUTUS.** Microsoft Excel desktop. |
| 34 | Uji terima | **PUTUS.** Kasus contoh COBA dimasukkan ke aplikasi, lalu semua sheet dibandingkan oleh staff yang biasa mencetak. |
| 35 | Wipe saat aktivasi CORE | **PUTUS.** Semua data Surat PK dihapus, termasuk pengaturan mapping yang kembali ke default EVANA. Template dan catatan aktivasi EVANA dipertahankan. |

---

## 3. Isi workbook saat ini

### 3.1 Daftar sheet

10 sheet:

| Sheet | Status | Peran kasar |
|---|---|---|
| Inputan | Tampil | Master isian. Sheet lain membaca sini. |
| Permohonan_SB | Tampil | Surat permohonan sewa beli |
| Kwitansi | Tampil | Kwitansi |
| Ringkasan_SPSB | Hidden | Ringkasan. **PUTUS:** ikut diunduh. |
| Persetujuan_SB | Tampil | Surat persetujuan |
| SPSB_Baru | Tampil | Perjanjian sewa beli |
| BAST_BPKB | Tampil | BAST BPKB |
| Penjamin | Tampil | Perjanjian penjamin |
| Kw_kosong | Tampil | Kwitansi kosong |
| Logo | Hidden | Logo. **PUTUS:** ikut diunduh. |

Catatan teknis workbook:

- Lima rumus di sheet **Penjamin** (`C22`, `A40`, `A44`, `A50`, `R70`) masih menulis `[1]Inputan!...`. Tautannya ke file lain `05260031.xlsx` di folder WhatsApp komputer lama, dan workbook menyimpan salinan nama, KTP, TTL, pekerjaan, dan alamat dari file itu.
- Tautan luar itu juga mencatat sheet yang tidak ada di file ini, misalnya `Persetujuan_ID`, `Surat_Kuasa`, `BAST_Unit`, `TTD TANPA ISTRI ATAU SUAMI`.
- File COBA masih berisi data contoh dan dibiarkan utuh. **PUTUS (W-1, W-8):** template kerja sudah tanpa isian contoh di Inputan dan tanpa tautan luar.
- `fullCalcOnLoad` tidak aktif di file COBA. Template kerja dan hasil unduhan mengaktifkannya supaya Excel menghitung ulang saat file dibuka.
- Sheet Inputan hanya punya **satu** blok DATA KENDARAAN.

Pertanyaan terkait: W-1, W-3, W-8 di bagian 11.

### 3.2 Temuan di sheet selain Inputan

Dicek 30 Desember 2026, sebelum perubahan 6.1. Yang sudah diubah tercatat di hasil PHASE 6.1.

**Placeholder dan teks tetap**

| Sheet | Sel | Isi |
|---|---|---|
| SPSB_Baru | O4 | Akhiran nomor `/SPSB/MSN/2026`, tahunnya tetap. Dipakai juga oleh `BAST_BPKB!A3` dan `Penjamin!A28`. |
| SPSB_Baru | C9, C92, B350 | Nama direktur, alamat, dan penanda tangan masih `XXX`. |
| Penjamin | C16, A28, V76, V77 | Nama direktur, alamat, dan penanda tangan masih `XXX`. |
| BAST_BPKB | T32 | Penerima dari perusahaan masih `XXXX`. |
| Permohonan_SB | N39 | Tujuan pengajuan tetap `Untuk penggunaan pribadi`. Aplikasi punya `tujuanPenggunaan`. |
| Permohonan_SB, SPSB_Baru, Penjamin | Beberapa sel | Kota `Tanjungpinang` ditulis tetap di dalam kalimat. |
| Kwitansi | M17, N75, O129, O179 | Kota tetap `Tanjungpinang,` dan `Ranai,`. `M17` juga dipakai `Permohonan_SB!S48`. |
| SPSB_Baru | C198 | Denda tetap 0,5% per hari. |
| Ringkasan_SPSB (hidden) | A6 dan lainnya | Menyebut perusahaan lain `ASTA MOTOR SEJAHTERA (AMS)` dan merek `YAMAHA`. |

`Inputan!J7` (Bertempat) hanya dipakai di `Permohonan_SB!V84` dan `SPSB_Baru!A341`.

**Sisa data contoh** (sudah dibersihkan di 6.1)

| Sheet | Sel | Isi |
|---|---|---|
| Kwitansi | L11 | Angsuran ke `2`. |
| Kwitansi | Y7:Y36 | Tanggal jatuh tempo diketik tetap, Juni 2026 sampai November 2028. |
| Kwitansi | Z7:Z8 | Tanggal pembayaran contoh. |
| Kwitansi | G125, G127 | Kalimat sisa pembayaran dengan nominal tetap, di baris tersembunyi. |
| Kwitansi | H179 | Cash back tetap `400000`. |
| Persetujuan_SB | P17, P18, P24, P25, P27, P29, P30 | Centang `v` di kolom ADM. |
| Persetujuan_SB | Kotak teks | Koordinat lokasi contoh. |
| Kw_kosong | G6, G8, G11, H15 | Contoh biaya ganti oli `65000`. |

**Perilaku rumus**

- `K48` (bunga) dan `X59` (HP penjamin) tidak dibaca langsung oleh sheet lain. `K48` hanya berpengaruh lewat `K50`.
- `SPSB_Baru!C78` menyebut sisa harga (`K50`) terdiri dari pokok (`K47`) dan administrasi (`K49`). Di file contoh, `K47` sudah termasuk administrasi.
- File contoh: `K50` = 8.916.000, sama dengan `K52` × `J51` (743.000 × 12).
- Sel teks kosong yang dibaca langsung, misalnya `=Inputan!J32`, tampil sebagai `0` di Excel.
- `R8` dan `R10` memakai `TEXT(...,"mmmm")` tanpa kode bahasa Indonesia, jadi nama bulan mengikuti bahasa Excel. Di Excel berbahasa Inggris hasilnya `August`. `R45:R52` (`TEXT(...,"0.00")`) dan tanggal BPKB/faktur juga mengikuti locale.
- Rumus terbilang `L51` berisi salah ketik `sembilan AE6belas`, jadi tenor 19 bulan tertulis keliru.
- `Kw_kosong!S15` memakai `=TODAY()` sendiri.
- Tabel angsuran `Kwitansi` hanya sampai baris 42 (36 angsuran), dan tanggalnya hanya terisi 30 baris.
- `Penjamin!C22` dan `R70` membaca data pasangan **penyewa** (`AD11` dst.), padahal konteksnya pasangan penjamin. `Penjamin!C25` juga menyebut pihak itu `PT MAJU SEJAHTERA NUSANTARA`. Pemeriksaan ulang: baris 19–24 tersembunyi sehingga `C25` merujuk ke direktur di `C16`, dan `R70` berhuruf putih. Tanda tangan yang terlihat (`L76`) sudah memakai pasangan penjamin.
- `SPSB_Baru` selalu memuat kalimat persetujuan pasangan. Workbook lama punya sheet `TTD TANPA ISTRI ATAU SUAMI`.

Pertanyaan terkait: W-5, W-6, W-7 di bagian 11.

### 3.3 Isian manual di sheet lain

**PUTUS:** staff mungkin mengetik manual di sheet selain Inputan.

**PUTUS (W-9):** di versi pertama isian itu tetap diketik di Excel dan tidak tersimpan di aplikasi.

### 3.4 Yang perlu dikonfirmasi klien

1. Apakah file COBA ini template produksi, atau ada file FINAL lain (W-3)?
2. Isi untuk `XXX`: nama direktur, jalan, kecamatan, kelurahan, jabatan penanda tangan di `Penjamin!V77`, dan penerima BPKB di `BAST_BPKB!T32` (W-5). `SPSB_Baru!I284` sudah berisi `Jalan Soekarno Hatta Tanjungpinang Bunguran Timur Kabupaten Natuna` dan `Penjamin!C16` menyebut jalan Soekarno Hatta. Alamat mana yang benar?
3. Arti dan format ID_COS `05260032` (C-1). Nomor referensi aplikasi terpotong di `SPSB_Baru!L4`.
4. Apakah tahun pada nomor surat boleh mengikuti tanggal perjanjian?
5. Apakah tabel angsuran otomatis di Kwitansi sudah sesuai, dan apakah ada tenor lebih dari 36 bulan? Pembayaran sebelum jatuh tempo masih menghasilkan denda negatif, dan kolom Diskon (`AF`) berisi seluruh sisa yang belum dibayar.
6. Apakah `Penjamin!C22` dan `R70` yang tersembunyi boleh dibiarkan (W-7)?
7. Kota tetap `Tanjungpinang` dan `Ranai`, denda 0,5% per hari, tujuan `Untuk penggunaan pribadi`, dan tanggal `Kw_kosong!S15` yang memakai `TODAY()`.
8. Sheet hidden `Ringkasan_SPSB` masih menyebut ASTA MOTOR SEJAHTERA (AMS) dan YAMAHA.
9. `SPSB_Baru!C78` menyebut sisa harga terdiri dari pokok dan administrasi, padahal total juga memuat bunga dan pokok di file contoh sudah termasuk administrasi. `Permohonan_SB!O12` memakai pokok sebagai Harga Sewa Beli.
10. `SPSB_Baru!A47` berbunyi `Sepeda motor merek .` tanpa merek. Ada beberapa salah ketik, misalnya `pupiah` di `C205`.
11. Apakah perlu versi perjanjian tanpa persetujuan pasangan untuk nasabah yang belum kawin?

---

## 4. Alur yang disepakati

### 4.1 Master Kredit → Surat PK

- Tab baru di Master Kredit, memakai menu `MASTER_KREDIT`.
- Hanya field ambigu yang punya dropdown sumber.
- Field yang sumbernya sudah jelas tidak perlu dropdown.
- Mapping disimpan untuk seluruh perusahaan, bukan diubah tiap kali cetak.
- Staff cetak tidak mengubah mapping dari layar Surat PK.
- Tiap baris bisa dikembalikan ke default paket. Halaman menampilkan siapa dan kapan terakhir mengubah.

Bukan cari bebas tabel/kolom database, karena:

- bisa terbuka kolom internal yang tidak untuk surat
- satu sel Excel sering butuh gabungan, misalnya Tempat + Tgl Lahir
- ada nilai yang bukan kolom mentah: tanggal sistem, total penghasilan
- salah pilih kolom bisa mencetak data hukum yang salah

### 4.2 Pengajuan Kredit → Surat PK

1. Cari dan pilih satu kredit.
2. Jika ada lebih dari satu agunan COMPLETE, pilih satu agunan. Lihat bagian 8.
3. Layar menampilkan Inputan seperti Excel.
4. Nilai asli dari mapping + database tampil.
5. Overlay tersimpan untuk kredit itu ikut dimuat, jika ada.
6. Staff boleh overwrite, isi field manual, ubah overwrite, atau revert.
7. Staff tekan **Simpan**.
8. Staff tekan **Unduh Excel**. Unduh tetap boleh meski ada yang kosong.
9. Staff buka Excel dan cetak. Excel masih bisa diubah setelah unduh, tetapi versi aplikasi adalah overlay yang tersimpan.

Scoring **tidak** jadi sumber data. Scoring saat ini berdiri sendiri, tidak terhubung ke nasabah / kredit / agunan.

Urutan nilai yang masuk Excel:

1. Overlay tersimpan / overwrite
2. Nilai asli dari mapping + database
3. Kosong

Revert mengembalikan sel ke nilai asli **saat ini**, bukan ke nilai lama saat overwrite dibuat.

### 4.3 Data yang bisa diambil aplikasi

- Nasabah
- Kredit + biaya kredit
- Agunan COMPLETE yang terikat kredit itu
- Tanggal sistem
- User yang sedang login, jika nanti dipakai

### 4.4 Aturan data tersimpan

**PUTUS:**

- Field yang tidak dioverwrite selalu mengikuti data terbaru dan mapping Master terbaru, termasuk saat cetak ulang.
- Jika nilai asli di balik sebuah overwrite berubah, tampilkan penanda di field itu. Untuk ini, nilai asli saat overwrite disimpan ikut dicatat.
- Surat PK tetap bisa diedit setelah kredit ACTIVE. Simpan dan tampilkan siapa yang terakhir menyimpan dan kapan.
- Jika nasabah pada draft kredit diganti, hapus nilai tersimpan untuk data nasabah dan pasangan, lalu beri tahu user.
- Jika nasabah yang sama punya Surat PK sebelumnya, sediakan tombol **Salin dari Surat PK sebelumnya** untuk data pasangan dan jumlah tanggungan. Penyalinan hanya terjadi jika staff menekannya.

Simpan data memakai kode field tetap dari katalog (PHASE 1.3).

- Staff boleh sengaja mengosongkan field otomatis, disimpan sebagai overwrite kosong (S-1). `J8` wajib terisi.
- Unduh saat ada perubahan belum disimpan menawarkan **Simpan & Unduh** atau batal (S-2).
- Tanggal mengikuti data live. `J9` mengikuti `J8` yang dioverwrite (H-2). `J8` dan `J9` tidak diberi penanda nilai asli berubah.
- `J18` boleh dioverwrite. Revert mengembalikan rumus salin KTP.
- Saat nasabah diganti, semua isian DATA PENYEWA dihapus, termasuk pasangan dan tanggungan. Isian lain tetap.
- Simpanan kedua yang bersamaan ditolak dan user diminta muat ulang (S-3).
- Menghapus draft kredit ikut menghapus data Surat PK (S-4).
- Sumber salinan adalah Surat PK yang terakhir disimpan milik nasabah yang sama pada kredit lain dalam cakupan cabang user, termasuk kredit lunas. Hanya field yang terisi yang disalin. Mengganti isian yang sudah ada meminta konfirmasi.
- Setiap unduhan mencatat siapa dan kapan (U-4). 20 unduhan terakhir tampil di daftar yang bisa dibuka pada layar Surat PK.

---

## 5. Katalog sumber dan mapping ambigu

**PUTUS (K-2, T-2).** Mapping hanya untuk field ambigu. Default di bawah bisa diubah di Master Surat PK.

| Field Inputan | Kenapa ambigu | Pilihan dropdown | Default |
|---|---|---|---|
| ID_COS | Bisa beberapa nomor | No. referensi kredit, No. kontrak, No. rekening kredit, CIF, Isi manual | No. referensi kredit, sementara menunggu jawaban klien (terpotong di `SPSB_Baru!L4`) |
| Bertempat | Contoh file `Tanjungpinang` | Konstanta teks, Nama cabang, Isi manual | Konstanta `Tanjungpinang` |
| Hari dan tanggal | Di Excel sekarang diketik manual; perjanjian memakai sel ini | Dari tanggal sistem, Isi manual | Dari tanggal sistem |
| Tanggal jatuh tempo | Hari/bulan/tahun diketik terpisah | Dari Tanggal Mulai / JT Pertama, Isi manual | Tanggal Mulai / JT Pertama |
| No. Telp & HP penyewa | Aplikasi punya HP dan telepon rumah | HP, Telepon rumah, HP lalu telepon rumah, Isi manual | HP, jika kosong telepon rumah |
| Alamat Sekarang | Excel sekarang rumus salin Alamat KTP | Tetap rumus salin KTP, Alamat domisili jika beda, Isi manual | Tetap rumus salin KTP |
| Pekerjaan / Usaha | Ada status pekerjaan dan bidang usaha | Status pekerjaan, Bidang usaha, Status + bidang, Isi manual | Status pekerjaan |
| Jumlah Penghasilan | Ada pokok dan total | Total penghasilan, Penghasilan pokok, Isi manual | Total penghasilan |
| Nama BPKB | Ada atas nama dan pemilik | Atas nama BPKB, Pemilik BPKB, Isi manual | Atas nama BPKB |
| Administrasi | Kredit bisa punya beberapa biaya | Isi manual | Isi manual |
| Pokok Piutang Sewa Beli | Tidak 1:1 dengan plafon | Isi manual | Isi manual |
| Bunga Piutang Sewa Beli | Aplikasi simpan tarif, Excel simpan nominal | Isi manual | Isi manual |
| Uang sewa / bulan | Aplikasi punya preview angsuran | Isi manual | Isi manual |
| Adm | Bisa nama pencetak atau diketik | Nama user pengunduh, Nama user penyimpan, Isi manual | Isi manual, diisi di Surat PK |

Aturan sumber:

- **Nama cabang:** cabang kredit, atau cabang pembuat kredit sebelum dropping.
- **Alamat domisili jika beda:** bila domisili sama dengan KTP, rumus salin KTP dipertahankan.
- **Status + bidang:** ditulis `Wirausaha - Perdagangan`.
- **Adm:** nama user pengunduh adalah user yang sedang membuka atau mengunduh. Nama user penyimpan kosong sampai Surat PK disimpan. Overwrite Adm dari nama user tidak diberi penanda nilai asli berubah.
- **Pokok, Bunga, Administrasi, Uang sewa:** hanya isi manual di versi pertama. Pilihan otomatis yang semula diusulkan (plafon, Harga − DP, hitungan bunga, jumlah biaya, angsuran flat) ditunda.

### 5.1 Catatan hasil cek kode

- **ID_COS.** Contoh `05260032` dan file lama `05260031.xlsx` terlihat seperti bulan + tahun + nomor urut. Di `SPSB_Baru` nomor ini disambung `/SPSB/MSN/2026`. Format aplikasi: `REF/YYYY/XXXXX` dan `XXXX/{KODE}/{KODE_CABANG}/YYYY`. **PUTUS:** tanyakan ke klien (C-1). Jika pola itu wajib, perlu penomoran khusus.
- **Sebelum dropping.** No. kontrak, no. rekening kredit, dan cabang kontrak baru terisi saat dropping disetujui.
- **Bertempat.** Profil perusahaan hanya punya satu teks `alamat`, tanpa field kota, jadi pilihan itu dihapus (T-2).
- **Konstanta teks** butuh input tambahan di samping dropdown.
- **Pekerjaan.** Status pekerjaan di aplikasi hanya Karyawan Swasta, PNS, BUMN, Profesional, Wirausaha, TNI/Polri. Contoh `Petani/Pekebun` perlu dioverwrite.
- **Bunga.** Suku bunga aplikasi dalam % per tahun. `FlatScheduleGenerator` membulatkan bunga per bulan, dan angsuran terakhir bisa berbeda karena pembulatan pokok.
- **Pokok.** Contoh file = Harga − DP + Administrasi. Pilihan itu belum ada di dropdown.
- **Pengecualian rumus.** `J8` dan `J18` bisa menimpa rumus, sesuai keputusan no. 7.

- **Total.** Jika `K48` atau `K49` kosong, `K50` tetap menghasilkan angka yang tampak wajar. Layar memberi peringatan khusus (K-2).

### 5.2 Field tanpa dropdown

Field jelas, tanpa dropdown Master:

- Nama, NIK, Tempat/Tgl Lahir, Alamat KTP
- Jabatan, Nama Perusahaan, Alamat Perusahaan, No. Telp Perusahaan
- Nama Ibu Kandung
- No. BPKB, Tanggal BPKB
- Warna, Nomor polisi, Tahun, Nomor mesin, Nomor rangka
- OTR / Harga motor, Uang muka, Jangka waktu

Field tanpa sumber aplikasi, diisi dan disimpan di Surat PK:

- Istri/suami: nama, KTP, TTL, HP, pekerjaan
- Jumlah tanggungan
- Alamat BPKB
- No. faktur, Tanggal faktur
- Isi silinder
- Penjamin: nama, pasangan, alamat, KTP, TTL, HP
- Adm, sesuai default

### 5.3 Catatan format

- `J8` saat ini `=TODAY()`, mengikuti tanggal komputer dan berubah saat file dibuka lagi. Tanggal sistem aplikasi adalah tanggal bisnis.
- Contoh alamat: `JL. ... RT/RW : 001/006 Kelurahan/Desa Ranai Kota Kecamatan Bunguran Timur Kabupaten Natuna`. Nama kab/kota di master wilayah sudah memuat awalan Kabupaten/Kota.
- Contoh Merek / Type: `Yamaha Lexi LX 155 Connected / BPN A/T`.

Jawaban terkait: H-1, H-2, P-2, P-6, P-7, K-1, K-2, D-2 di bagian 11.

---

## 6. Peta sheet Inputan

Aturan isi:

- **Rumus** = jangan ditimpa, kecuali `J8` yang diganti nilai tanggal sistem, dan `J18` jika mapping-nya bukan salin KTP atau dioverwrite staff.
- **Sumber jelas** = isi otomatis. Jika datanya tidak ada, ikuti aturan kosong di 6.5.
- **Ambigu** = ikut mapping Master Surat PK.
- **Tidak ada di aplikasi** = kosong dulu; staff isi dan Simpan di Surat PK.
- Field kosong: lihat 6.5.

### 6.1 Header

| Sel | Label | Jenis di Excel | Contoh di file | Rencana |
|---|---|---|---|---|
| J7 | Bertempat | Isian | Tanjungpinang | Mapping ambigu. Default: konstanta `Tanjungpinang`. |
| J8 | Tanggal | Rumus `=TODAY()` | Tanggal komputer | **PUTUS:** tanggal sistem, ditulis sebagai nilai tanggal (H-1). |
| R8 | Tanggal panjang | Rumus dari J8 | | Jangan disentuh |
| AN8 | Salinan R8 | Rumus `=R8` | | Jangan disentuh |
| J9 | Hari dan tanggal | Isian manual | Senin tanggal dua puluh lima bulan Mei ... | Mapping ambigu. Default: dari tanggal sistem. Dipakai `SPSB_Baru` dan `Penjamin`. |
| R10 | Tanggal `dd mmmm yyyy` | Rumus dari J8 | | Jangan disentuh |
| AD8 | Hari jatuh tempo | Isian | 25 | Mapping ambigu. Default: dari Tanggal Mulai. |
| AF8 | Bulan jatuh tempo | Isian | Juni | Sama |
| AJ8 | Tahun jatuh tempo | Isian | 2026 | Sama |
| AF7 | `+ 1 bulan` | Label | + 1 bulan | Jangan disentuh, kecuali diputus lain |
| AD10 / AE10 | Hari jatuh tempo terbilang | Rumus | | Jangan disentuh |
| J10 | ID_COS | Isian | 05260032 | Mapping ambigu. Default: no. referensi kredit. |

Catatan file contoh: `J9` saat ini tidak sama dengan `J8`. `J8` mengikuti `TODAY()`, `J9` masih teks 25 Mei 2026.

### 6.2 DATA PENYEWA

| Sel | Label | Jenis | Sumber | Rencana |
|---|---|---|---|---|
| J11 | Nama | Isian | Nasabah.namaLengkap | Isi otomatis |
| J12 | No. KTP/SIM/PASPOR | Isian | Nasabah.nik | Isi otomatis |
| J13 | Tempat, Tgl Lahir | Isian | Gabungan tempat + tanggal lahir | Isi otomatis |
| J14 | No. Telp & HP | Isian | Mapping ambigu | Default: HP, lalu telepon rumah |
| J16 | Alamat KTP | Isian | Alamat KTP nasabah, digabung | Format `{alamat} RT/RW : {rt}/{rw} Kelurahan/Desa {kel} Kecamatan {kec} {kab/kota}` |
| J18 | Alamat Sekarang | Rumus `=J16` | Mapping ambigu | Default: tetap rumus salin KTP |
| J20 | Pekerjaan / Usaha | Isian | Mapping ambigu | Default: status pekerjaan |
| J21 | Jabatan | Isian | Nasabah.jabatan | Isi otomatis |
| J22 | Nama Perusahaan | Isian | Nasabah.namaPerusahaan | Isi otomatis |
| J23 | Alamat Perusahaan | Isian | Nasabah.alamatKantor | Isi otomatis |
| J25 | No. Telp Perusahaan | Isian | Nasabah.teleponKantor | Isi otomatis |
| K26 | Jumlah Penghasilan | Isian angka | Mapping ambigu | Default: total penghasilan |
| J27 | Jumlah Tanggungan | Isian | Tidak ada di aplikasi | Isi dan Simpan di Surat PK |
| J28 | Nama Ibu Kandung | Isian | Nasabah.namaGadisIbuKandung | Isi otomatis |
| AD11 | Nama istri/suami | Isian | Tidak ada di aplikasi | Isi dan Simpan di Surat PK |
| AD12 | KTP istri/suami | Isian | Tidak ada di aplikasi | Isi dan Simpan di Surat PK |
| AD13 | TTL istri/suami | Isian | Tidak ada di aplikasi | Isi dan Simpan di Surat PK |
| AD14 | HP istri/suami | Isian | Tidak ada di aplikasi | Isi dan Simpan di Surat PK |
| AD20 | Pekerjaan istri/suami | Isian | Tidak ada di aplikasi | Isi dan Simpan di Surat PK |

### 6.3 DATA KENDARAAN

Sumber kendaraan = agunan COMPLETE yang terikat kredit. Jika tepat 1, pakai itu. Jika lebih dari 1, lihat bagian 8.

| Sel | Label | Jenis | Sumber | Rencana |
|---|---|---|---|---|
| J32 | Nama BPKB | Isian | Mapping ambigu | Default: atas nama BPKB |
| J33 | Alamat BPKB | Isian | Tidak ada di aplikasi | Isi dan Simpan di Surat PK |
| J34 | No. BPKB | Isian | Agunan.bpkbNomor | Isi otomatis |
| J35 | Tanggal BPKB | Isian | Agunan.bpkbTanggalDikeluarkan | Isi otomatis |
| J36 | No. Faktur | Isian | Tidak ada di aplikasi | Isi dan Simpan di Surat PK |
| J37 | Tanggal Faktur | Isian | Tidak ada di aplikasi | Isi dan Simpan di Surat PK |
| J38 | Merek / Type | Isian | Gabungan merk + tipe | Format `{merk} {tipe}` |
| J39 | Warna | Isian | Agunan.warna | Isi otomatis |
| J40 | Nomor polisi | Isian | Agunan.nomorPolisi | Isi otomatis |
| J41 | Tahun | Isian | Agunan.tahunPembuatan | Isi otomatis |
| J42 | Nomor mesin | Isian | Agunan.nomorMesin | Isi otomatis |
| J43 | Nomor rangka | Isian | Agunan.nomorRangka | Isi otomatis |
| J44 | Isi Silinder | Isian | Tidak ada di aplikasi | Isi dan Simpan di Surat PK |
| K45 | OTR/HARGA MOTOR | Isian angka | Kredit.hargaKendaraan | Isi otomatis |
| K46 | Uang muka | Isian angka | Kredit.uangMuka | Isi otomatis |
| K47 | Pokok Piutang Sewa Beli | Isian angka, bukan rumus | Hanya isi manual di versi pertama (K-2) |
| K48 | Bunga Piutang Sewa Beli | Isian angka, bukan rumus | Hanya isi manual di versi pertama (K-2) |
| K49 | Administrasi | Isian angka, bukan rumus | Hanya isi manual di versi pertama (K-2) |
| K50 | Total Harga Sewa Beli | Rumus `=K45-K46+K49+K48` | | Jangan disentuh |
| J51 | Jangka waktu | Isian | Kredit.tenorBulan | Isi otomatis |
| L51 | Tenor terbilang | Rumus | | Jangan disentuh |
| K52 | Uang sewa / bulan | Isian angka, bukan rumus | Hanya isi manual di versi pertama (K-2) |
| R45:S52 | Angka 0.00 dan terbilang | Rumus | | Jangan disentuh |

Catatan rumus total: `K50 = OTR − DP + Administrasi + Bunga`. Pokok `K47` tidak masuk rumus total.

Catatan aplikasi:

- Saran plafon = Harga − DP
- Angsuran flat dihitung dari plafon, tenor, suku bunga
- Contoh file: OTR 10.500.000 − DP 4.500.000 + Adm 1.109.800 = pokok 7.109.800. Ini tidak sama dengan saran plafon aplikasi.
- Karena itu mapping uang sewa beli ditunda, default isi manual.

Harga OTR dan uang muka tetap dari kredit, bukan dari agunan.

### 6.4 DATA PENDUKUNG LAINNYA

| Sel | Label | Jenis | Rencana |
|---|---|---|---|
| J56 | Penjamin | Isian | Isi dan Simpan di Surat PK |
| P56 | Suami/istri penjamin | Isian | Isi dan Simpan di Surat PK |
| X56 | Alamat penjamin | Isian | Isi dan Simpan di Surat PK |
| J57 | KTP penjamin | Isian | Isi dan Simpan di Surat PK |
| J58 | TTL penjamin | Isian | Isi dan Simpan di Surat PK |
| X59 | HP penjamin | Isian | Isi dan Simpan di Surat PK |
| J60 | Adm | Isian | Mapping ambigu. Default: isi manual di Surat PK. |

### 6.5 Tipe dan format sel

**PUTUS** (T-1), mengikuti isi file contoh:

| Sel | Tipe | Format contoh |
|---|---|---|
| J8, J35, J37 | Tanggal Excel | Format sel template dipertahankan |
| J9 | Teks | `Senin tanggal dua puluh lima bulan Mei tahun dua ribu dua puluh enam` |
| J13, AD13, J58 | Teks | `Tanjung, 06 Maret 1964` |
| J10, J12, J14, J25, AD12, AD14, J57, X59 | Teks | Nol di depan dan 16 digit NIK tetap utuh |
| AD8 | Angka | `25` |
| AF8 | Teks | Nama bulan Indonesia, `Juni` |
| AJ8 | Teks | `2026` |
| J41, J51 | Angka | `2026`, `12` |
| J44 | Teks | `155 CC` |
| K26, K45:K49, K52 | Angka | Tidak boleh `-`, karena merusak `K50` dan terbilang |
| Sel isian lain | Teks | Bebas |

Field kosong (**PUTUS**, P-7): teks ditulis `-`, angka dibiarkan kosong.

Tambahan saat implementasi 1.3, belum dibahas terpisah:

- `J35` dan `J37` yang kosong ditulis `-`. Keduanya hanya dibaca langsung oleh `BAST_BPKB`, dan sel kosong tampil sebagai `0-Jan-00`.
- `J8` wajib terisi karena dibaca banyak rumus tanggal.
- Angka kosong yang dibaca langsung tetap tampil `0`, misalnya `J41` di `Permohonan_SB!N8`.

---

## 7. Layar Surat PK

Arah yang sudah **PUTUS**:

- Ada tab/bagian Inputan, mirip Excel
- Preview nilai yang akan masuk Excel
- Overwrite sebelum unduh
- Tandai sel yang di-overwrite
- Revert ke data asli
- Simpan dengan tombol
- Unduh selalu boleh
- Satu halaman panjang per bagian (U-6)
- Form rapi per bagian dengan urutan seperti Excel (U-20)
- Unduhan selalu berisi semua sheet (U-26)

**PUTUS** untuk status dan peringatan (PHASE 4.2):

- Kelompok: Header, DATA PENYEWA, DATA KENDARAAN, DATA PENDUKUNG LAINNYA.
- Tiap field menampilkan nama, nilai, sumber, status, dan petunjuk isi bila kosong. Field yang dioverwrite juga menampilkan nilai asli.
- Status per field dan per bagian, dengan ringkasan di atas (U-7, U-8). Klik bagian di ringkasan untuk melompat ke sana.
- Bagian lengkap bila semua field non-opsional terisi, termasuk field manual (U-25).
- Field pasangan selalu tampil dan hanya dihitung bila nasabah tercatat Kawin (P-6). Field penjamin selalu tampil dan opsional (D-2).
- Warna: hijau terisi, kuning kosong, biru diubah, abu-abu rumus (U-24).
- `-` dari data sumber dianggap kosong, `-` yang diisi staff dianggap terisi (U-21). `0` dianggap terisi (U-22). Field yang sengaja dikosongkan dianggap kosong.
- Hasil rumus hanya ditampilkan untuk `K50` dan ikut berubah saat diketik (U-9).
- Unduh saat ada data kosong meminta konfirmasi `Masih ada data kosong. File tetap bisa diunduh.` (U-11, U-12), menampilkan daftar field kosong, dan menyoroti `K48`/`K49`. Bila ada perubahan belum disimpan, keduanya digabung dalam satu dialog.
- Data sumber yang kosong diisi lewat overwrite dengan petunjuk singkat, untuk semua user (U-13 s/d U-16).
- Tombol **Muat ulang** membaca ulang data sumber dan mempertahankan perubahan yang belum disimpan (U-18).

Catatan untuk U-13 s/d U-16: kredit hanya bisa diubah saat draft, dan perubahan nasabah atau agunan COMPLETE melewati persetujuan pengkinian.

---

## 8. Agunan

### 8.1 Fakta di sistem saat ini

Fakta sistem, bukan aturan Surat PK.

- Kardinalitas: **1 kredit : banyak agunan**. Satu agunan milik tepat satu kredit. Bukan N:N.
- `agunan.loan_contract_id` bukan unique. Satu kredit boleh punya banyak baris agunan.
- Dropping **tidak** mengecek agunan. Kredit bisa di-drop dengan 0, 1, atau banyak agunan.
- Agunan boleh diinput sebelum atau sesudah dropping.
- Detail kredit menampilkan **daftar** agunan, bukan satu kendaraan.
- LTV memakai **jumlah** nilai taksasi agunan COMPLETE.
- Peringatan “agunan ganda” mengecek rangka + mesin + BPKB yang sama pada kredit **ACTIVE lain**. Itu tidak menahan agunan kedua pada kredit yang sama. Peringatan itu soft, simpan tetap bisa lanjut.
- COMPLETE wajib terikat kredit. DRAFT boleh tanpa kredit.
- Agunan COMPLETE tidak bisa kembali ke DRAFT, tetapi bisa dipindah ke kredit lain lewat pengkinian yang disetujui.

### 8.2 Kecocokan dengan Excel

Sheet Inputan hanya punya satu blok DATA KENDARAAN.

| Jumlah agunan COMPLETE | Perilaku |
|---|---|
| 0 | **PUTUS (K-5).** Data kendaraan kosong, unduh tetap boleh. |
| 1 | **PUTUS.** Isi otomatis, tanpa picker. |
| 2 atau lebih | **PUTUS (G-1, G-2, G-8).** Staff memilih satu agunan, satu kendaraan per unduhan. Sebelum dipilih, data kendaraan kosong dan terkunci, unduh tetap boleh. |

Harga OTR / DP / tenor tetap dari kredit, meskipun kendaraan diambil dari satu agunan.

### 8.3 Aturan Surat PK

- **PUTUS.** Hanya agunan COMPLETE.
- **PUTUS.** Jika tepat 1 COMPLETE, isi otomatis.
- **PUTUS (G-3, G-4).** Pilihan, termasuk yang otomatis, tersimpan saat Simpan dan dipertahankan bila agunan bertambah.
- **PUTUS (G-5).** Bila agunan terpilih dipindah, pilihan dikosongkan dan user diberi tahu. Bila tersisa tepat satu, agunan itu dipakai otomatis.
- **PUTUS (G-6).** Daftar pilihan menampilkan merk/tipe, nopol, dan no. BPKB.
- **PUTUS (G-7).** Isian `J32`–`J44` menempel ke kredit + agunan. Harga, DP, tenor, dan angka sewa beli tetap per kredit.
- **PUTUS.** Isian kendaraan tanpa agunan menempel ke kredit. Setelah agunan ditambahkan, isian itu tidak dipakai dan user diberi tahu.

---

## 9. Menu dan hak akses

| Item | Status |
|---|---|
| Menu cetak | **PUTUS.** Pengajuan Kredit → Surat PK |
| Tab master | **PUTUS.** Master Kredit → Surat PK |
| Mapping access | **PUTUS.** Menu `MASTER_KREDIT` |
| Cetak access | **PUTUS.** Menu Surat PK |
| Lisensi | **PUTUS.** Aktif lewat paket add-on EVANA, tidak di-gate EDGE. Lihat bagian 10. |
| Lihat dan unduh | **PUTUS.** Sesuai cakupan cabang menu Kredit, dicek di semua endpoint. |
| Simpan | **PUTUS.** Hanya cabang home, sama seperti menu Kredit. Superadmin dikecualikan. |

Surat PK perlu endpoint sendiri, supaya user yang hanya punya menu ini tetap bisa memilih kredit.

| Kode menu | **PUTUS (M-2).** `PENGAJUAN_SURAT_PK` |
| Pemberian menu | **PUTUS (M-4).** Assignable seperti menu Pengajuan lain. |
| Posisi kartu | **PUTUS (M-6).** Setelah Scoring. |
| Kredit yang bisa dipilih | **PUTUS (U-1, U-5).** Draft, Menunggu dropping, dan Aktif, dengan nasabah COMPLETE. |
| Pencarian | **PUTUS (U-3).** No. referensi, CIF, nama, no. kontrak. |

Panduan Pusat Bantuan untuk kedua layar hanya tampil saat modul aktif (M-5).

Master Kredit saat ini sudah punya tab: Produk, Auto Debet, Jadwal Kredit, Kolektibilitas, Pelunasan Dipercepat, Biaya Kredit, Peringatan Kredit. Tab Surat PK akan menambah di grup itu.

---

## 10. Paket add-on EVANA

### 10.1 Keputusan

- **PUTUS.** Surat PK dikirim lewat paket add-on bernama **EVANA**, khusus untuk klien ini.
- **PUTUS.** Semua klien memakai satu versi Xentrix. Paket EVANA dikirim terpisah dan dipasang di atas Xentrix biasa.
- **PUTUS.** Paket diaktifkan dengan kunci lisensi bertanda tangan yang terikat mesin klien.
- **PUTUS.** Dibuat modular, supaya fitur khusus lain untuk klien ini bisa masuk ke paket yang sama.
- **PUTUS.** Template dianggap tidak akan berubah, jadi tidak perlu fitur upload template untuk staff.

### 10.2 Isi tiap bagian

**Update Xentrix biasa**, diterima semua klien:

- Layar, kode backend, dan tabel Surat PK dalam keadaan mati.
- Saklar modul umum untuk mengaktifkan add-on per instalasi.

**Paket EVANA**, hanya untuk klien ini:

- Kunci lisensi yang membuka paket `EVANA` di mesin klien. **PUTUS:** kunci dikirim terpisah dari file zip, karena masa tukarnya 1 jam.
- Template Excel klien.
- Nilai default klien, misalnya `Tanjungpinang` dan mapping awal.
- Manifest berisi nama paket, versi paket, daftar fitur, versi minimum Xentrix, dan SHA-256 tiap berkas.

Nama file: `Xentrix-addon-evana-1.0.zip`. Isinya:

| Berkas | Isi |
|---|---|
| `manifest.json` | Manifest paket |
| `manifest.sig` | Tanda tangan RSA-SHA256 (base64) atas awalan `XENTRIX-ADDON-V1` + baris baru + isi manifest, memakai kunci lisensi |
| `surat_pk/template.xlsx` | Template Excel |
| `surat_pk/default.json` | Mapping default, bentuk `{"mapping": {"KODE": {"sumber": "...", "konstanta": "..."}}}` |

Contoh manifest (**PUTUS**):

```json
{
  "format": 1,
  "paket": "EVANA",
  "versi": "1.0",
  "minXentrix": "<versi Xentrix pertama yang memuat Surat PK>",
  "fitur": ["SURAT_PK"],
  "berkas": {
    "surat_pk/template.xlsx": "<sha256>",
    "surat_pk/default.json": "<sha256>"
  }
}
```

### 10.3 Aturan modular

- Satu paket bisa berisi beberapa fitur. EVANA dimulai dengan Surat PK. Fitur khusus berikutnya untuk klien ini masuk ke versi EVANA berikutnya, misalnya 1.1.
- Nama fitur di kode tetap umum (`suratpk`). `EVANA` adalah nama paket yang membuka fitur itu. Klien lain yang nanti butuh Surat PK bisa mendapat paket sendiri dengan template mereka.
- Kode modul punya folder sendiri, misalnya `com.motokredit.suratpk` di backend dan `pages/pengajuan/suratpk` di frontend.
- Modul membaca data kredit, nasabah, dan agunan lewat service yang sudah ada.
- Satu pemeriksaan, misalnya `requireModule("SURAT_PK")`, menjaga menu, tab Master Kredit, dan semua endpoint. Tab Master perlu pemeriksaan ini karena memakai menu `MASTER_KREDIT` yang umum.
- Nilai khusus klien, seperti `Tanjungpinang`, berasal dari paket dan tidak ditanam di kode.
- **PUTUS.** Satu fitur hanya boleh disediakan oleh satu paket di satu instalasi. Fitur aktif bila ada di lisensi dan di paket yang terpasang.

### 10.4 Pemasangan

1. Klien memasang update Xentrix biasa yang sudah memuat modul.
2. Tim menerbitkan kunci `MODULE` untuk EVANA dari HQ, memakai kode mesin klien.
3. Superadmin menempel kunci di Setting → Lisensi, tab Add-on, lalu mengunggah file zip tanpa diekstrak. Menu dan tab Master langsung muncul.
4. Update Xentrix berikutnya tetap memakai jalur biasa dan EVANA tetap aktif.

Merakit paket dari root repo:

```
python tools/addon/buat_paket.py --paket EVANA --versi 1.0 --min-xentrix <versi rilis pertama dengan Surat PK> --template data/suratpk/template-surat-pk.xlsx --default data/suratpk/default-surat-pk.json
```

Hasilnya ada di `releases/patches/archive/` dan dibagikan lewat tab Package HQ. Skrip ini hanya memeriksa bentuk dasar. Rumus template dan isi mapping diperiksa penuh saat dipasang di CORE, jadi coba pasang paket baru sebelum dikirim.

**PUTUS** teknis (L-2 s/d L-6):

- Surat PK tidak tersedia saat trial. CORE harus aktif lebih dulu.
- Hanya superadmin yang mengaktifkan lisensi dan memasang paket.
- Template dan default disimpan di database supaya ikut backup.
- Daftar fitur yang dibuka ikut ditandatangani di dalam kunci lisensi.
- Paket ditolak dengan pesan jelas jika versi Xentrix terlalu lama.
- Versi paket yang lebih lama ditolak. Versi yang sama boleh dipasang ulang.
- Pembaruan paket EVANA tidak menimpa mapping dan data Surat PK yang sudah disimpan klien. Baris mapping yang tidak diubah klien mengikuti default baru.
- Paket dirakit manual. HQ hanya membagikannya ke perusahaan yang punya lisensi `MODULE` untuk paket itu, dan mencatat tiap unduhan.

### 10.5 Batasan dan alasan

- Paket EVANA membawa template dan pengaturan, dengan kunci lisensi terpisah. Kodenya datang lewat update Xentrix biasa, jadi fitur baru butuh satu rilis Xentrix sebelum bisa diaktifkan.
- Kode modul ada di build semua klien dalam keadaan tidak aktif. Template klien tidak ikut.
- Versi Xentrix terpisah tidak dipakai. Setiap patch mengganti seluruh `app.jar` dan frontend serta hanya berlaku dari satu versi asal. Jalur terpisah berarti dua build untuk tiap perbaikan, risiko modul hilang jika patch biasa terpasang, dan risiko bentrok nomor Flyway.
- Sistem plugin yang membawa kode di dalam paket belum dibuat. Pertimbangkan lagi jika banyak klien punya fitur khusus masing-masing, atau jika kodenya harus dirahasiakan.

### 10.6 Wipe saat aktivasi CORE

**PUTUS:** saat factory wipe berjalan, Surat PK dimulai dari awal.

| Data | Perlakuan |
|---|---|
| Overwrite, isian manual, agunan terpilih, riwayat unduhan | Dihapus |
| Pengaturan mapping Master Kredit | Dihapus, kembali ke default dari paket EVANA |
| Template terpasang | Dipertahankan |
| Catatan aktivasi EVANA | Dipertahankan |

- Tabel yang dihapus dimasukkan ke `CLEAR_TABLES` di `FactoryWipeService`. Jika tabel dengan foreign key ke `loan_contracts`, `agunan`, atau `debitur` tertinggal, aktivasi CORE gagal untuk **semua** klien.
- Wipe mengulang ID dari 1, jadi data per kredit wajib ikut terhapus agar tidak menempel ke kredit baru.
- Default dari paket EVANA disimpan terpisah dari pengaturan mapping, supaya bisa dipakai lagi setelah wipe.
- Tabel yang dipertahankan tidak boleh punya foreign key ke tabel yang dihapus.
- Wipe berjalan pada aktivasi CORE pertama, dan juga saat backup dipulihkan di mesin lain lalu kunci CORE baru dimasukkan. Di mesin baru, EVANA butuh kunci baru.

### 10.7 Dampak ke modul lain

Risiko rendah. Surat PK hanya membaca data kredit, nasabah, dan agunan, lalu menulis ke tabelnya sendiri. Dropping, angsuran, jurnal, dan EOD tidak diubah.

Aturan pemisahan untuk implementasi:

- Surat PK boleh memanggil Kredit, Nasabah, dan Agunan. Modul-modul itu tidak memanggil Surat PK.
- Migrasi hanya menambah tabel baru.
- Hapus draft kredit harus tetap jalan. Pakai `ON DELETE CASCADE` (S-4) supaya kode Kredit tidak berubah.
- Pergantian nasabah dideteksi di Surat PK dengan menyimpan ID nasabah saat data disimpan.
- Surat PK memakai endpoint sendiri. Endpoint Kredit yang ada tidak dibuka untuk menu ini, karena sebagian tidak mengecek cakupan cabang.
- Pemeriksaan baru di `MenuAccessService` hanya berlaku untuk menu add-on.
- Daftar menu di pengaturan user (`UserAdminController`) ikut disaring.
- Template hilang atau rusak hanya menonaktifkan add-on. Backend tetap bisa start.

**PUTUS** operasional (L-5):

- Isi paket ditandatangani. Zip maksimal 5 MB, isinya maksimal 20 MB, dan hanya file yang dikenal fitur yang diterima.
- Restore backup mengganti seluruh database, termasuk lisensi. Backup sebelum EVANA dipasang akan menghilangkan EVANA, jadi file paket disimpan. Untuk mengaktifkan lagi dibutuhkan kunci baru.
- Template di paket EVANA sudah bersih. File COBA berisi data yang tampak seperti data nasabah asli dan sudah ada di git. Template kerja di `data/suratpk/` dan paket di `releases/patches/archive/` diabaikan git.
- Versi EVANA yang terpasang ditampilkan di layar lisensi.
- Siapkan tes otomatis untuk mapping dan satu contoh hasil Excel untuk dicek sebelum rilis.

Uji sebelum rilis:

- Aktivasi CORE dan factory wipe
- Hapus draft kredit yang punya data Surat PK
- Kunci lisensi CORE, EDGE, dan BRANCH yang lama
- Instalasi dengan dan tanpa EVANA

### 10.8 Pertanyaan

L-2 s/d L-6 sudah dijawab di bagian 11.

---

## 11. Pertanyaan terbuka per phase

Isi kolom **Jawaban**, lalu perbarui bagian spesifikasi terkait. Kolom **Usulan** belum mengikat. Kode S, T, C, H-2, W-8, W-9, dan L-4 s/d L-6 ditambahkan saat dokumen ini dirapikan.

### Untuk PHASE 1.2–1.3

| Kode | Pertanyaan | Usulan | Jawaban |
|---|---|---|---|
| W-1 | Tautan `[1]Inputan` di Penjamin dibereskan sekarang atau menjelang produksi? | Sekarang, dan hapus tautan luarnya | Sekarang, tautan luar dihapus |
| W-8 | Sel isian di salinan template kerja dikosongkan sejak awal? File COBA asli tetap utuh. | Ya | Ya |
| H-1 | `J8`: A tetap `=TODAY()`, B tulis tanggal sistem sebagai nilai, atau C lainnya? | B | B |
| P-2 | Format gabungan alamat KTP? | Ikuti contoh: `{alamat} RT/RW : {rt}/{rw} Kelurahan/Desa {kel} Kecamatan {kec} {kab/kota}` | Ikuti usulan |
| P-7 | Field kosong ditulis kosong atau `-`? Sel kosong yang dibaca langsung tampil `0`. | `-` untuk teks, kosong untuk angka | `-` untuk teks, kosong untuk angka |
| K-1 | Format Merek / Type? | `{merk} {tipe}` | `{merk} {tipe}` |
| T-1 | Tipe dan format sel di 6.5 disetujui? | Ya | Ya |

### Untuk PHASE 2.1–2.3

| Kode | Pertanyaan | Usulan | Jawaban |
|---|---|---|---|
| M-2 | Kode menu? | `PENGAJUAN_SURAT_PK` || Ikuti usulan |
| M-4 | Siapa yang langsung mendapat menu? | Assignable seperti menu Pengajuan lain || Ikuti usulan |
| M-6 | Posisi kartu di hub? | Setelah Scoring || Ikuti usulan |
| U-1 | Status kredit yang bisa dipilih? | Draft, Menunggu dropping, Aktif || Ikuti usulan |
| U-3 | Kolom pencarian? | No. referensi, CIF, nama, no. kontrak || Ikuti usulan |
| U-5 | Nasabah Draft boleh dipilih lewat kreditnya? Nama bisa berisi `Draft — {NIK}`. | Tidak || Ikuti usulan |
| K-5 | Tanpa agunan COMPLETE, bagian kendaraan kosong dan unduh tetap boleh? | Ya || Ikuti usulan |
| U-6 | Bentuk halaman? | Satu halaman panjang per bagian || Ikuti usulan |
| U-20 | Mirip form Excel atau tabel checklist? | Form rapi per bagian dengan urutan seperti Excel || Ikuti usulan |
| U-26 | Unduhan selalu berisi semua sheet? | Ya || Ikuti usulan |

### Untuk PHASE 3.1–3.3

| Kode | Pertanyaan | Usulan | Jawaban |
|---|---|---|---|
| S-1 | Staff boleh sengaja mengosongkan field otomatis? | Ya, disimpan sebagai overwrite kosong | Ikuti usulan |
| S-2 | Unduh saat ada perubahan belum disimpan? | Tawarkan Simpan & Unduh atau batal | Ikuti usulan |
| H-2 | Tanggal ikut data live, dan `J9` mengikuti `J8` yang dioverwrite? | Ya | Ikuti usulan |
| G-7 | Overwrite kendaraan menempel ke mana? | Per kredit + agunan untuk `J32`–`J44`. Tanpa agunan, menempel ke kredit | Ikuti usulan |
| G-1 | Lebih dari satu agunan, staff memilih satu? | Ya | Ikuti usulan |
| G-2 | Belum memilih: kendaraan kosong dan unduh boleh? | Ya | Ikuti usulan |
| G-3 | Pilihan disimpan bersama data Surat PK? | Ya, termasuk pilihan otomatis | Ikuti usulan |
| G-4 | Pilihan lama dipertahankan saat agunan bertambah? | Ya (jawaban sementara) | Ikuti usulan |
| G-5 | Agunan terpilih dipindah ke kredit lain? | Kosongkan pilihan dan beri tahu user | Ikuti usulan |
| G-6 | Isi daftar pilihan? | Merk/tipe, nopol, no. BPKB | Ikuti usulan |
| G-8 | Satu kendaraan per unduhan? | Ya | Ikuti usulan |
| S-3 | Dua user menyimpan bersamaan? | Tolak simpanan kedua dan minta muat ulang | Ikuti usulan |
| S-4 | Draft kredit dihapus? | Data Surat PK ikut terhapus | Ikuti usulan |

### Untuk PHASE 4.1–4.3

| Kode | Pertanyaan | Usulan | Jawaban |
|---|---|---|---|
| K-2 | Mapping pokok, bunga, administrasi, uang sewa? | Versi pertama hanya isi manual, dengan peringatan jika `K48`/`K49` kosong | Ikuti usulan |
| T-2 | Daftar pilihan dropdown di bagian 5 final? | Ya, tanpa "Kota dari alamat perusahaan" | Ikuti usulan, dengan K-2 untuk angka sewa beli |
| P-6 | Bagian pasangan untuk nasabah belum kawin? | Tetap tampil, opsional | Tetap tampil; dihitung hanya bila nasabah Kawin |
| D-2 | Bagian penjamin jika tidak ada penjamin? | Tetap tampil, opsional | Ikuti usulan |
| U-7 | Status per bagian atau per field? | Keduanya | Ikuti usulan |
| U-8 | Ringkasan di atas? | Ya | Ikuti usulan |
| U-9 | Tampilkan hasil rumus? | Hanya `K50` | Ikuti usulan |
| U-11 | Peringatan sebelum unduh jika ada yang kosong? | Ya | Ikuti usulan |
| U-12 | Teks peringatan? | `Masih ada data kosong. File tetap bisa diunduh.` | Ikuti usulan |
| U-13 | Data Nasabah kosong? | Isi lewat overwrite, plus petunjuk singkat | Ikuti usulan |
| U-14 | Data Kredit kosong? | Sama dengan U-13 | Ikuti usulan |
| U-15 | Data Agunan kosong? | Sama dengan U-13 | Ikuti usulan |
| U-16 | User tanpa menu sumber? | Sama dengan U-13 | Ikuti usulan |
| U-18 | Cara memuat ulang data sumber? | Tombol muat ulang | Ikuti usulan |
| U-21 | `-` dianggap kosong? | Ya jika dari data sumber, tidak jika sengaja diisi staff | Ikuti usulan |
| U-22 | Angka `0` dianggap terisi? | Ya | Ikuti usulan |
| U-24 | Warna status? | Hijau terisi, kuning kosong, biru diubah, abu-abu rumus | Ikuti usulan |
| U-25 | Kapan bagian dianggap lengkap? | Semua field non-opsional terisi, termasuk field manual | Ikuti usulan |
| U-4 | Perlu riwayat unduhan? | Ya, catat siapa dan kapan | Ikuti usulan |

### Untuk PHASE 5.1–5.4

| Kode | Pertanyaan | Usulan | Jawaban |
|---|---|---|---|
| L-2 | Surat PK boleh dipakai saat trial? | Tidak | Tidak |
| L-4 | Masa berlaku lisensi modul dan isi klaimnya? | Ikuti pola EDGE, daftar fitur ikut ditandatangani | Ikuti EDGE. Klaim `paket` dan `fitur`. Kunci baru menggantikan daftar fitur |
| L-3 | Siapa yang memasang paket? | Tim kita lewat superadmin | Hanya superadmin. User lain hanya melihat status bila ada lisensi |
| L-5 | Usulan teknis di 10.4 dan 10.7 disetujui? | Ya | Ya. Kunci terpisah dari zip, downgrade ditolak, saklar dev dihapus |
| L-6 | Paket add-on dirakit HQ atau manual? | Dirakit manual, HQ mencatat dan membagikannya | Dirakit manual. HQ membagikan hanya ke perusahaan berlisensi paket itu |

### Untuk PHASE 6.1–6.3

| Kode | Pertanyaan | Usulan | Jawaban |
|---|---|---|---|
| W-3 | Template produksi dari file COBA atau file FINAL lain? | Tanya klien | Sementara dari file COBA, menunggu konfirmasi klien |
| W-5 | Siapa mengisi `XXX` dan membetulkan tahun `2026`? | Klien memberi isinya | Tahun mengikuti `J8`. `XXX` menunggu isi dari klien |
| W-6 | Sisa data contoh di sheet lain? | Dibersihkan | Dibersihkan. Tabel angsuran Kwitansi dihitung otomatis |
| W-7 | `Penjamin!C22`, `C25`, `R70` perlu dibetulkan? | Tanya klien | Dibiarkan, karena tidak terlihat saat dicetak |
| W-9 | Isian manual di sheet lain tetap diketik di Excel? | Ya untuk versi pertama | Ikuti usulan |
| C-1 | Apa arti dan format ID_COS `05260032`? | Tanya klien. Sementara pakai no. referensi | Sementara tetap no. referensi |
| M-5 | Perlu panduan Pusat Bantuan? | Ya | Ya, untuk Surat PK dan pengaturannya |

### Sudah ditutup

- W-2, W-4: keputusan no. 17 dan 19.
- U-2: keputusan no. 32.
- U-10: keputusan no. 13.
- U-17, U-19: usang, field manual diisi di Surat PK.
- L-1: add-on EVANA dengan lisensi bertanda tangan.

---

## 12. Log diskusi

### 29 Desember 2026, awal

1. Cetak kapan saja. Yang penting ketahuan mana terisi dan mana belum.
2. Tanggal: tanggal sistem, untuk sekarang.
3. Field yang tidak ada di aplikasi: jangan diisi otomatis.
4. Unduhan: Excel saja.

### 29 Desember 2026, mapping dan overwrite

1. Mapping ambigu diatur di Master Kredit → Surat PK. Bukan cari bebas database.
2. Field ambigu dipilih saat diskusi; daftar ada di bagian 5.
3. Unduh selalu boleh meski data belum lengkap.
4. Layar Surat PK: preview, overwrite, ubah overwrite, revert, Simpan.

Lalu dikunci:

1. Nama menu: Surat PK
2. Overwrite tidak mengubah Nasabah/Kredit/Agunan
3. Field manual diisi dan disimpan di Surat PK
4. Jika data asli berubah, overwrite tetap sampai revert
5. Simpan pakai tombol, bukan auto-save
6. Siapa pun dengan menu Surat PK boleh overwrite
7. Siapa pun dengan MASTER_KREDIT boleh ubah mapping
8. Default mapping boleh mengikuti yang paling cocok; uang sewa beli isi manual dulu

### 29 Desember 2026, workbook dan agunan

1. Multi-agunan dicek di sistem: 1 kredit bisa banyak agunan; dropping tidak menahan.
2. Sheet hidden ikut diunduh.
3. Sample COBA dibiarkan dulu.
4. Nama file: `Surat-PK-{nama}-{noRef}.xlsx`
5. Menu CORE seperti Scoring. Ini dicatat sebagai arah; jika maksudnya lain, koreksi di sini.

Jawaban agunan:

1. Cara pilih jika lebih dari satu agunan: masih terbuka.
2. Hanya agunan COMPLETE.
3. Jika tepat 1 COMPLETE, isi otomatis.
4. Jika ditambah agunan lain, pertahankan pilihan tersimpan. Ini dijawab ya, tetapi multi-agunan secara keseluruhan belum final.

### 30 Desember 2026

1. Modul khusus satu klien, dikelola terpisah. Cara add-on diusulkan, belum dijawab.
2. Template dianggap tidak akan berubah.
3. Semua produk dan jenis kendaraan boleh.
4. Nasabah draft diganti: hapus nilai nasabah dan pasangan, beri tahu user.
5. Cetak ulang memakai data live, dengan penanda perubahan di balik overwrite.
6. Tetap bisa diedit setelah ACTIVE, catat penyimpan terakhir.
7. Tombol salin data pasangan dan tanggungan dari Surat PK sebelumnya.
8. Staff mungkin mengetik manual di sheet lain.
9. Format ID_COS ditanyakan ke klien.
10. Akses cabang mengikuti menu Kredit.
11. Didukung di Microsoft Excel desktop.
12. Uji terima dengan membandingkan kasus contoh COBA.

Sheet selain Inputan sudah diperiksa. Temuannya di bagian 3.2.

### 30 Desember 2026, paket EVANA

1. Surat PK dikirim lewat paket add-on terpisah bernama **EVANA**.
2. Satu versi Xentrix untuk semua klien. Kode modul ikut update biasa dalam keadaan mati.
3. Paket EVANA membawa kunci lisensi, template, default klien, dan manifest.
4. Paket dibuat modular supaya bisa menampung fitur khusus lain.
5. Saat factory wipe aktivasi CORE, semua data Surat PK dihapus dan mapping kembali ke default EVANA. Template dan aktivasi EVANA dipertahankan.

### 30 Desember 2026, rencana implementasi

1. Pengerjaan dibagi menjadi 6 section dan 19 phase (bagian 0).
2. Lisensi sungguhan dikerjakan setelah fitur Surat PK. Sebelum itu dipakai saklar khusus dev.
3. Semua pertanyaan terbuka dikumpulkan di bagian 11 dan dikelompokkan per phase.

### 30 Desember 2026, Section 1

1. PHASE 1.1–1.3 selesai. Semua usulan untuk W-1, W-8, H-1, P-2, P-7, K-1, dan T-1 diterima.
2. Apache POI dipakai untuk mengisi workbook.
3. Nama bulan di `R8`/`R10` dan format angka `R45:R52` bergantung locale Excel. Perlu dicek di komputer klien sebelum 6.1.

### 30 Desember 2026, Section 2

1. PHASE 2.1–2.3 selesai. Semua usulan untuk M-2, M-4, M-6, U-1, U-3, U-5, K-5, U-6, U-20, dan U-26 diterima.
2. Sampai 3.2, kredit dengan lebih dari satu agunan COMPLETE membiarkan data kendaraan kosong.

### 30 Desember 2026, Section 3

1. PHASE 3.1–3.3 selesai. Semua usulan untuk S-1 s/d S-4, H-2, dan G-1 s/d G-8 diterima.
2. `J18` boleh dioverwrite. `J8` tidak boleh dikosongkan.
3. Data kendaraan terkunci selama agunan belum dipilih. Isian kendaraan yang dibuat sebelum ada agunan disimpan terpisah.
4. Pergantian nasabah menghapus seluruh isian DATA PENYEWA. `J8` dan `J9` dikecualikan dari penanda nilai asli berubah.

### 30 Desember 2026, Section 4

1. PHASE 4.1–4.3 selesai. Usulan untuk K-2, T-2, D-2, U-4, U-7 s/d U-9, U-11 s/d U-18, U-21, U-22, U-24, dan U-25 diterima.
2. Pokok, Bunga, Administrasi, dan Uang sewa hanya isi manual di versi pertama.
3. Field pasangan dihitung dalam kelengkapan hanya bila nasabah tercatat Kawin.
4. Salinan diambil dari Surat PK terbaru milik nasabah yang sama, termasuk kredit lunas. Riwayat unduhan menampilkan 20 unduhan terakhir.

### 30 Desember 2026, Section 5

1. PHASE 5.1–5.4 selesai. Usulan untuk L-2 s/d L-6 diterima.
2. Lisensi `MODULE` mengikuti pola EDGE. Kunci yang lebih baru menggantikan daftar fitur paket yang sama.
3. Kunci lisensi dikirim terpisah dari zip.
4. Saklar dev dihapus. Di lingkungan dev pun Surat PK dinyalakan lewat lisensi dan paket.
5. Downgrade paket ditolak, pemasangan ulang versi yang sama diizinkan, dan satu fitur hanya dari satu paket.

### 30 Desember 2026, Section 6

1. Bagian yang bisa dikerjakan tanpa klien diselesaikan. PHASE 6.1 dan 6.3 menunggu persetujuan klien, PHASE 6.2 selesai.
2. Template produksi dibuat dari file COBA dan dibersihkan dari data contoh. Tahun nomor surat dan tabel angsuran Kwitansi dihitung otomatis.
3. Salah ketik terbilang, rentang lookup Kwitansi, serta format bulan dan nominal dibetulkan. Isi perjanjian lain tidak diubah.
4. ID_COS sementara tetap memakai no. referensi.
5. Panduan Pusat Bantuan ditambahkan untuk Surat PK dan pengaturannya.
