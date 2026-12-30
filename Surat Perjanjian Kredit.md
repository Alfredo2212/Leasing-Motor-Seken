# Surat PK

Dokumen kerja. Belum implementasi menu.

Yang sudah diputus ditandai **PUTUS**. Yang masih terbuka ditandai **TANYA**. Yang baru usulan, belum dikunci, ditandai **USULAN**.

Sumber file yang dicek: `Surat-surat FINAL MSN COBA.xlsx` (dicek 29 Desember 2026; sheet lain dicek 30 Desember 2026).

Nama kerja sebelumnya: Surat Perjanjian Kredit. Nama menu yang dipakai sekarang: **Surat PK**.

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

Modul ini khusus untuk satu klien dan dipasang terpisah. Lihat bagian 10.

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
| 7 | Rumus | **PUTUS.** Sel yang sudah rumus dibiarkan. Aplikasi hanya mengisi sel tanpa rumus. |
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
| 18 | Sample data COBA | **PUTUS untuk sekarang.** Biarkan. Pembersihan nanti saat siap produksi. Database klien masih bersih. |
| 19 | Nama file unduhan | **PUTUS.** `Surat-PK-{nama}-{noRef}.xlsx`. |
| 20 | Lisensi menu | **PUTUS.** Modul khusus satu klien, tidak di-gate EDGE. Cara aktivasi masih **TANYA L-1**. |
| 21 | Agunan yang boleh jadi sumber | **PUTUS.** Hanya agunan **COMPLETE**. |
| 22 | Jika tepat 1 agunan COMPLETE | **PUTUS.** Isi otomatis, tanpa picker. |
| 23 | Pemilik modul | **PUTUS.** Khusus satu klien, dikelola sebagai upgrade terpisah. |
| 24 | Perubahan template | **PUTUS.** Template dianggap tetap. Tidak perlu fitur upload template untuk staff. |
| 25 | Cakupan produk | **PUTUS.** Semua produk kredit dan semua jenis kendaraan. |
| 26 | Nasabah di draft diganti | **PUTUS.** Nilai nasabah dan pasangan yang tersimpan dihapus, user diberi tahu. |
| 27 | Cetak ulang | **PUTUS.** Tetap data live. Beri penanda jika nilai asli di balik overwrite berubah. |
| 28 | Edit setelah ACTIVE | **PUTUS.** Tetap boleh. Catat siapa dan kapan terakhir menyimpan. |
| 29 | Kredit berikutnya nasabah sama | **PUTUS.** Tombol **Salin dari Surat PK sebelumnya** untuk data pasangan dan tanggungan. |
| 30 | Isian di sheet lain | **PUTUS.** Staff mungkin mengetik manual di sheet lain. Penanganannya **USULAN**, lihat 3.3. |
| 31 | ID_COS | **PUTUS.** Tanyakan arti format `05260032` ke klien. |
| 32 | Akses cabang | **PUTUS.** Lihat dan unduh sesuai cakupan cabang menu Kredit. Simpan hanya cabang home. |
| 33 | Aplikasi pembuka | **PUTUS.** Microsoft Excel desktop. |
| 34 | Uji terima | **PUTUS.** Kasus contoh COBA dimasukkan ke aplikasi, lalu semua sheet dibandingkan oleh staff yang biasa mencetak. |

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
- File COBA masih berisi data contoh. **PUTUS untuk sekarang:** biarkan, supaya mudah dicek. Pembersihan nanti saat siap produksi.
- `fullCalcOnLoad` aktif, jadi Excel akan hitung ulang saat file dibuka.
- Sheet Inputan hanya punya **satu** blok DATA KENDARAAN.

**TANYA W-1.** Tautan luar / rumus `[1]Inputan` di sheet Penjamin dibereskan sekarang, atau ditunda sampai siap produksi? **USULAN:** bereskan sekarang dan hapus tautan luarnya.

**TANYA W-3.** Template produksi nanti memakai file COBA ini, atau ada file FINAL lain? Sheet surat masih berisi placeholder `XXX` (lihat 3.2).

W-2 dan W-4 sudah **PUTUS** di tabel keputusan.

**USULAN** data contoh: file COBA asli tetap disimpan untuk pembanding. Salinan yang diisi aplikasi dikosongkan sejak awal, supaya data contoh tidak ikut tercetak saat field kosong.

### 3.2 Temuan di sheet selain Inputan

Dicek 30 Desember 2026. Belum ada yang diubah.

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

`Inputan!J7` (Bertempat) hanya dipakai di `Permohonan_SB!V84`.

**Sisa data contoh**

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
- File contoh: `K50` = 8.916.000, sedangkan `K52` × `J51` = 743.000 × 12 = 8.916.000.
- Sel teks kosong yang dibaca langsung, misalnya `=Inputan!J32`, tampil sebagai `0` di Excel.
- `R8` dan `R10` memakai `TEXT(...,"mmmm")` tanpa kode bahasa Indonesia, jadi nama bulan bisa mengikuti bahasa Excel.
- `Kw_kosong!S15` memakai `=TODAY()` sendiri.
- Tabel angsuran `Kwitansi` hanya sampai baris 42 (36 angsuran), dan tanggalnya hanya terisi 30 baris.
- `Penjamin!C22` dan `R70` membaca data pasangan **penyewa** (`AD11` dst.), padahal konteksnya pasangan penjamin. `Penjamin!C25` juga menyebut pihak itu `PT MAJU SEJAHTERA NUSANTARA`.
- `SPSB_Baru` selalu memuat kalimat persetujuan pasangan. Workbook lama punya sheet `TTD TANPA ISTRI ATAU SUAMI`.

**TANYA W-5.** Siapa yang mengisi placeholder `XXX` dan membetulkan tahun `2026` di nomor surat sebelum template dipakai?

**TANYA W-6.** Sisa data contoh di sheet lain dibersihkan, atau dibiarkan sebagai isian manual staff?

**TANYA W-7.** Apakah `Penjamin!C22`, `C25`, dan `R70` memang salah dan perlu dibetulkan?

### 3.3 Isian manual di sheet lain

**PUTUS:** staff mungkin mengetik manual di sheet selain Inputan.

**USULAN:** untuk versi pertama, isian itu tetap diketik di Excel setelah unduh. Isian tersebut tidak tersimpan di aplikasi dan perlu diketik ulang saat cetak ulang.

---

## 4. Alur yang disepakati

### 4.1 Master Kredit → Surat PK

- Tab baru di Master Kredit, memakai menu `MASTER_KREDIT`.
- Hanya field ambigu yang punya dropdown sumber.
- Field yang sumbernya sudah jelas tidak perlu dropdown.
- Mapping disimpan untuk seluruh perusahaan, bukan diubah tiap kali cetak.
- Staff cetak tidak mengubah mapping dari layar Surat PK.

Bukan cari bebas tabel/kolom database, karena:

- bisa terbuka kolom internal yang tidak untuk surat
- satu sel Excel sering butuh gabungan, misalnya Tempat + Tgl Lahir
- ada nilai yang bukan kolom mentah: tanggal sistem, total penghasilan
- salah pilih kolom bisa mencetak data hukum yang salah

### 4.2 Pengajuan Kredit → Surat PK

1. Cari dan pilih satu kredit.
2. Jika perlu, pilih agunan. Aturan multi-agunan **belum final**, lihat bagian 8.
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

### 4.2.1 Aturan data tersimpan

**PUTUS:**

- Field yang tidak dioverwrite selalu mengikuti data terbaru dan mapping Master terbaru, termasuk saat cetak ulang.
- Jika nilai asli di balik sebuah overwrite berubah, tampilkan penanda di field itu. Untuk ini, nilai asli saat overwrite disimpan ikut dicatat.
- Surat PK tetap bisa diedit setelah kredit ACTIVE. Simpan dan tampilkan siapa yang terakhir menyimpan dan kapan.
- Jika nasabah pada draft kredit diganti, hapus nilai tersimpan untuk data nasabah dan pasangan, lalu beri tahu user.
- Jika nasabah yang sama punya Surat PK sebelumnya, sediakan tombol **Salin dari Surat PK sebelumnya** untuk data pasangan dan jumlah tanggungan. Penyalinan hanya terjadi jika staff menekannya.

**USULAN:**

- Staff boleh sengaja mengosongkan field yang terisi otomatis. Kosong yang disengaja disimpan sebagai overwrite.
- Unduh saat ada perubahan belum disimpan: tawarkan **Simpan & Unduh** atau batal.
- Jika user lain sudah menyimpan lebih dulu, tolak simpanan dan minta muat ulang.
- Jika draft kredit dihapus, data Surat PK-nya ikut terhapus.
- Data tersimpan memakai kode field tetap, bukan alamat sel Excel.

### 4.3 Data yang bisa diambil aplikasi

- Nasabah
- Kredit + biaya kredit
- Agunan COMPLETE yang terikat kredit itu
- Tanggal sistem
- User yang sedang login, jika nanti dipakai

---

## 5. Katalog sumber dan mapping ambigu

Mapping hanya untuk field ambigu. Default di bawah adalah **USULAN** yang boleh dipakai dulu, lalu diubah di Master Surat PK.

| Field Inputan | Kenapa ambigu | Pilihan dropdown | Default usulan |
|---|---|---|---|
| ID_COS | Bisa beberapa nomor | No. referensi kredit, No. kontrak, No. rekening kredit, CIF, Isi manual | No. referensi kredit, sementara menunggu jawaban klien |
| Bertempat | Contoh file `Tanjungpinang` | Konstanta teks, Nama cabang, Kota dari alamat perusahaan, Isi manual | Konstanta `Tanjungpinang` |
| Hari dan tanggal | Di Excel sekarang diketik manual; perjanjian memakai sel ini | Dari tanggal sistem, Isi manual | Dari tanggal sistem |
| Tanggal jatuh tempo | Hari/bulan/tahun diketik terpisah | Dari Tanggal Mulai / JT Pertama, Isi manual | Tanggal Mulai / JT Pertama |
| No. Telp & HP penyewa | Aplikasi punya HP dan telepon rumah | HP, Telepon rumah, HP lalu telepon rumah, Isi manual | HP, jika kosong telepon rumah |
| Alamat Sekarang | Excel sekarang rumus salin Alamat KTP | Tetap rumus salin KTP, Alamat domisili jika beda, Isi manual | Tetap rumus salin KTP |
| Pekerjaan / Usaha | Ada status pekerjaan dan bidang usaha | Status pekerjaan, Bidang usaha, Status + bidang, Isi manual | Status pekerjaan |
| Jumlah Penghasilan | Ada pokok dan total | Total penghasilan, Penghasilan pokok, Isi manual | Total penghasilan |
| Nama BPKB | Ada atas nama dan pemilik | Atas nama BPKB, Pemilik BPKB, Isi manual | Atas nama BPKB |
| Administrasi | Kredit bisa punya beberapa biaya | Jumlah semua biaya, Jenis biaya tertentu, Isi manual | Isi manual dulu |
| Pokok Piutang Sewa Beli | Tidak 1:1 dengan plafon | Plafon kredit, Harga − DP, Isi manual | Isi manual dulu |
| Bunga Piutang Sewa Beli | Aplikasi simpan tarif, Excel simpan nominal | Hitung dari plafon × bunga × tenor, Isi manual | Isi manual dulu |
| Uang sewa / bulan | Aplikasi punya preview angsuran | Angsuran flat aplikasi, Isi manual | Isi manual dulu |
| Adm | Bisa nama pencetak atau diketik | Nama user pengunduh, Nama user penyimpan, Isi manual | Isi manual, diisi di Surat PK |

### 5.1 Catatan hasil cek kode

- **ID_COS.** Contoh `05260032` dan file lama `05260031.xlsx` terlihat seperti bulan + tahun + nomor urut. Di `SPSB_Baru` nomor ini disambung `/SPSB/MSN/2026`. Format aplikasi: `REF/YYYY/XXXXX` dan `XXXX/{KODE}/{KODE_CABANG}/YYYY`. **PUTUS:** tanyakan ke klien. Jika pola itu wajib, perlu penomoran khusus.
- **Sebelum dropping.** No. kontrak, no. rekening kredit, dan cabang kontrak baru terisi saat dropping disetujui.
- **Bertempat.** Profil perusahaan hanya punya satu teks `alamat`, tanpa field kota. **USULAN:** hapus pilihan "Kota dari alamat perusahaan".
- **Konstanta teks** dan **Jenis biaya tertentu** butuh input tambahan di samping dropdown.
- **Pekerjaan.** Status pekerjaan di aplikasi hanya Karyawan Swasta, PNS, BUMN, Profesional, Wirausaha, TNI/Polri. Contoh `Petani/Pekebun` perlu dioverwrite.
- **Bunga.** Suku bunga aplikasi dalam % per tahun. `FlatScheduleGenerator` membulatkan bunga per bulan, dan angsuran terakhir bisa berbeda karena pembulatan pokok.
- **Pokok.** Contoh file = Harga − DP + Administrasi. Pilihan itu belum ada di dropdown.
- **Pengecualian rumus.** `J8` dan `J18` bisa menimpa rumus. Pengecualian ini perlu ditulis di keputusan no. 7.

**USULAN** versi pertama: `K47`, `K48`, `K49`, `K52` hanya isi manual, tanpa pilihan otomatis di dropdown. Tampilkan peringatan khusus jika `K48` atau `K49` kosong, karena `K50` tetap menghasilkan angka.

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
- Adm, sesuai default usulan

**TANYA H-1.** Template sekarang `J8 Tanggal` memakai `=TODAY()`, jadi ikut tanggal komputer saat Excel dibuka. Tanggal sistem aplikasi bisa beda dari tanggal komputer. Untuk unduhan:

- A. Tetap rumus `=TODAY()`
- B. Aplikasi menulis tanggal sistem sebagai nilai, rumus J8 diganti nilai
- C. Lainnya: ...

Usulan sementara: **B**, supaya surat memakai tanggal sistem dan tidak berubah jika file dibuka besok.

**USULAN:** `J8` dan `J9` ikut aturan data live. Staff meng-overwrite tanggal jika tanggal lama perlu dipertahankan. Jika `J8` dioverwrite, `J9` sebaiknya ikut tanggal itu.

**TANYA P-2.** Alamat KTP di Excel satu baris panjang. Format gabungan yang diinginkan seperti apa?

Contoh file: `JL. ... RT/RW : 001/006 Kelurahan/Desa Ranai Kota Kecamatan Bunguran Timur Kabupaten Natuna`

**TANYA P-6.** Jika nasabah belum kawin, bagian istri/suami di layar Surat PK dianggap tidak wajib, tetap tampil kosong, atau disembunyikan?

**TANYA P-7.** Jika field aplikasi kosong, Excel ditulis kosong, atau ditulis `-` seperti file contoh?

**TANYA K-1.** Merek / Type digabung seperti contoh `Yamaha Lexi LX 155 Connected / BPN A/T`, atau format lain?

**TANYA K-2.** Mapping uang sewa beli: pokok, bunga, administrasi, uang sewa/bulan. Untuk sekarang default usulan = isi manual. Kapan dibahas ulang?

**TANYA D-2.** Jika tidak ada penjamin, bagian ini tetap tampil dan boleh kosong?

---

## 6. Peta sheet Inputan

Aturan isi:

- **Rumus** = jangan ditimpa, kecuali `J8` jika diputus diganti nilai tanggal sistem, dan `J18` jika mapping-nya bukan salin KTP.
- **Sumber jelas** = isi otomatis. **USULAN:** jika datanya tidak ada, kosongkan sel supaya sisa nilai template tidak terbawa.
- **Ambigu** = ikut mapping Master Surat PK.
- **Tidak ada di aplikasi** = kosong dulu; staff isi dan Simpan di Surat PK.
- Nilai `-` di file contoh: masih **TANYA P-7**.

### 6.1 Header

| Sel | Label | Jenis di Excel | Contoh di file | Rencana |
|---|---|---|---|---|
| J7 | Bertempat | Isian | Tanjungpinang | Mapping ambigu. Default usulan: konstanta `Tanjungpinang`. |
| J8 | Tanggal | Rumus `=TODAY()` | Tanggal komputer | **PUTUS:** tanggal sistem. Cara tulis masih **TANYA H-1**. |
| R8 | Tanggal panjang | Rumus dari J8 | | Jangan disentuh |
| AN8 | Salinan R8 | Rumus `=R8` | | Jangan disentuh |
| J9 | Hari dan tanggal | Isian manual | Senin tanggal dua puluh lima bulan Mei ... | Mapping ambigu. Default usulan: dari tanggal sistem. Dipakai `SPSB_Baru` dan `Penjamin`. |
| R10 | Tanggal `dd mmmm yyyy` | Rumus dari J8 | | Jangan disentuh |
| AD8 | Hari jatuh tempo | Isian | 25 | Mapping ambigu. Default usulan: dari Tanggal Mulai. |
| AF8 | Bulan jatuh tempo | Isian | Juni | Sama |
| AJ8 | Tahun jatuh tempo | Isian | 2026 | Sama |
| AF7 | `+ 1 bulan` | Label | + 1 bulan | Jangan disentuh, kecuali diputus lain |
| AD10 / AE10 | Hari jatuh tempo terbilang | Rumus | | Jangan disentuh |
| J10 | ID_COS | Isian | 05260032 | Mapping ambigu. Default usulan: no. referensi kredit. |

Catatan file contoh: `J9` saat ini tidak sama dengan `J8`. `J8` mengikuti `TODAY()`, `J9` masih teks 25 Mei 2026.

### 6.2 DATA PENYEWA

| Sel | Label | Jenis | Sumber | Rencana |
|---|---|---|---|---|
| J11 | Nama | Isian | Nasabah.namaLengkap | Isi otomatis jika ada |
| J12 | No. KTP/SIM/PASPOR | Isian | Nasabah.nik | Isi otomatis jika ada |
| J13 | Tempat, Tgl Lahir | Isian | Gabungan tempat + tanggal lahir | Isi otomatis jika ada |
| J14 | No. Telp & HP | Isian | Mapping ambigu | Default usulan: HP, lalu telepon rumah |
| J16 | Alamat KTP | Isian | Alamat KTP nasabah, digabung | Format masih **TANYA P-2** |
| J18 | Alamat Sekarang | Rumus `=J16` | Mapping ambigu | Default usulan: tetap rumus salin KTP |
| J20 | Pekerjaan / Usaha | Isian | Mapping ambigu | Default usulan: status pekerjaan |
| J21 | Jabatan | Isian | Nasabah.jabatan | Isi otomatis jika ada |
| J22 | Nama Perusahaan | Isian | Nasabah.namaPerusahaan | Isi otomatis jika ada |
| J23 | Alamat Perusahaan | Isian | Nasabah.alamatKantor | Isi otomatis jika ada |
| J25 | No. Telp Perusahaan | Isian | Nasabah.teleponKantor | Isi otomatis jika ada |
| K26 | Jumlah Penghasilan | Isian angka | Mapping ambigu | Default usulan: total penghasilan |
| J27 | Jumlah Tanggungan | Isian | Tidak ada di aplikasi | Isi dan Simpan di Surat PK |
| J28 | Nama Ibu Kandung | Isian | Nasabah.namaGadisIbuKandung | Isi otomatis jika ada |
| AD11 | Nama istri/suami | Isian | Tidak ada di aplikasi | Isi dan Simpan di Surat PK |
| AD12 | KTP istri/suami | Isian | Tidak ada di aplikasi | Isi dan Simpan di Surat PK |
| AD13 | TTL istri/suami | Isian | Tidak ada di aplikasi | Isi dan Simpan di Surat PK |
| AD14 | HP istri/suami | Isian | Tidak ada di aplikasi | Isi dan Simpan di Surat PK |
| AD20 | Pekerjaan istri/suami | Isian | Tidak ada di aplikasi | Isi dan Simpan di Surat PK |

### 6.3 DATA KENDARAAN

Sumber kendaraan = agunan COMPLETE yang terikat kredit. Jika tepat 1, pakai itu. Jika lebih dari 1, lihat bagian 8.

| Sel | Label | Jenis | Sumber | Rencana |
|---|---|---|---|---|
| J32 | Nama BPKB | Isian | Mapping ambigu | Default usulan: atas nama BPKB |
| J33 | Alamat BPKB | Isian | Tidak ada di aplikasi | Isi dan Simpan di Surat PK |
| J34 | No. BPKB | Isian | Agunan.bpkbNomor | Isi otomatis jika ada |
| J35 | Tanggal BPKB | Isian | Agunan.bpkbTanggalDikeluarkan | Isi otomatis jika ada |
| J36 | No. Faktur | Isian | Tidak ada di aplikasi | Isi dan Simpan di Surat PK |
| J37 | Tanggal Faktur | Isian | Tidak ada di aplikasi | Isi dan Simpan di Surat PK |
| J38 | Merek / Type | Isian | Gabungan merk + tipe | Format masih **TANYA K-1** |
| J39 | Warna | Isian | Agunan.warna | Isi otomatis jika ada |
| J40 | Nomor polisi | Isian | Agunan.nomorPolisi | Isi otomatis jika ada |
| J41 | Tahun | Isian | Agunan.tahunPembuatan | Isi otomatis jika ada |
| J42 | Nomor mesin | Isian | Agunan.nomorMesin | Isi otomatis jika ada |
| J43 | Nomor rangka | Isian | Agunan.nomorRangka | Isi otomatis jika ada |
| J44 | Isi Silinder | Isian | Tidak ada di aplikasi | Isi dan Simpan di Surat PK |
| K45 | OTR/HARGA MOTOR | Isian angka | Kredit.hargaKendaraan | Isi otomatis jika ada |
| K46 | Uang muka | Isian angka | Kredit.uangMuka | Isi otomatis jika ada |
| K47 | Pokok Piutang Sewa Beli | Isian angka, bukan rumus | Mapping ambigu | Default usulan: isi manual dulu |
| K48 | Bunga Piutang Sewa Beli | Isian angka, bukan rumus | Mapping ambigu | Default usulan: isi manual dulu |
| K49 | Administrasi | Isian angka, bukan rumus | Mapping ambigu | Default usulan: isi manual dulu |
| K50 | Total Harga Sewa Beli | Rumus `=K45-K46+K49+K48` | | Jangan disentuh |
| J51 | Jangka waktu | Isian | Kredit.tenorBulan | Isi otomatis jika ada |
| L51 | Tenor terbilang | Rumus | | Jangan disentuh |
| K52 | Uang sewa / bulan | Isian angka, bukan rumus | Mapping ambigu | Default usulan: isi manual dulu |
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
| J60 | Adm | Isian | Mapping ambigu. Default usulan: isi manual di Surat PK. |

### 6.5 Tipe dan format sel

**USULAN**, mengikuti isi file contoh:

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

**USULAN** tampilan, belum dikunci detailnya:

Setelah kredit dipilih, layar menampilkan kelompok:

1. Header
2. DATA PENYEWA
3. DATA KENDARAAN
4. DATA PENDUKUNG LAINNYA

Tiap baris field menampilkan:

- Nama field seperti di Excel
- Nilai asli
- Nilai yang akan ditulis, jika dioverwrite
- Sumber
- Status: terisi / kosong / diubah / rumus
- Cara isi, jika kosong

Jika ada perubahan belum disimpan, beri peringatan sebelum pindah atau unduh.

**TANYA U-1.** Daftar kredit yang bisa dipilih: semua status, hanya yang masih proses, hanya Aktif, atau lainnya? **USULAN:** Draft, Menunggu dropping, dan Aktif.

**U-2 PUTUS.** Filter cabang mengikuti pola menu Kredit. Lihat bagian 9.

**TANYA U-3.** Pencarian cukup no. referensi / CIF / nama / no. kontrak?

**TANYA U-4.** Perlu riwayat siapa mengunduh kapan, atau cukup overlay Simpan? **USULAN:** catat siapa dan kapan mengunduh, karena file berisi NIK dan nama ibu kandung.

**TANYA U-5.** Nasabah Draft / belum COMPLETE tetap boleh dipilih lewat kreditnya? Nasabah draft tanpa nama tersimpan sebagai `Draft — {NIK}`.

**TANYA U-6.** Setelah pilih kredit, tampilan: satu halaman panjang seperti Excel, tab per bagian, wizard, atau lainnya? **USULAN:** satu halaman panjang per bagian.

**TANYA U-7.** Status cukup per bagian, atau harus per field?

**TANYA U-8.** Perlu ringkasan di atas, misalnya `12 terisi / 8 kosong / 3 diubah`?

**TANYA U-9.** Field rumus Excel ikut ditampilkan sebagai hasil hitungan, atau disembunyikan? **USULAN:** sembunyikan sebagian besar, tampilkan `K50` saja.

**TANYA U-11.** Unduh langsung, atau muncul peringatan dulu jika ada yang kosong? Unduh tetap diizinkan.

**TANYA U-12.** Teks peringatan: `Masih ada data kosong. File tetap bisa diunduh.` Cocok?

**USULAN U-13 s/d U-18:** isi langsung lewat overwrite di layar Surat PK, ditambah petunjuk singkat. Kredit hanya bisa diubah saat draft, dan perubahan nasabah atau agunan COMPLETE melewati persetujuan pengkinian.

**TANYA U-13.** Jika data Nasabah kosong, tombol buka form nasabah itu, hanya petunjuk, atau lainnya?

**TANYA U-14.** Jika data Kredit kosong, arahkan ke menu Kredit?

**TANYA U-15.** Jika data Agunan kosong, arahkan ke menu Agunan?

**TANYA U-16.** Jika user Surat PK tidak punya menu Nasabah/Kredit/Agunan, tampilkan apa?

**TANYA U-18.** Setelah data sumber diperbaiki, layar Surat PK refresh manual, refresh otomatis, atau pilih ulang kredit?

**TANYA U-20.** Layar perlu mirip form Excel, atau cukup tabel checklist yang rapi?

**TANYA U-21.** Nilai `-` dianggap kosong?

**TANYA U-22.** Angka `0` untuk uang muka / biaya dianggap terisi, atau kosong?

**TANYA U-24.** Perlu warna status? Usulan: hijau terisi, kuning kosong, biru diubah, abu-abu rumus.

**TANYA U-25.** Bagian dianggap lengkap jika field aplikasi terisi, meski field manual masih kosong?

**TANYA U-26.** Unduhan selalu berisi semua sheet? **USULAN:** ya.

**USULAN** lain: pasangan dan penjamin tetap tampil sebagai opsional (P-6, D-2), `0` dianggap terisi (U-22), format alamat dan Merek/Type mengikuti contoh (P-2, K-1).

U-10 sudah **PUTUS**: boleh overwrite di layar Surat PK, tidak mengubah data master.  
U-17 dan U-19 sudah usang sebagian: field manual diisi di Surat PK, bukan hanya di Excel. Excel tetap bisa diubah setelah unduh.

---

## 8. Agunan: fakta sistem dan yang belum final

### 8.1 Fakta di sistem saat ini

**PUTUS sebagai fakta, bukan sebagai aturan Surat PK.**

- Kardinalitas: **1 kredit : banyak agunan**. Satu agunan milik tepat satu kredit. Bukan N:N.
- `agunan.loan_contract_id` bukan unique. Satu kredit boleh punya banyak baris agunan.
- Dropping **tidak** mengecek agunan. Kredit bisa di-drop dengan 0, 1, atau banyak agunan.
- Agunan boleh diinput sebelum atau sesudah dropping.
- Detail kredit menampilkan **daftar** agunan, bukan satu kendaraan.
- LTV memakai **jumlah** nilai taksasi agunan COMPLETE.
- Peringatan “agunan ganda” mengecek rangka + mesin + BPKB yang sama pada kredit **ACTIVE lain**. Itu tidak menahan agunan kedua pada kredit yang sama. Peringatan itu soft, simpan tetap bisa lanjut.
- COMPLETE wajib terikat kredit. DRAFT boleh tanpa kredit.
- **PUTUS untuk Surat PK:** hanya agunan COMPLETE yang boleh jadi sumber.

### 8.2 Kecocokan dengan Excel

Sheet Inputan hanya punya satu blok DATA KENDARAAN.

| Jumlah agunan COMPLETE | Perilaku |
|---|---|
| 0 | Field kendaraan kosong. Unduh tetap boleh. |
| 1 | **PUTUS.** Isi otomatis, tanpa picker. |
| 2 atau lebih | Excel tidak punya blok kendaraan kedua. Cara pilih **belum final**. |

Harga OTR / DP / tenor tetap dari kredit, meskipun kendaraan diambil dari satu agunan.

### 8.3 Yang sudah dijawab, tetapi multi-agunan belum dikunci

- Hanya COMPLETE: **PUTUS**
- Jika tepat 1 COMPLETE, isi otomatis: **PUTUS**
- Jika nanti ditambah agunan lain, pertahankan pilihan tersimpan: dijawab “correct”, tetapi pembahasan multi-agunan **belum final**
- Jika lebih dari 1, apakah staff harus memilih satu agunan: **masih terbuka**

### 8.4 Pertanyaan terbuka multi-agunan

**TANYA G-1.** Jika agunan COMPLETE lebih dari satu, apakah Surat PK wajib minta staff memilih satu agunan untuk surat ini?

**TANYA G-2.** Jika staff belum memilih, field kendaraan dibiarkan kosong dan unduh tetap boleh?

**TANYA G-3.** Pilihan agunan disimpan bersama overlay Simpan kredit itu?

**TANYA G-4.** Jika kemudian ditambah agunan COMPLETE lain, pilihan lama tetap dipakai sampai staff mengganti? Jawaban sementara: ya, tetapi belum final.

**TANYA G-5.** Jika agunan yang sudah dipilih kemudian tidak lagi COMPLETE / dilepas dari kredit, apa yang terjadi?

**TANYA G-6.** Daftar pilihan menampilkan apa: merk/tipe, nopol, no. BPKB, status?

**TANYA G-7.** Overwrite field kendaraan menempel ke kredit, atau ke pasangan kredit + agunan terpilih? Jika staff ganti agunan, overwrite kendaraan ikut hilang atau tetap?

**TANYA G-8.** Apakah suatu saat Excel perlu lebih dari satu kendaraan, atau Surat PK selamanya satu kendaraan per unduhan?

**TANYA K-5.** Jika kredit belum punya agunan COMPLETE, bagian kendaraan tetap tampil kosong dan unduh tetap boleh? Arah diskusi: ya, selaras dengan “unduh selalu boleh”.

Catatan G-5: agunan COMPLETE tidak bisa kembali ke DRAFT, tetapi bisa dipindah ke kredit lain lewat pengkinian yang disetujui.

### 8.5 Usulan multi-agunan

**USULAN**, belum dikunci:

- Lebih dari satu: staff memilih satu agunan. Sebelum dipilih, field kendaraan kosong dan unduh tetap boleh.
- Pilihan disimpan, termasuk saat terisi otomatis dari satu agunan, dan dipertahankan jika agunan lain ditambahkan.
- Overwrite dan isian manual kendaraan (`J32`–`J44`) disimpan per kredit + agunan. Harga, DP, tenor, dan angka sewa beli tetap per kredit.
- Jika agunan terpilih tidak lagi terikat kredit itu, kosongkan pilihan dan beri tahu user.
- Daftar pilihan: merk/tipe, nopol, no. BPKB.
- Satu kendaraan per unduhan.

---

## 9. Menu dan hak akses

| Item | Status |
|---|---|
| Menu cetak | **PUTUS.** Pengajuan Kredit → Surat PK |
| Tab master | **PUTUS.** Master Kredit → Surat PK |
| Mapping access | **PUTUS.** Menu `MASTER_KREDIT` |
| Cetak access | **PUTUS.** Menu Surat PK |
| Lisensi | **PUTUS.** Modul khusus klien, tidak di-gate EDGE. Lihat bagian 10. |
| Lihat dan unduh | **PUTUS.** Sesuai cakupan cabang menu Kredit, dicek di semua endpoint. |
| Simpan | **PUTUS.** Hanya cabang home, sama seperti menu Kredit. Superadmin dikecualikan. |

Surat PK perlu endpoint sendiri, supaya user yang hanya punya menu ini tetap bisa memilih kredit.

**TANYA M-2.** Kode menu cetak usulan: `PENGAJUAN_SURAT_PK`. Setuju?

**TANYA M-4.** Default aktif untuk admin saja dulu, atau langsung assignable seperti menu Pengajuan lain?

**TANYA M-5.** Perlu masuk Pusat Bantuan setelah menu jadi?

**TANYA M-6.** Kartu di hub Pengajuan Kredit ditaruh setelah Scoring?

Master Kredit saat ini sudah punya tab: Produk, Auto Debet, Jadwal Kredit, Kolektibilitas, Pelunasan Dipercepat, Biaya Kredit, Peringatan Kredit. Tab Surat PK akan menambah di grup itu.

---

## 10. Modul khusus klien

### 10.1 Keputusan

- **PUTUS.** Surat PK hanya untuk klien ini dan dikelola sebagai upgrade terpisah.
- **PUTUS.** Template dianggap tidak akan berubah, jadi tidak perlu fitur upload template untuk staff.

### 10.2 Usulan cara kelola

**USULAN:** satu versi Xentrix untuk semua klien, dengan Surat PK sebagai add-on yang hanya aktif di instalasi klien ini.

- Kode dan tabel ikut rilis Xentrix biasa, dalam keadaan mati. Klien lain tidak melihat menunya.
- Aktivasi memakai kunci lisensi bertanda tangan yang terikat mesin, mengikuti pola EDGE. `MenuAccessService` sudah menyembunyikan menu EDGE tanpa lisensi, termasuk untuk superadmin.
- Perlu jenis lisensi baru, misalnya `MODULE`, di CORE dan HQ. Saat ini hanya ada `CORE`, `EDGE`, `BRANCH`.
- Template Excel dikirim hanya ke klien ini dalam paket add-on, misalnya `surat-pk-v1`, dan disimpan di database supaya ikut backup.
- Tab Surat PK di Master Kredit dan endpoint-nya ikut dijaga, karena memakai menu `MASTER_KREDIT` yang umum.
- Pencatatan memakai riwayat lisensi dan paket per perusahaan di HQ.

Alur pemasangan:

1. Klien memasang update Xentrix biasa yang sudah memuat modul.
2. Tim menerbitkan kunci Surat PK dari HQ untuk mesin klien.
3. Tim memasang paket add-on. Menu dan tab Master muncul.
4. Update Xentrix berikutnya tetap memakai jalur biasa dan Surat PK tetap aktif.

Versi Xentrix terpisah tidak disarankan. Setiap patch mengganti seluruh `app.jar` dan frontend serta hanya berlaku dari satu versi asal. Jalur terpisah berarti dua build untuk tiap perbaikan, risiko modul hilang jika patch biasa terpasang, dan risiko bentrok nomor Flyway.

Konsekuensi add-on: kode modul ada di build semua klien dalam keadaan tidak aktif. Template klien tidak ikut.

Catatan teknis: aktivasi CORE menjalankan factory wipe. Tabel modul baru perlu diperhitungkan di `FactoryWipeService`.

### 10.3 Pertanyaan

**TANYA L-1.** Setuju dengan cara add-on? Aktivasi memakai lisensi bertanda tangan, atau saklar di `.env` server yang lebih murah tetapi bisa diubah siapa pun yang punya akses ke file itu? **USULAN:** lisensi bertanda tangan.

**TANYA L-2.** Surat PK boleh dipakai saat trial? **USULAN:** tidak, sama seperti EDGE yang butuh CORE aktif.

**TANYA L-3.** Pemasangan template hanya oleh tim kita? **USULAN:** ya, lewat superadmin.

---

## 11. Yang belum dikerjakan

- Menu Surat PK belum dibuat
- Tab Master Surat PK belum dibuat
- Overlay simpan/overwrite/revert belum dibuat
- Mapping final tiap sel Inputan belum semua dikunci
- Aturan multi-agunan belum final
- Mapping uang sewa beli ditunda
- Temuan sheet selain Inputan belum diputuskan (W-5 s/d W-7)
- Cara aktivasi modul khusus klien belum diputuskan
- Arti format ID_COS belum ditanyakan ke klien
- Sample data COBA sengaja belum dibersihkan

Urutan yang disepakati sementara:

1. Lengkapi dokumen ini
2. Kunci pertanyaan yang masih terbuka
3. **USULAN:** prototipe backend yang mengisi salinan workbook, lalu cek logo, tata letak, pengaturan cetak, dan hitung ulang di Excel
4. Baru buat menu
5. Uji terima sesuai keputusan no. 34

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

---

## 13. Pertanyaan yang masih terbuka

Tulis jawaban di sini saat diskusi lanjut.

### Workbook

- W-1:
- W-3:
- W-5:
- W-6:
- W-7:
- H-1:
- ID_COS (jawaban klien):

### Format / tampilan data

- P-2:
- P-6:
- P-7:
- K-1:
- K-2:
- D-2:

### Layar Surat PK

- U-1:
- U-2: Ikut pola menu Kredit.
- U-3:
- U-4:
- U-5:
- U-6:
- U-7:
- U-8:
- U-9:
- U-11:
- U-12:
- U-13:
- U-14:
- U-15:
- U-16:
- U-18:
- U-20:
- U-21:
- U-22:
- U-24:
- U-25:
- U-26:

### Multi-agunan, belum final

- G-1:
- G-2:
- G-3:
- G-4:
- G-5:
- G-6:
- G-7:
- G-8:
- K-5:

### Menu

- M-2:
- M-4:
- M-5:
- M-6:

### Modul khusus klien

- L-1:
- L-2:
- L-3:
