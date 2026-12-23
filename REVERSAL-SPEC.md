# Spesifikasi Reversal Lengkap

> **Status:** DRAFT v0.1 — sumber kerja sebelum coding  
> **Tanggal:** 22 Desember 2026  
> **Halaman:** Transaksi → Transaksi Reversal (`/transaksi/reversal`)  
> **Bahasa UI / pesan:** Indonesia  
> **Cara pakai:** coding mengikuti dokumen ini. Jika kode dan dokumen bentrok, update dokumen dulu, baru ubah kode.

---

## 0. Keputusan terkunci

| Topik | Keputusan |
| --- | --- |
| Cakupan halaman | Semua posting **yang dipicu user** dan membuat jurnal, plus komplemen setelah jurnal. |
| EOD / SOD | **Tidak** masuk halaman ini. Auto debet, PPKA EOD, amortisasi EOD, closeout EOD, tutup laba/rugi tetap urusan proses hari. |
| Gate tanggal | Hanya **tanggal sistem hari ini**. |
| Gate pemilik | Hanya transaksi **milik user login** (user transaksi / pengaju). |
| Lookup | Kode 16 digit tetap untuk teller. Jenis lain: **pilih jenis + identifier**. |
| Turunan | Jika ada aktivitas lanjutan yang bergantung, **tolak** reverse sampai turunan itu di-reverse dulu (LIFO per objek). |
| Reversal dari reversal | Tetap **dilarang**. Bukti reversal (kode `14`) tidak bisa di-reverse. |
| Otorisasi | Tetap `OTOR_REVERSAL` + `limitReversal`. Limit kosong = semua wajib otor. |
| Prinsip | Reverse = jurnal lawan **dan** kembalikan state komplemen ke kondisi sebelum posting. Bukan edit diam-diam jurnal lama. |

---

## 1. Tujuan

Halaman Reversal harus terasa lengkap:

1. Setiap transaksi user yang **sudah POSTED dan membuat jurnal** bisa ditemukan dari `/transaksi/reversal`.
2. Reverse membalik **semua** jurnal sumber posting itu, termasuk baris RAK / multi-line.
3. Reverse mengembalikan **komplemen** yang ditulis setelah jurnal: saldo titipan, pecahan kas, status unit, rekening ABA, jadwal, kontrak, agunan, kuantitas/harga, dan sejenisnya.
4. Jika komplemen tidak bisa dikembalikan dengan aman, reverse **ditolak** dengan alasan jelas. Jangan reverse jurnal saja lalu meninggalkan state rusak.

---

## 2. Kondisi sekarang (runtime)

Mesin saat ini: `TransaksiReversalService`.

Yang sudah bisa:

| XX | Jenis | Jurnal di-mirror | Komplemen di-undo |
| --- | --- | --- | --- |
| 01–02 | Setoran | Ya | `saldo_titipan` |
| 03–04 | Penarikan | Ya | `saldo_titipan` |
| 05 | Pemindahbukuan | Ya | titipan sumber + tujuan |
| 06–08 | Pendapatan | Ya | titipan jika channel titipan |
| 09–11 | Biaya | Ya | titipan jika channel titipan |
| 12–13 | Kas Kasanah | Ya | pecahan denominasi |
| 15 | Ledger Lokal | Ya | **hanya status ledger**. Jual kendaraan / buka-tutup ABA **tidak** di-undo |

Yang belum bisa:

- Pelunasan dipercepat (diblok; tidak punya kode 16 digit).
- Dropping / aktivasi kredit.
- Pengadaan dan mutasi pembukuan: Persediaan, Inventaris, BDD.
- Lookup selain kode 16 digit.
- Mirror saat ini hanya mengambil **jurnal pertama** per `sourceType + sourceId`. Cukup untuk teller (satu jurnal per bukti). Tidak cukup untuk pelunasan / dropping yang menulis banyak jurnal.

Ledger Lokal hari ini bisa di-reverse secara jurnal, tetapi:

- unit kendaraan bisa tetap `TERJUAL`
- rekening yang baru dibuka bisa tetap `AKTIF`
- rekening yang ditutup bisa tetap `NONAKTIF`
- `transaksi_ledger_lokal_lines` tidak menyimpan `persediaanId` / flag ABA / norek

---

## 3. Prinsip mesin reverse

Setiap reverse POSTED wajib satu transaksi DB:

1. **Resolve** sumber (jenis + identifier).
2. **Gate** menu, pemilik, tanggal sistem, status, jurnal ada, belum ada reverse blocking.
3. **Gate turunan** — jika ada aktivitas bergantung yang masih hidup, tolak.
4. **Undo komplemen** ke snapshot / kondisi sebelum posting.
5. Tandai sumber `REVERSED` (atau status setara yang disepakati per jenis).
6. Tulis bukti `transaksi_reversals` kode `14`.
7. Post **semua** jurnal sumber, sisi dibalik, event `TRANSAKSI_REVERSAL`.
8. Jika satu langkah gagal, seluruh reverse rollback.

Aturan jurnal:

- Ambil **semua** `journal_entries` milik posting sumber, bukan `findFirst`.
- Balik setiap baris Dr↔Cr, nominal sama, tag cabang sama.
- Keterangan sistem: `Reversal — {label jenis} ({identifier})`.
- Keterangan user: alasan reverse.
- Jangan hapus jurnal lama. Jejak asli + jejak lawan harus tetap ada.

Aturan komplemen:

- Kembalikan nilai **sebelum** posting, bukan “kira-kira lawan”.
- Jika posting menimpa field live (harga, kuantitas, status), reverse wajib punya nilai lama. Jika nilai lama tidak tersimpan, reverse posting itu ditolak sampai ada jejak yang cukup, atau data lama masih bisa direkonstruksi dengan pasti.
- Snapshot otorisasi **bukan** sumber kebenaran reverse untuk posting dalam-limit, karena posting dalam-limit bisa tidak punya request otor.

---

## 4. Gate bersama

Lookup boleh menampilkan detail, tetapi `eligible = false` jika salah satu gagal. Create reverse melempar error.

| Gate | Aturan | Pesan arah |
| --- | --- | --- |
| Menu | `TRANSAKSI_REVERSAL` | seperti sekarang |
| Pemilik | user login = user transaksi / pengaju sumber | Hanya transaksi milik Anda yang dapat di-reversal. |
| Tanggal | tanggal posting sumber = tanggal sistem | Reversal hanya untuk transaksi tanggal sistem hari ini. |
| Status | sumber masih POSTED / AKTIF sesuai jenis; belum REVERSED | Transaksi sudah di-reversal atau status tidak eligible. |
| Bukti reverse | tidak ada reverse `MENUNGGU_OTOR` atau `POSTED` untuk sumber yang sama | Transaksi ini sudah di-reversal atau masih menunggu otorisasi reversal. |
| Jurnal | minimal satu jurnal sumber | Jurnal transaksi sumber tidak ditemukan; tidak bisa mirror reversal. |
| Turunan | tidak ada aktivitas bergantung yang masih hidup | Tidak dapat di-reversal karena masih ada transaksi lanjutan: {daftar}. Reverse dulu transaksi lanjutan. |
| Reversal | sumber bukan bukti reverse | Transaksi Reversal (kode 14) tidak dapat di-reversal lagi. |
| Alasan | wajib, trim tidak kosong | Alasan reversal wajib diisi. |

Cabut permintaan otorisasi (`OTOR_REVERSAL` / `OTOR_PELUNASAN_DIPERCEPAT`): bukti yang masih `MENUNGGU_OTOR` menjadi `DIBATALKAN` dalam transaksi DB yang sama, sehingga pengajuan baru boleh dibuat. Bukti `POSTED` tidak berubah; tidak ada jurnal atau perubahan saldo. Permintaan yang masih `MENUNGGU` tetap memblokir pengajuan kedua.

SA tidak mendapat pengecualian pemilik, kecuali nanti diputuskan lain. Runtime sekarang juga tidak memberi pengecualian itu.

Nominal untuk `limitReversal`:

- Teller 2-sisi / kas / ledger: nominal sumber seperti sekarang.
- Multi-jurnal: **jumlah nilai ekonomi posting**, didefinisikan per jenis di katalog bawah. Jangan pakai hanya jurnal pertama.

---

## 5. Lookup dan UI

Halaman tetap `/transaksi/reversal`. Copy UI bahasa Indonesia.

### 5.1 Dua cara cari

1. **Kode transaksi 16 digit** — tetap untuk XX `01–13` dan `15`. Perilaku lama dipertahankan.
2. **Jenis + identifier** — untuk posting tanpa kode teller.

Usulan jenis lookup:

| Kode jenis UI | Identifier | Contoh |
| --- | --- | --- |
| Teller (kode 16 digit) | kode penuh | `01143022122601` |
| Pelunasan dipercepat | nomor rekening kredit atau id pelunasan hari ini | rekening `...` |
| Dropping / aktivasi | nomor kontrak atau nomor rekening kredit | setelah ACTIVE hari ini |
| Persediaan — pengadaan | id persediaan | `#123` |
| Persediaan — pengkinian harga | id persediaan + jurnal adjust hari ini | jika >1, pilih jurnal |
| Persediaan — convert agunan | id persediaan | |
| Persediaan — tambah/jual stok | id persediaan + jurnal mutasi hari ini | wajib pilih jika >1 |
| Inventaris — pengadaan | nomor inventaris | `INV...` |
| Inventaris — penyelesaian | nomor inventaris | |
| BDD — pengadaan | id BDD | `#45` |
| Ledger Lokal | kode 16 digit `15...` | sudah ada |

Jika satu identifier menghasilkan lebih dari satu posting hari ini milik user, UI wajib menampilkan daftar untuk dipilih. Jangan reverse “yang pertama ketemu”.

### 5.2 Preview sebelum konfirmasi

Preview wajib menampilkan:

- jenis, identifier, tanggal, pemilik, nominal limit
- **semua** jurnal sumber (setiap entry + baris)
- **komplemen** yang akan dikembalikan (status sebelum → sesudah reverse)
- daftar turunan yang memblokir, jika ada
- alasan reverse

Setelah reverse sukses, sumber tetap ada dengan status reversed; jurnal lawan tampil di laporan jurnal.

### 5.3 Yang tidak berubah di UI lama

- Alasan wajib
- Overlimit → window `OTOR_REVERSAL` REMOTE / MEJA
- Setelah sukses, form dikosongkan
- Semua toast / modal / warning bahasa Indonesia, lewat `App.useApp()`

---

## 6. Katalog posting user yang membuat jurnal

Kolom **Komplemen** = state yang ditulis bersama/sesudah jurnal dan wajib kembali saat reverse.

### 6.1 Teller yang sudah reversible

#### Setoran `01` / `02`

- Jurnal: setoran (+ RAK jika lintas cabang)
- Komplemen: `saldo_titipan` naik; status deposit `POSTED`
- Reverse: titipan turun; status `REVERSED`; mirror jurnal
- Turunan pemblokir: penarikan / pemindahbukuan / biaya-pendapatan titipan / pelunasan / auto-debet pada rekening yang sama **setelah** setoran ini, jika reverse membuat titipan tidak konsisten. Aturan praktis v1: tolak jika ada transaksi titipan lebih baru pada kontrak yang sama yang masih POSTED.

#### Penarikan `03` / `04`

- Jurnal: penarikan (+ RAK)
- Komplemen: `saldo_titipan` turun
- Reverse: titipan naik; status `REVERSED`
- Turunan: transaksi titipan lebih baru pada kontrak yang sama

#### Pemindahbukuan `05`

- Komplemen: titipan sumber turun, tujuan naik
- Reverse: kembalikan kedua sisi
- Turunan: transaksi titipan lebih baru pada **salah satu** kontrak

#### Pendapatan `06` / `07` / `08` dan Biaya `09` / `10` / `11`

- Komplemen: titipan hanya jika channel titipan
- Reverse: kembalikan titipan jika perlu
- Turunan titipan: sama seperti setoran/penarikan jika channel titipan

#### Kas Kasanah `12` / `13`

- Komplemen: stok pecahan vault
- Reverse: `applyReversalDenominasi` seperti sekarang; gagal pecahan = reverse gagal
- Turunan: mutasi kas kasanah lebih baru yang memakai pecahan yang sama, jika stok tidak cukup untuk mirror

#### Ledger Lokal `15` — jurnal murni

- Reverse jurnal multi-line + RAK seperti sekarang
- Tidak ada komplemen selain status ledger

#### Ledger Lokal `15` — jual kendaraan

- Jurnal ledger
- Komplemen: unit `AKTIF` → `TERJUAL`
- Reverse: unit kembali `AKTIF`; jurnal di-mirror
- Syarat: unit masih `TERJUAL`; belum convert / pengkinian setelah jual
- Persistensi wajib ke depan: simpan `persediaanId` pada baris ledger
- Data lama tanpa `persediaanId`: reverse ditolak kecuali unit bisa dipastikan unik dari jurnal + COA + tanggal + status `TERJUAL`. Jika tidak unik, tolak.

#### Ledger Lokal `15` — buka Tabungan / Giro

- Komplemen: baris `rincian_aba` baru `AKTIF`, `source_txn = TRANSAKSI_LEDGER_LOKAL + ledgerId`
- Reverse: rekening yang dibuka posting ini menjadi tidak aktif / dihapus sesuai aturan ABA; jurnal di-mirror; saldo COA kembali
- Turunan pemblokir: mutasi ledger lain pada rekening itu setelah pembukaan

#### Ledger Lokal `15` — tutup Tabungan / Giro

- Komplemen: rekening `AKTIF` → `NONAKTIF`, nominal 0
- Reverse: rekening kembali `AKTIF`; nominal di-sync dari saldo COA setelah jurnal lawan
- Syarat: belum ada pembukaan rekening baru pada leaf yang sama

#### Ledger Lokal `15` — penempatan Deposito

- Komplemen: baris deposito `AKTIF`
- Reverse: deposito yang dibuka posting ini dibatalkan / nonaktif
- Turunan: pencairan deposito itu

#### Ledger Lokal `15` — pencairan Deposito

- Komplemen: deposito `AKTIF` → nonaktif
- Reverse: deposito kembali `AKTIF` dengan nominal semula

Satu ledger bisa berisi lebih dari satu komplemen. Reverse harus undo **semua** komplemen ledger itu, atau menolak seluruhnya.

### 6.2 Pelunasan dipercepat

- Pemicu: Setuju `OTOR_PELUNASAN_DIPERCEPAT`
- Pemilik: `user_pengaju_id`
- Tanggal: `tanggal_sistem`
- Identifier: id pelunasan / nomor rekening
- Nominal limit: `total` pelunasan

Jurnal yang mungkin (semua wajib di-mirror):

- `EARLY_PAYOFF_POKOK` / `BUNGA` / `PENALTY` / `DENDA`
- `PPKA_ADJUST` muntah jika saldo PPKA > 0
- Pair 2 sisa amortisasi biaya (`LOAN_FEE_AMORT` terkait payoff)

Komplemen wajib kembali:

- `saldo_titipan` dikembalikan sebesar `total`
- `saldo_berjalan` dikembalikan ke nilai sebelum lunas
- sisa pokok / bunga / denda jadwal dikembalikan
- status angsuran dikembalikan dari `PAID`
- kontrak `PAID_OFF` → `ACTIVE`
- `saldo_ppka_tercatat` dikembalikan
- alokasi `PELUNASAN_DIPERCEPAT` dibatalkan / dihapus
- seed/sisa amortisasi biaya dikembalikan ke state sebelum acknowledge
- KOL CIF dihitung ulang

Syarat reverse pelunasan:

- kontrak masih `PAID_OFF` karena pelunasan ini
- belum ada EOD setelah pelunasan yang mengubah kontrak/PPKA/KOL secara tidak bisa dipisah — karena gate tanggal = hari ini, EOD hari yang sama setelah pelunasan menjadi pemblokir jika sudah jalan
- tidak ada transaksi titipan setelah pelunasan

Nilai sebelum lunas **wajib** di-snapshot saat pelunasan POSTED (saldo berjalan, sisa angsuran, PPKA, status jadwal). Tanpa snapshot, reverse data lama ditolak.

Pelunasan tidak lagi diblok permanen. Guard lama `"Pelunasan dipercepat tidak dapat di-reversal."` diganti gate di atas.

### 6.3 Dropping / aktivasi kredit

- Pemicu: Setuju dropping → `DroppingAktivasiService.onDroppingDisetujui`
- Pemilik: pengaju request dropping
- Tanggal: tanggal sistem aktivasi
- Identifier: nomor kontrak atau nomor rekening
- Nominal limit: plafon

Jurnal (semua wajib di-mirror):

- `LOAN_DISBURSED`
- `PPKA_FORM` jika target > 0
- `LOAN_FEE_PAIR1` per biaya

Komplemen wajib kembali:

- status kontrak setelah reverse: **`REVERSED`** (keputusan terkunci §11 no.1). Kontrak tidak ACTIVE dan tidak kembali ke `MENUNGGU_OTORISASI_DROPPING`
- nomor kontrak + nomor rekening: **jangan dipakai ulang**. Nomor tetap menempel di kontrak `REVERSED` agar tidak dobel; kontrak tidak ACTIVE
- hapus / batalkan jadwal angsuran yang di-generate aktivasi ini
- hapus `contract_balances` aktivasi ini jika belum ada mutasi titipan
- `saldo_ppka_tercatat` kembali 0 / nilai sebelum drop
- KOL CIF sibling dihitung ulang tanpa kontrak ini
- seed amortisasi biaya aktivasi dibatalkan: state tanpa step dihapus; state yang masih dirujuk step audit pelunasan yang sudah di-reverse tetap disimpan dengan `sisa_belum_diamor` = 0. Step audit tidak pernah dihapus
- stub `activation_stub_journals` ditandai reversed

Turunan pemblokir (wajib reverse dulu):

- setoran, penarikan, pemindahbukuan, pendapatan/biaya titipan pada rekening itu
- pelunasan
- convert persediaan ke agunan kontrak itu
- auto debet / EOD yang sudah menyentuh kontrak — karena EOD tidak di-reverse di halaman ini, drop yang sudah kena EOD hari itu **tidak bisa** di-reverse dari sini

Step amortisasi biaya dihitung sebagai sentuhan EOD, kecuali step yang memenuhi semua syarat ini: `early_payoff_id` terisi, `eod_run_id` kosong, jenis `PENUTUP_PELUNASAN`, dan pelunasan itu `REVERSED`. Step lain, atau step yang pelunasannya tidak ditemukan, tetap memblokir.

Dropping reverse hanya aman jika kontrak belum punya kehidupan setelah aktivasi.

### 6.4 Persediaan — pengadaan (create)

- Pemicu: create Persediaan → jurnal `TRANSAKSI_PERSEDIAAN`
- Pemilik: `user_transaksi_id`
- Identifier: id persediaan
- Nominal limit: harga

Komplemen:

- baris `transaksi_persediaan` AKTIF + foto
- `journal_entry_id`

Reverse:

- mirror jurnal create
- status unit menjadi reversed / nonaktif khusus reverse (jangan biarkan AKTIF)
- foto tidak wajib dihapus di v1; baris tidak boleh muncul sebagai stok aktif

Turunan pemblokir:

- pengkinian harga
- convert agunan
- jual kendaraan via Ledger
- tambah/jual stok Lainnya
- otorisasi persediaan yang masih menunggu pada unit itu

### 6.5 Persediaan — pengkinian harga

- Jurnal `PERSEDIAAN_ADJUST`, `source_id = persediaan.id` (**bukan unik** jika adjust berkali-kali)
- Komplemen: `harga` live berubah; field pengkinian lain bisa ikut berubah tanpa jurnal
- Reverse v1: hanya jika adjust ini yang terakhir pada unit, dan nilai harga lama tersimpan
- Lookup wajib memilih **jurnal/posting adjust tertentu**, bukan hanya id unit
- Persistensi wajib ke depan: tabel posting pengkinian (harga lama, harga baru, journal_entry_id, user, tanggal)
- Mutasi stok memblokir hanya jika belum di-reverse dan `created_at`-nya sama dengan atau setelah `created_at` pengkinian. Mutasi yang lebih lama tidak memblokir. Waktu sama atau kosong = urutan tidak pasti → tetap ditolak
- Convert, status `TERJUAL`, dan jual via Ledger yang masih hidup tetap memblokir

Pengkinian non-harga (foto, keterangan) tidak membuat jurnal → di luar reverse jurnal. Jika satu Setuju mengubah harga **dan** field lain, reverse jurnal harga harus juga mengembalikan field lain dari snapshot posting itu, atau reverse ditolak.

### 6.6 Persediaan — convert ke agunan

- Jurnal `PERSEDIAAN_CONVERT` (pair biasa atau pola penarikan + RAK jika titipan)
- `source_id = persediaan.id`
- Komplemen:
  - unit → `DIPINDAHKAN_AGUNAN`
  - agunan baru COMPLETE + foto tersalin
  - jika jalur titipan: `saldo_titipan` kontrak turun

Reverse:

- mirror jurnal convert
- unit kembali `AKTIF`
- agunan yang lahir dari convert ini dibatalkan / dihapus beserta foto salinan
- titipan dikembalikan jika jalur titipan

Turunan pemblokir: pemakaian agunan itu, transaksi titipan setelah convert, perubahan kontrak.

Convert sebagai pemblokir transaksi lain (titipan, pelunasan, dropping): convert yang sudah di-reverse tidak lagi memblokir. Buktinya `persediaan_convert_jejak.reversed` pada jejak dengan `journal_entry_id` yang sama, bukan id persediaan, karena unit bisa di-convert ulang. Jurnal convert tanpa jejak (data lama) tetap memblokir.

### 6.7 Persediaan Lainnya — tambah / jual stok

- Jurnal `PERSEDIAAN_MUTASI`, `source_id = persediaan.id` (**tidak unik**)
- Komplemen: `kuantitas` dan `harga` live ditimpa
- Reverse: kembalikan kuantitas + harga sebelum mutasi; mirror jurnal mutasi itu
- Wajib LIFO: hanya mutasi terakhir yang masih hidup
- Pengkinian harga berjurnal yang lebih baru dan belum di-reverse memblokir; pesan menyebut `Pengkinian harga (#<id persediaan>)`. Reverse pengkinian dulu, lalu mutasi
- Persistensi wajib ke depan: tabel mutasi (arah, qty, harga total, qty/harga sebelum, journal_entry_id, user, tanggal)

Tanpa tabel mutasi, reverse data lama hanya boleh jika state sebelum bisa dipastikan dari satu-satunya mutasi. Jika tidak pasti, tolak.

### 6.8 Inventaris — pengadaan

- Jurnal `TRANSAKSI_INVENTARIS` Pair 1
- Komplemen: header AKTIF, nomor inventaris, jadwal amortisasi PENDING
- Reverse: mirror Pair 1; header reversed; jadwal dibatalkan
- Turunan pemblokir: baris amortisasi yang sudah POSTED (EOD), penyelesaian inventaris

Karena EOD tidak di-reverse di halaman ini: inventaris yang sudah diamortisasi EOD **tidak** bisa di-reverse dari sini.

### 6.9 Inventaris — penyelesaian

- Pemicu user, tanpa otor
- Jurnal: `INVENTARIS_SETTLE_PAIR2` jika ada + `INVENTARIS_SETTLE`
- Komplemen: header SELESAI; sisa jadwal dibatalkan
- Reverse: mirror semua jurnal settle; header kembali AKTIF; baris jadwal yang dibatalkan karena settle ini kembali PENDING jika belum lewat aturan EOD
- Pemilik: user yang menyelesaikan
- Turunan: EOD setelah settle
- Bukti reverse: khusus `INVENTARIS_SETTLE`, `transaksi_reversals.source_id` = `inventaris_penyelesaian_jejak.id`, bukan id inventaris. Setiap penyelesaian di-reverse sendiri, sehingga settle → reverse → settle → reverse boleh; penyelesaian yang sama tidak bisa di-reverse dua kali. `journal_entries.source_id` tetap id inventaris
- Lookup tetap nomor inventaris: pakai jejak yang belum di-reverse; jika tidak ada, jejak reversed terakhir (tampil sudah di-reversal); jika tidak ada jejak sama sekali, ditolak

### 6.10 BDD — pengadaan

- Jurnal `TRANSAKSI_BDD` Pair 1
- Komplemen: header AKTIF + jadwal PENDING
- Reverse: mirror Pair 1; header reversed; jadwal dibatalkan
- Turunan pemblokir: amortisasi EOD yang sudah POSTED

BDD tidak punya penyelesaian user seperti Inventaris pada runtime saat ini. Jika nanti ada, masuk katalog yang sama.

---

## 7. Di luar cakupan halaman ini

Posting berikut membuat jurnal, tetapi **bukan** reverse Transaksi:

| Event | Alasan |
| --- | --- |
| `AUTO_DEBET_*` | EOD |
| `PPKA_FORM` / `PPKA_ADJUST` dari EOD | EOD |
| `INVENTARIS_AMORT` / `BDD_AMORT` | EOD |
| `LOAN_FEE_AMORT` dari EOD / closeout | EOD |
| Closeout lunas alami | EOD |
| `SOD_LABA_RUGI_TUTUP` | SOD |
| Bukti reverse `TRANSAKSI_REVERSAL` | reverse tidak di-reverse |

Jika posting user hari ini sudah “dikunci” oleh EOD, reverse user ditolak. Koreksi setelah EOD bukan tugas halaman ini pada v1.

Rincian ABA sendiri tidak membuat jurnal. Ia hanya komplemen Ledger Lokal.

Pengkinian data non-jurnal tidak masuk reverse.

---

## 8. Model data yang perlu ditambah

`transaksi_reversals` hari ini mengasumsikan sumber teller + kode 16 digit. Perluasan minimal:

- `source_table` / `source_type` untuk jenis baru
- `source_id`
- `source_kode_transaksi` **nullable**, atau kolom identifier tampilan terpisah
- `source_txn_code` nullable untuk jenis non-teller
- nominal limit
- pemilik sumber
- tanggal sumber

Jangan memaksa semua jenis memakai kode 16 digit kecuali nanti diputuskan lain. Keputusan sekarang: teller tetap kode 16 digit; jenis lain pakai jenis + identifier.

Jejak komplemen yang wajib ada untuk posting **baru** setelah fitur ini:

| Posting | Jejak minimum |
| --- | --- |
| Ledger jual / ABA | `persediaanId`, flag buka/tutup, norek, `rincianAbaId`, jenis ABA pada baris atau tabel komplemen ledger |
| Pelunasan | snapshot saldo, jadwal, PPKA, status kontrak sebelum POSTED |
| Dropping | sudah banyak jejak aktivasi; reverse menandai reversed, bukan menghapus jejak audit |
| Persediaan adjust | harga/field sebelum-sesudah + journal id + user + tanggal |
| Persediaan mutasi | qty/harga sebelum-sesudah + journal id + user + tanggal |
| Convert | id agunan yang lahir + jalur titipan + journal id |

Data lama: reverse hanya jika state sebelum bisa dipastikan. Jika tidak, tampilkan alasan Indonesia yang jelas.

Status sumber:

- Teller: tetap `REVERSED`
- Pelunasan / dropping / pembukuan: tambah status reversed yang tidak merusak enum lama, atau tabel tautan reverse. Dropping: kontrak `ACTIVE` → `REVERSED` (nomor kontrak/rekening tetap menempel). Dokumen ini mensyaratkan sumber tidak lagi dianggap hidup.

---

## 9. Urutan implementasi

Kerjakan berurutan. Jangan loncat ke dropping sebelum mesin jurnal-semua + komplemen ledger beres.

| Phase | Isi | DoD |
| --- | --- | --- |
| R0 | Dokumen ini dikunci | Keputusan §0 tidak berubah tanpa update MD |
| R1 | Mesin reverse: semua jurnal sumber, bukti reverse longgar terhadap kode 16 digit, preview semua jurnal | Teller lama tetap lulus; pelunasan/dropping nanti bisa memakai mesin yang sama |
| R2 | Ledger komplemen: jual, buka/tutup ABA, deposito + persistensi baris | Reverse ledger mengembalikan TERJUAL/ABA; tes gagal jika komplemen tertinggal |
| R3 | Gate turunan teller + ledger | Setoran lalu penarikan: setoran tidak bisa di-reverse sebelum penarikan |
| R4 | Pelunasan dipercepat | Reverse mengembalikan kontrak ACTIVE + jadwal + titipan + PPKA + semua jurnal payoff |
| R5 | Dropping | Reverse hanya jika belum ada kehidupan kontrak; semua jurnal aktivasi ter-mirror |
| R6 | Persediaan pengadaan + convert + jejak adjust/mutasi | Stok/status/agunan/titipan kembali; LIFO mutasi |
| R7 | Inventaris + BDD pengadaan; penyelesaian inventaris | Tidak bisa reverse jika EOD sudah amortisasi |
| R8 | UI lookup jenis + identifier, preview komplemen, bantuan, laporan | Halaman reversal menemukan semua jenis §6 milik user hari ini |

Setiap phase: tes service + pesan Indonesia + tidak mengubah posting EOD.

---

## 10. Skenario wajib uji

1. Reverse setoran hari ini milik sendiri → titipan dan jurnal kembali.
2. Reverse setoran orang lain → ditolak.
3. Reverse setoran kemarin → ditolak.
4. Setoran lalu penarikan; reverse setoran → ditolak; reverse penarikan dulu → setoran boleh.
5. Reverse kas kasanah → pecahan kembali; jika stok tidak cukup → gagal utuh.
6. Ledger jual kendaraan → reverse → unit `AKTIF` lagi, jurnal lawan ada.
7. Ledger buka tabungan → reverse → rekening tidak tetap AKTIF.
8. Ledger tutup rekening → reverse → rekening AKTIF lagi.
9. Pelunasan → reverse → kontrak ACTIVE, jadwal dan titipan kembali, semua jurnal payoff ter-mirror.
10. Dropping tanpa transaksi lanjutan → reverse → kontrak tidak ACTIVE, jurnal pencairan/PPKA/Pair 1 ter-mirror.
11. Dropping lalu setoran → reverse dropping ditolak.
12. Pengadaan persediaan lalu jual → reverse pengadaan ditolak.
13. Mutasi stok dua kali → hanya mutasi terakhir yang bisa di-reverse.
14. Inventaris yang sudah kena amortisasi EOD → reverse pengadaan ditolak.
15. Reverse bukti reverse → ditolak.
16. Overlimit → masuk `OTOR_REVERSAL`; remote belum mengubah state; setuju baru menerapkan jurnal + komplemen.
17. Setoran atau dropping lalu convert; reverse convert dulu → convert itu tidak lagi memblokir. Convert ulang yang masih hidup, atau jurnal convert tanpa jejak → tetap ditolak.
18. Mutasi stok lalu pengkinian harga → reverse mutasi ditolak dengan menyebut pengkinian; reverse pengkinian dulu → mutasi boleh. Pengkinian lalu mutasi, atau waktu keduanya sama → reverse pengkinian ditolak.
19. Penyelesaian inventaris → reverse → penyelesaian lagi → reverse: keduanya berhasil dan masing-masing hanya mirror jurnalnya sendiri. Penyelesaian yang sama di-reverse dua kali, atau EOD setelah penyelesaian → ditolak.
20. Dropping dengan biaya amortisasi → pelunasan → reverse pelunasan → reverse dropping: berhasil; step audit tetap ada, sisa amortisasi 0, kontrak `REVERSED`. Pelunasan masih `POSTED`, atau ada step amortisasi EOD → ditolak.

---

## 11. Pertanyaan sisa (tidak menahan draft ini)

Boleh dikunci belakangan, sebelum phase terkait:

1. **Terkunci:** status kontrak setelah reverse dropping = status baru `REVERSED`. Tidak kembali ke `MENUNGGU_OTORISASI_DROPPING`.
2. **Terkunci di §6.3:** nomor kontrak/rekening bekas drop reversed tetap menempel agar tidak dipakai ulang.
3. Apakah reverse pengadaan persediaan menghapus foto, atau hanya menonaktifkan baris?
4. **Terkunci di §6.3:** nominal limit dropping = plafon.
5. Apakah SA boleh reverse milik user lain? Default dokumen ini: tidak.

---

## 12. File runtime yang menjadi acuan

- `backend/src/main/java/com/motokredit/transaksi/service/TransaksiReversalService.java`
- `backend/src/main/java/com/motokredit/transaksi/domain/TransaksiTxnCodes.java`
- `backend/src/main/java/com/motokredit/accounting/domain/JournalEventTypes.java`
- `frontend/src/pages/TransaksiReversalPage.tsx`
- `backend/src/main/java/com/motokredit/loan/service/DroppingAktivasiService.java`
- `backend/src/main/java/com/motokredit/transaksi/service/TransaksiPelunasanService.java`
- `backend/src/main/java/com/motokredit/transaksi/service/TransaksiLedgerLokalService.java`
- `backend/src/main/java/com/motokredit/pembukuan/persediaan/service/TransaksiPersediaanService.java`
- `backend/src/main/java/com/motokredit/otorisasi/service/OtorisasiPersediaanService.java`
- `backend/src/main/java/com/motokredit/pembukuan/inventaris/service/TransaksiInventarisService.java`
- `backend/src/main/java/com/motokredit/pembukuan/bdd/service/TransaksiBddService.java`
