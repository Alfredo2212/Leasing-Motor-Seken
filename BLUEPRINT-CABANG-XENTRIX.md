# Blueprint — Cabang (Xentrix CORE)

> **Status:** Domain **v0.4** — lisensi BRANCH murni + **Master Operasional → Cabang** (nama/aktif/nonaktif) + COA/RAK + penomoran + user home + Kehadiran/Denah terkunci; inventaris dampak CORE lengkap; **engine jurnal transaksi/RAK detail ditunda**; coding **setelah** EDGE  
> **Tanggal:** 18 November 2026  
> **Induk:** Fitur cabang hidup **di dalam Xentrix CORE** — **bukan** produk/SKU terpisah (“Xentrix BRANCH” tidak dipakai)  
> **Companion:** `BLUEPRINT-CORE-XENTRIX.md` · `BLUEPRINT-EDGE-XENTRIX.md` · `BLUEPRINT-HQ-XENTRIX.md`

---

## 0. Keputusan terkunci — lisensi

| No | Topik | Keputusan |
| --- | --- | --- |
| 1 | Di mana fitur | Semua UI/aturan multi-cabang = **CORE** |
| 2 | Cabang pertama (pusat) | Sudah termasuk bersama **Lisensi CORE** (MVP historis = satu pusat) |
| 3 | Tambah cabang | Butuh **Lisensi tambah cabang** — kode dari Xentrix HQ |
| 4 | Nama kode | **Lisensi tambah cabang**; prefix token **`BRANCH-`** |
| 5 | Sekali pakai | Satu kode = **+1 cabang** saja. Butuh 4 cabang tambahan = **4 kode** |
| 6 | Terikat mesin | Kode terikat **MID CORE** yang sama (PC kantor yang sudah UNLOCKED) |
| 7 | Slot lisensi | Kode BRANCH yang sudah di-redeem **tidak** bisa dipakai ulang (bukan refund), meski cabang kemudian di-nonaktifkan |
| 8 | Input di mana | **Pengaturan → Lisensi → tab BRANCH** — **murni redeem kode** saja (tanpa form nama/aktif). Tab nampak; input **disabled** sampai CORE **UNLOCKED** |
| 9 | Trial | **Tidak ada** trial untuk penambahan cabang |
| 10 | Urutan kerja | Coding Cabang **setelah** coding+uji EDGE |
| 10a | Setelah redeem sukses | Sistem **langsung** menambah **1 slot** di **Master → Master Operasional → Cabang** dengan `kode_cabang` auto berikutnya; **nama kosong**; status **NONAKTIF**. SA dilanjutkan ke master itu untuk menamai & mengaktifkan |

---

## 1. Keputusan terkunci — Master Operasional → Cabang

Menu: **Master → Master Operasional → Cabang** (bukan di tab Lisensi).

| No | Topik | Keputusan |
| --- | --- | --- |
| 11 | Isi menu | Daftar unit: kode, nama, status aktif/nonaktif; edit nama; aktifkan/nonaktifkan |
| 12 | Format kode cabang | **3 digit numerik**, zero-padded — **bukan** input manual |
| 13 | Pusat | Kode **`001`** seed bersama Lisensi CORE / MVP. Nama pusat boleh diisi/diubah sesuai aturan rename di bawah. **`001` tidak boleh di-nonaktifkan** |
| 14 | Cabang tambahan | Saat redeem BRANCH sukses → slot baru `002`, `003`, … **langsung** (urutan penomoran otomatis) |
| 15 | Status awal slot baru | **NONAKTIF**, nama **kosong** |
| 16 | Aktifkan | Hanya boleh jika **sudah diberi nama**. Tanpa nama → tombol/aksi aktif ditolak |
| 17 | Rename (nama) | **Boleh** selama cabang itu **belum pernah punya jurnal** di leaf COA yang terikat cabang tersebut |
| 18 | Kunci nama | Setelah **pernah ada ≥1 jurnal** di leaf cabang itu → **nama tidak bisa diganti** lagi |
| 19 | Nonaktifkan | Boleh (kecuali `001`). Efek: **tidak boleh jurnal baru** di cabang itu; **absensi** di titik Kehadiran cabang itu **ditolak**; kontrak/rekening existing = **read-only / laporan OK**, transaksi baru ditolak |
| 19a | Aktifkan lagi | **Boleh** setelah nonaktif (syarat tetap: sudah ber-nama) |
| 19b | User home di cabang nonaktif | **Login ditolak** (SA harus pindahkan home cabang user dulu, atau aktifkan lagi cabangnya) |
| 19c | Kode cabang | **Tidak berubah** setelah terbit (termasuk setelah nonaktif) |
| 19d | Lisensi vs master | Lisensi = **kuota/slot**. Master Cabang = **nama + aktif/nonaktif + operasional** |

```text
Pengaturan → Lisensi → BRANCH   (redeem BRANCH-… saja)
        ↓
Master Operasional → Cabang     (+1 slot, kode auto, NONAKTIF, nama kosong)
        ↓
SA isi nama → aktifkan
        ↓
Siap dipakai (user home, COA/RAK, kehadiran, penomoran, …)
```

---

## 2. Keputusan terkunci — COA per cabang

| No | Topik | Keputusan |
| --- | --- | --- |
| 20 | Model COA | Setelah multi-cabang hidup: **setiap leaf COA operasional terikat cabang**. Bukan satu COA global dipakai semua kantor |
| 21 | Contoh | Titipan nasabah → **Titipan Nasabah Pusat (`001`)**, **Titipan Nasabah Cab1 (`002`)**, **Titipan Nasabah Cab2 (`003`)**, dst. |
| 22 | Struktur kode | Tetap **6 digit** di leaf (koreksi: bukan 5 digit). Hierarki level 1–5 CORE tidak berubah |
| 23 | Seed / pusat | Instalasi awal = COA untuk **pusat `001`**. Cabang baru → harus dilengkapi mapping/leaf COA cabang itu (termasuk RAK; lihat §3–§4) |

> **Open implementasi (belum dikunci cara teknis):** apakah leaf digandakan fisik per cabang, atau satu definisi akun + dimensi `organization_unit_id`. Perilaku bisnis = **saldo & jurnal per cabang**.

---

## 3. Keputusan terkunci — RAK (Rekening Antar Kantor)

| No | Topik | Keputusan |
| --- | --- | --- |
| 30 | Centang RAK | Hanya di **leaf (level 5)** — **tidak** mewarisi seperti amortisasi level 2–4 |
| 31 | UI leaf RAK | Checkbox **RAK** + dropdown **Pusat / Cabang** (daftar unit aktif: `001`, `002`, …) |
| 32 | Pasangan wajib | **2 akun RAK per cabang**: 1 di sisi **aktiva** (kelompok `1xxxxx`, contoh posisi `100000`) + 1 di sisi **passiva/kewajiban** (kelompok `2xxxxx`, contoh posisi `200000`) |
| 33 | MECE binding | Per cabang: tepat **satu** leaf RAK aktiva + **satu** leaf RAK passiva. Tidak boleh dua leaf RAK aktif untuk cabang+sisi yang sama |
| 34 | Label contoh | `RAK Pusat`, `RAK Cab1`, `RAK Cab2` — masing-masing punya pasangan aktiva & passiva |

### 3.1 Gate wajib isi RAK

| No | Topik | Keputusan |
| --- | --- | --- |
| 35 | Syarat lengkap | Setiap unit aktif (pusat + cabang) **wajib** punya pasangan RAK aktiva+passiva yang sudah di-mark + di-bind |
| 36 | Jika belum lengkap | **Transaksi tidak dapat dilakukan** (yang membutuhkan posting / lintas cabang sesuai engine) **dan EOD tidak dapat dilakukan** |
| 37 | Pesan UI (arah) | Bahasa Indonesia, sebut unit mana yang belum punya RAK aktiva dan/atau passiva — pola mirip gate **“COA Belum diatur”** |

### 3.2 Contoh jurnal lintas cabang (PB titipan) — spek; engine detail **ditunda**

PB saldo titipan dari rekening **cabang 1** ke rekening **cabang 2**:

| Akun | Dr | Cr |
| --- | ---: | ---: |
| Titipan nasabah cab 1 | ✓ | |
| RAK cab 1 | | ✓ |
| RAK cab 2 | ✓ | |
| Titipan nasabah cab 2 | | ✓ |

(Posisi RAK aktiva vs passiva pada posting mengikuti aturan neraca §5 — saldo RAK tidak ditampilkan negatif.)

> **Ditunda:** detail engine semua jenis transaksi + aturan jurnal RAK lengkap — dibahas sesi terpisah setelah absensi/user.

---

## 4. Keputusan terkunci — RAK di laporan neraca

| No | Topik | Keputusan |
| --- | --- | --- |
| 40 | Filter laporan | Neraca (dan laporan berbasis COA) bisa pilih: **satu cabang** **atau** **konsolidasi** |
| 41 | Sembunyikan RAK “milik sendiri” | Saat lihat **Pusat** → baris **RAK Pusat** **tidak ditampilkan**. Saat lihat **Cab 1** → **RAK Cab 1** tidak ditampilkan. (RAK unit lain tetap relevan sebagai piutang/hutang antar kantor) |
| 42 | RAK tidak boleh minus | Di neraca, RAK **tidak pernah** tampil negatif. Saldo neto menentukan sisi mana yang berisi |

### 4.1 Posisi otomatis (satu cabang / sudut pandang pusat)

Anggapan laporan = **Pusat**. Tampil pasangan RAK cabang lain:

```text
posisi 1xxxxx (aktiva)     posisi 2xxxxx (kewajiban)
RAK Cab 1                  RAK Cab 1
RAK Cab 2                  RAK Cab 2
```

- Cab 1 **hutang ke pusat** → isi di **posisi 2xxxxx RAK Cab 1** (kewajiban); **1xxxxx RAK Cab 1 = 0** (tidak ditampilkan / nol).
- Cab 2 **piutang dari sudut pusat** → isi di **posisi 1xxxxx**; sisi lawan nol.

Inti: **satu sisi terisi, sisi lain nol** — tidak ada angka negatif di RAK.

### 4.2 Eliminasi konsolidasi

Pada **konsolidasi**, semua pasangan RAK (Pusat, Cab1, Cab2, …) di aktiva & kewajiban **saling eliminasi**:

```text
Contoh RAK Pusat:
  1xxxxx RAK Pusat = 500.001
  2xxxxx RAK Pusat = 500.000
→ ambil yang lebih kecil (500.000), kurangi ke **kedua** sisi
→ sisa tampil: 1  |  0
→ ideal operasional setelah semua pasangan: 0 | 0
```

Aturan yang sama diterapkan **per cabang** untuk pasangan `RAK Cab n` di 1xxxxx vs 2xxxxx.

> **Target sehat konsolidasi:** setelah eliminasi semua pasangan RAK, kontribusi RAK ke neraca konsolidasi = **0 / 0**. Selisih 1 (seperti contoh) = anomali/pembulatan yang harus terlihat & ditelusuri.

---

## 5. Keputusan terkunci — penomoran

Mengganti / memperluas CORE §0 no.22–22b **saat multi-cabang aktif**. Pusat `001` tetap memakai pola yang sama (bukan format lama tanpa kode cabang).

### 5.1 Nomor rekening kredit

| No | Topik | Keputusan |
| --- | --- | --- |
| 50 | Pola | **`{KODE_CABANG}{PREFIX}{YYYYY}`** |
| 51 | `KODE_CABANG` | 3 digit otomatis (`001`, `002`, …) — dari master cabang saat rekening digenerate (cabang kontrak) |
| 52 | `PREFIX` | Dari **Setting → Penomoran**; **boleh kosong**; **sama untuk semua cabang** |
| 53 | `YYYYY` | Sequence **5 digit** — digenerate sistem (detail seq per-cabang vs global = open implementasi, default usulan: **per cabang**) |
| 54 | Bukan opsi | Prefix **tidak** beda per cabang. Yang membedakan kantor = **kode cabang** saja |
| 55 | Contoh | Cab `002`, prefix `01`, seq `17` → `0020100017`. Prefix kosong → `00200017` |

### 5.2 Nomor kontrak (akad)

| No | Topik | Keputusan |
| --- | --- | --- |
| 56 | Pola | **`XXXX/{KODE}/{KODE_CABANG}/YYYY`** |
| 57 | `XXXX` | Sequence 4 digit |
| 58 | `{KODE}` | Kode tengah dari Setting → Penomoran (seed `KRD`) |
| 59 | `{KODE_CABANG}` | 3 digit cabang kontrak (`001` pusat, …) |
| 60 | `YYYY` | Tahun kalender server saat Setuju |
| 61 | Contoh | `0001/KRD/001/2026` (pusat); `0012/KRD/002/2026` (cabang 2) |

> **Dengan atau tanpa cabang tambahan:** format selalu memuat kode cabang. Hanya pusat → tetap **`001`**.

### 5.3 Di mana diatur

| No | Topik | Keputusan |
| --- | --- | --- |
| 62 | Kode cabang | **Bukan** di Setting → Penomoran. Terbit otomatis saat redeem BRANCH → slot Master Cabang |
| 63 | Setting Penomoran | Tetap: (1) kode tengah kontrak; (2) prefix rekening (opsional/boleh kosong). Preview harus menampilkan slot `{KODE_CABANG}` |

---

## 6. Keputusan terkunci — user ↔ cabang

| No | Topik | Keputusan |
| --- | --- | --- |
| 70 | Binding | **1 user = tepat 1 home cabang** (wajib saat create user) |
| 71 | UI create/edit user | Dropdown cabang — untuk assign baru: **hanya unit AKTIF** yang sudah ber-nama |
| 72 | SA reassign | SA **boleh memindahkan** user ke cabang **aktif** lain setelah create |
| 73 | Migrasi | Semua user existing + seed SA/`admin` → home cabang **`001`** |
| 74 | Absensi vs home | Home cabang = identitas organisasi user. **Absen tidak terbatas** hanya di home (lihat §7); titik cabang **nonaktif** tidak menerima absen |
| 75 | Transaksi vs home | Home cabang dipakai sebagai konteks user; **aturan jurnal lintas cabang / RAK = ditunda** (bahas terpisah) |
| 76 | Login | Jika home cabang user **NONAKTIF** → **login ditolak** |

---

## 7. Keputusan terkunci — Master Kehadiran & Absensi (multi-titik)

Mengganti asumsi EDGE MVP “1 kantor” untuk Kehadiran.

| No | Topik | Keputusan |
| --- | --- | --- |
| 80 | Menu | **Master → Master Operasional → Kehadiran** |
| 81 | Per cabang | Setiap unit aktif punya setting sendiri: **jam kerja** + **lat/lng** (Leaflet) + **radius** |
| 82 | Default | Jam **08:00–17:00**; radius **100 m** (editable per cabang) |
| 83 | UI | Dropdown cabang → isi/edit titik + jam + radius untuk unit itu |
| 84 | Push ke Edge | Push **semua** titik Kehadiran aktif (bukan hanya home user) |
| 85 | Validasi absen | GPS dalam radius **salah satu** titik Kehadiran → absen **diterima** (contoh: user Cab2 boleh absen di Pusat) |
| 86 | Catat lokasi absen | Wajib simpan **cabang titik yang match** (bukan hanya home user) + meta lat/lng audit |
| 87 | Jam kepatuhan (warna OK/bermasalah) | Bandingkan ke **jam kerja titik tempat absen** (bukan jam home cabang) |
| 88 | Overlap 2+ radius | Ambil **titik terdekat**; jika jarak sama → **kode cabang lebih kecil** |
| 89 | Tanggal sistem / hari | Tetap 1 CORE, kalender WIB — tidak per cabang |

---

## 8. Keputusan terkunci — Denah Lokasi × multi-titik Kehadiran

| No | Topik | Keputusan |
| --- | --- | --- |
| 90 | Destination B | Lat/lng alamat di Denah (slot Nasabah / tambahan) — tidak berubah |
| 91 | Origin A | **Bukan** 1 kantor hardcoded. Pilih titik Kehadiran **terdekat** ke destination B (haversine) — hanya cabang **AKTIF** yang punya koordinat |
| 92 | Tie-break | Jika jarak sama → **kode cabang lebih kecil** |
| 93 | Generate Map | Tetap di Core: Routes API (polyline; gagal → garis lurus) + Maps Static PNG |
| 94 | Tanpa titik | Jika belum ada satupun Kehadiran ber-koordinat → Generate Map ditolak (pesan isi Master Kehadiran) |
| 95 | Beda dari absensi | Absensi = boleh di **titik mana pun dalam radius**; Denah Origin = **selalu nearest ke tujuan** (bukan home user) |

---

## 9. Inventaris dampak — full Xentrix CORE

Runtime hari ini = **single-office** (`organization_units` sudah di-drop di V31). Di bawah = apa yang harus disesuaikan saat cabang hidup.

**Legenda prioritas:** **Must** = fondasi / benar-salah data · **EDGE** = bersama modul Edge · **Later** = bisa menyusul · **Deferred** = sengaja ditunda (jurnal transaksi/RAK detail).

### 9.1 Master data & settings

| Area | Sekarang | Penyesuaian cabang | Prioritas | Status spek |
| --- | --- | --- | --- | --- |
| Master Operasional → Cabang | Tidak ada (menu pusat redirect) | List unit; nama; aktif/nonaktif; kunci nama setelah jurnal | Must | §1 v0.4 terkunci |
| Lisensi BRANCH | Blueprint; UI tab belum | **Murni redeem** → +1 slot Master Cabang (kode auto, NONAKTIF) | Must | §0 v0.4 terkunci |
| COA | Global, tanpa RAK/unit | Leaf per cabang; flag RAK + dropdown | Must | §2–§3 terkunci; teknik gandakan **open** |
| Master Transaksi (Titipan / Non Tunai) | Singleton global | Mapping leaf per cabang | Must | Implied §2; resolve teknis open |
| Kas Teller / Kas Kasanah | Per-user → leaf global | Leaf harus cabang-aware | Must | Open implikasi |
| Master Kredit (produk/biaya/PPKA COA) | Global | Resolve ke leaf cabang kontrak | Must | Open mapping |
| Master Pembukuan Inventaris/BDD | Global | Leaf per cabang bila COA digandakan | Later/Must | Open |
| Hari Libur | Global | Tetap global (default) | Later | Default stay global |
| **Kehadiran** | Belum di kode; EDGE = 1 kantor | **Per cabang** jam+lat/lng+radius | EDGE/Must | §7 terkunci |
| Branding / kolom laporan prefs | Company | Tetap company-wide | Later | — |
| Gate COA / RAK | “COA Belum diatur” | + gate RAK lengkap → blok trx & EOD | Must | §3.1 terkunci |

### 9.2 User / auth / menu / limit

| Area | Sekarang | Penyesuaian | Prioritas | Status spek |
| --- | --- | --- | --- | --- |
| `users` | Tanpa home branch | Kolom home cabang wajib; migrasi `001` | Must | §6 terkunci |
| SA pindah cabang | Edit user ada | Boleh reassign home cabang | Must | §6 terkunci |
| Isolasi data (lihat lintas?) | Semua lihat semua | Policy belum dikunci | Must sebelum isolasi | **Open** |
| Menu / Lisensi tab | Tanpa BRANCH UI | Setting Lisensi CORE\|EDGE\|BRANCH | Must | §0 terkunci |
| Limit / hak otorisasi | Per user, company queue | Scope kandidat same-branch? | Later | Open |
| Push user ke Edge | Belum | Sertakan `home_branch` + titik kehadiran all | EDGE | §6–§7 |

### 9.3 Nasabah / kredit / dropping / agunan

| Area | Sekarang | Penyesuaian | Prioritas | Status spek |
| --- | --- | --- | --- | --- |
| Debitur/CIF | Seq global | CIF company vs per cabang? | Policy Must | **Open** |
| `loan_contracts` | Tanpa `cabang_id` | Cabang kontrak (untuk nomor + COA) | Must | Implied §5 |
| Dropping / Setuju | Penomoran + jurnal global | Nomor ber-kode cabang; COA cabang; gate RAK | Must | Nomor §5; jurnal **Deferred** |
| Agunan | Via kontrak | Ikut cabang kontrak; filter laporan | Must (filter) | Implied |
| Otorisasi dropping | Queue company | Scope cabang? | Open | Open |

### 9.4 Teller & transaksi

| Area | Sekarang | Penyesuaian | Prioritas | Status spek |
| --- | --- | --- | --- | --- |
| Setoran / penarikan / pendapatan / biaya | Titipan + kas global | Resolve leaf cabang; gate RAK | Must (fondasi) | Gate §3; **jurnal detail Deferred** |
| Pemindahbukuan | Same COA titipan | Lintas cabang → 4 baris + RAK (contoh §3.2) | Must saat engine | **Deferred** |
| Reversal / pelunasan / manual debet | Lookup norek global | Scope + COA cabang | Must (scope) | **Deferred** jurnal |
| Kas Kasanah / ledger lokal | Leaf user | Cabang-aware | Must | Open / Deferred |
| Absen user lintas kantor | — | Boleh; transaksi lintas → nanti RAK | — | §7 + Deferred trx |

### 9.5 COA / jurnal / neraca / laporan keuangan

| Area | Sekarang | Penyesuaian | Prioritas | Status spek |
| --- | --- | --- | --- | --- |
| Journal / GL balances | Tanpa dimensi cabang | Via leaf-per-cabang **atau** dimensi unit | Must (model) | Teknik **open** |
| Neraca | Agregat semua | Filter cabang \| konsolidasi; RAK no-minus; hide own; eliminasi | Must | §4 terkunci |
| Laba rugi / buku besar / jurnal | Company-wide | Filter cabang \| konsolidasi | Must | Implied; detail open |
| Closing L/R EOD | Global | Per cabang vs konsolidasi? | Must policy | **Open** |

### 9.6 Penomoran

| Area | Sekarang | Penyesuaian | Prioritas | Status spek |
| --- | --- | --- | --- | --- |
| Kontrak / rekening | Tanpa `{KODE_CABANG}` | Pola §5; pusat tetap `001` | Must | §5 terkunci |
| Prefix kosong | Constraint digit-only | Izinkan kosong | Must | §5; gap vs kode sekarang |
| Sequence | Global | Default usulan per cabang | Must | Arah §5; **open** tegas |
| Backfill | Nomor lama | Migrasi → sisipkan `001` | Must | Open detail migrasi |
| UI Penomoran | Preview tanpa cabang | Preview slot `{KODE_CABANG}` | Must | §5 |

### 9.7 EOD / PPKA / amor / auto debet

| Area | Sekarang | Penyesuaian | Prioritas | Status spek |
| --- | --- | --- | --- | --- |
| Tanggal sistem | 1 singleton | Tetap **satu** untuk semua cabang | Keep | — |
| Pipeline EOD | Semua kontrak | Gate RAK; posting COA cabang kontrak | Must | Gate §3; posting Deferred |
| Auto debet / amor / PPKA | COA global | Resolve leaf cabang | Must | Deferred detail |
| Neraca akhir EOD | `requireBalanced` | + RAK gate / konsolidasi | Must | §3–§4 |

### 9.8 Pelaporan operasional

| Area | Sekarang | Penyesuaian | Prioritas | Status spek |
| --- | --- | --- | --- | --- |
| Neraca | Tanpa filter cabang | §4 | Must | Terkunci |
| LR / BB / Jurnal | Tanpa filter | Filter cabang \| konsolidasi | Must | Open detail UI |
| Nominatif / nasabah / agunan / angsuran / transaksi / inventaris / BDD | Tanpa filter | Filter cabang kontrak (+ opsi konsolidasi) | Later/Must | Open |
| Laporan Kehadiran | Belum di kode | Tampilkan home + **titik absen**; filter cabang | EDGE | §7 |

### 9.9 EDGE surfaces di Core

| Area | Sekarang | Penyesuaian | Prioritas | Status spek |
| --- | --- | --- | --- | --- |
| Master Kehadiran | Belum | Multi-titik per cabang | EDGE | §7 |
| Absensi Edge | 1 radius | Any-office + catat titik match + jam titik | EDGE | §7 |
| Denah Lokasi | Belum di App; Origin 1 kantor | Nearest Kehadiran → B; tie-break kode kecil | EDGE | §8 |
| Push Denah / User / Kehadiran | Belum | Multi points + home_branch | EDGE | §6–§8 |
| 1 CORE ↔ 1 Edge | EDGE §0 | Tetap; multi-cabang lewat Core | Keep | — |

### 9.10 Backup, lisensi, bantuan, lain

| Area | Sekarang | Penyesuaian | Prioritas | Status spek |
| --- | --- | --- | --- | --- |
| Backup/restore | Full instance | Tetap full (cabang ikut dump) | Later | — |
| Factory wipe | Keep users/COA | Jangan hapus master cabang/RAK tak sengaja | Must | Open detail |
| Bantuan catalog | 55 guides | Update penomoran, COA/RAK, kehadiran, lisensi | Later | Open |
| Nonaktif cabang | — | Aturan §1 no.19–19b (bukan syarat RAK=0) | Must | §1 v0.4 terkunci |
| Audit log | Company | Tag `kode_cabang` opsional | Later | Open |

### 9.11 Route FE yang paling sensitif cabang

| Route / area | Sensitif? |
| --- | --- |
| `/setting/users`, `/setting/lisensi` (baru), `/setting/penomoran` | Ya |
| `/master/pembukuan/coa`, `/master/transaksi/*`, `/master/kredit/*` | Ya |
| `/master/operasional/cabang` (baru), `/master/operasional/kehadiran` (baru) | Ya |
| `/pengajuan/denah` (baru) | Ya |
| `/proses/nasabah\|kredit\|dropping\|…` | Ya |
| `/transaksi/*`, `/otorisasi/*` | Ya (trx detail Deferred) |
| `/pelaporan/neraca` (+ LR/BB/jurnal) | Ya |
| `/pelaporan/*` operasional | Ya (filter) |
| `/pelaporan/kehadiran` (baru) | Ya |
| `/eod` | Ya (gate RAK) |
| `/backup/*`, branding | Lemah (company) |

### 9.12 Package BE yang paling sensitif

`license`, **baru** `cabang`/`organization`, `penomoran`, `master.coa`, `master.transaksi`, `master.kredit`, `master.parameter` (kehadiran), `access`/`auth` (home branch), `loan`, `debitur`, `transaksi.*`, `accounting`, `laporan.*`, `eod.*`, `otorisasi.*`, `pembukuan.*`, plus modul EDGE (denah/kehadiran/sync) yang belum ada di repo.

---

## 10. Open (belum dikunci)

**Masih perlu keputusan sebelum coding isolasi / COA model:**

- Isolasi data: user boleh **lihat** lintas cabang atau ketat home saja? (absen lintas sudah boleh; transaksi detail ditunda)
- Teknik COA: gandakan leaf fisik vs dimensi `organization_unit_id`
- Sequence rekening/kontrak: tegas **per cabang** vs global
- CIF/nasabah: company-wide vs per cabang
- Closing laba/rugi EOD: per cabang vs hanya konsolidasi
- Pesan UI exact string (BRANCH invalid / RAK belum lengkap / Kehadiran kosong / cabang nonaktif)
- Interaksi cabang × multi-Edge (default tetap 1 Edge)
- Detail migrasi nomor rekening/kontrak lama → sisip `001`

**Ditunda sengaja (sesi berikutnya):**

- Engine jurnal lengkap semua transaksi + RAK (user akan ajar aturan bisnis)
- Matching ketat “user cabang vs rekening cabang” di teller

---

## 11. Urutan kerja disarankan (setelah EDGE)

1. Lisensi BRANCH (redeem murni) + **Master Operasional → Cabang** + seed `001` (nama/aktif/nonaktif §1)
2. `users.home_branch` + migrasi `001` + UI create/edit/reassign + tolak login jika cabang nonaktif
3. Penomoran format baru + preview + (backfill)
4. COA bind cabang + RAK + gate (+ kunci rename cabang setelah jurnal)
5. Master Kehadiran per cabang + push all points + absensi any-office (skip titik nonaktif)
6. Denah Origin = nearest (+ tie-break; skip cabang nonaktif / tanpa koordinat)
7. Neraca filter / eliminasi RAK
8. Mapping COA master transaksi/kredit/EOD + filter laporan
9. **Nanti:** sesi transaksi + jurnal RAK detail

---

## 12. Ringkas pointer ke CORE / EDGE

| Dokumen | Dampak |
| --- | --- |
| CORE §0 no.22 / 22a / 22b | Penomoran §5 |
| CORE §0 no.36 | COA/RAK/user/kehadiran multi-cabang |
| EDGE §2 Kehadiran / Absensi | Override “1 kantor MVP” → §7 dokumen ini |
| EDGE §3 Denah Origin A | Override “1 Origin” → §8 dokumen ini |

---

## 100. Riwayat versi

| Ver | Tanggal | Ringkas |
| --- | --- | --- |
| 0.1 | 2026-11-17 | Stub: kunci lisensi tambah cabang sekali pakai + lokasi di CORE |
| 0.2 | 2026-11-17 | Kunci domain: kode cabang auto `001+`; COA per cabang; RAK leaf+dropdown+pasangan 1xxxxx/2xxxxx; gate RAK → blok transaksi & EOD; neraca no-minus + filter cabang/konsolidasi + eliminasi; rekening `{CAB}{PREFIX}{YYYYY}`; kontrak `XXXX/KODE/CAB/YYYY`; prefix boleh kosong & sama semua cabang |
| 0.3 | 2026-11-18 | User home cabang (1:1, SA reassign, migrasi `001`); Kehadiran per cabang (jam+lat/lng+radius); absen any-office + catat titik match + jam dari titik absen; overlap → nearest / kode kecil; Denah Origin = nearest Kehadiran (tie-break kode kecil); push semua titik ke Edge; inventaris dampak full CORE (§9); transaksi/jurnal RAK detail **ditunda** |
| 0.4 | 2026-11-18 | Pisah concern: Lisensi BRANCH **murni redeem**; **Master Operasional → Cabang** untuk nama/aktif/nonaktif; redeem → +slot kode auto NONAKTIF nama kosong; aktif hanya jika ber-nama; rename boleh sampai ada jurnal lalu terkunci; nonaktif blok jurnal+absen; aktifkan lagi boleh; `001` tidak boleh nonaktif; user home di cabang nonaktif → login ditolak; kontrak existing read-only |
