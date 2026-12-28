# Blueprint — Cabang (Xentrix CORE)

> **Status:** Domain **v0.23** — §13–§18 + **§19.0–§19.12** (pixel + **Laporan Collector** TERBATAS); sync Kehadiran/Absensi Edge × §7 di companion EDGE; Manual Debet = **wipe** (CORE); coding **setelah** EDGE  
> **Tanggal:** 20 November 2026  
> **Induk:** Fitur cabang hidup **di dalam Xentrix CORE** — **bukan** produk/SKU terpisah (“Xentrix BRANCH” tidak dipakai)  
> **Companion:** `BLUEPRINT-CORE-XENTRIX.md` · `BLUEPRINT-EDGE-XENTRIX.md` · `BLUEPRINT-HQ-XENTRIX.md` · `BLUEPRINT-PERSEDIAAN-XENTRIX.md` (Persediaan — ML TERBATAS `PERSEDIAAN`)  
> **Playbook coding:** `PLAYBOOK-IMPLEMENTASI-XENTRIX.md` (Section 10–16 setelah EDGE; naming `MASTER_TRANSAKSI` / `OTOR_TRANSAKSI`)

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
| 17 | Rename (nama) | **Boleh** selama cabang itu **belum pernah punya jurnal** bertag **`kode_cabang`** tersebut |
| 18 | Kunci nama | Setelah **pernah ada ≥1 baris jurnal** dengan tag `kode_cabang` itu → **nama tidak bisa diganti** lagi |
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

## 2. Keputusan terkunci — COA + tag `kode_cabang` (v0.5)

| No | Topik | Keputusan |
| --- | --- | --- |
| 20 | Model COA | **Satu pohon COA** untuk seluruh perusahaan (L1–L5 seperti CORE). Leaf operasional **tidak** digandakan per cabang dan **tidak** bertanda “leaf pusat / leaf cabang” di master |
| 21 | Saldo per cabang | Setiap **baris jurnal** (dan saldo GL yang diturunkan) wajib bertag **`kode_cabang`** (`001`, `002`, …). Neraca/filter cabang = **slice** jurnal by tag itu; konsolidasi = Σ semua + eliminasi RAK (§4) |
| 21a | Contoh isi | Satu leaf **Titipan Nasabah**. Trx hanya di pusat → jurnal tag `001`. Trx lintas pusat↔cabang 1 → jurnal di tag `001` **dan** `002`, dengan **RAK** sebagai jembatan |
| 22 | Struktur kode | Tetap **6 digit** di leaf. Hierarki level 1–5 CORE **tidak berubah**. Unik kode tetap di level pohon (bukan per cabang) |
| 23 | Seed / instalasi | Pohon COA dibuat sekali (seperti sekarang). Instalasi awal operasional = pusat `001` |
| 23a | Cabang baru aktif | Wajib lengkapi **pasangan RAK saja** (aktiva 1xxxxx + passiva 2xxxxx, MECE §3) + lolos gate §3.1. **Tidak** clone / gandakan tree |
| 24 | Master Transaksi | Menu runtime = **`MASTER_TRANSAKSI`** (nama lama “Master Teller” di CORE §12.14 = **usang**). Dropdown leaf = **semua leaf** pohon tunggal. Isi: Titipan Nasabah (**global**); Kas Teller (**per user**); Kas Kasanah = **satu leaf Khasanah tercentang**; 3 induk Non Tunai (**global**). Kas Teller per kantor = setup SA (boleh leaf berbeda per teller) — **bukan** filter otomatis “leaf milik home cabang user” |
| 25 | Master Kredit / mapping lain | Tetap pilih leaf dari pohon tunggal; konteks `kode_cabang` posting ditentukan saat transaksi (kontrak / home / aturan menu — dibahas per menu §13) |
| 26 | Bukan opsi | Gandakan pohon per cabang; tag UUID `organization_unit_id` sebagai kunci spek (pakai **`kode_cabang`** saja) |

> **Revisi v0.2–v0.4:** contoh “Titipan Nasabah Pusat / Cab1” sebagai leaf terpisah **dibatalkan**. Perilaku bisnis tetap: saldo & laporan **per cabang** lewat tag jurnal.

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

### 3.2 Contoh jurnal lintas cabang (PB titipan) — pola; detail per menu di §13

PB saldo titipan dari rekening **cabang 1** (`002`) ke rekening **cabang 2** (`003`) — **satu** leaf Titipan, beda tag:

| Akun (leaf) | Dr | Cr | Tag `kode_cabang` |
| --- | ---: | ---: | --- |
| Titipan nasabah | ✓ | | `002` |
| RAK Cab 2 (leaf RAK unit `003`, 2xxxxx) | | ✓ | `002` |
| RAK Cab 1 (leaf RAK unit `002`, 1xxxxx) | ✓ | | `003` |
| Titipan nasabah | | ✓ | `003` |

(Posisi RAK aktiva vs passiva pada tampilan neraca mengikuti §4 — saldo RAK tidak ditampilkan negatif.)

> **Antrian spek:** resolve tiap menu transaksi → jurnal + kapan RAK ikut = **§13** (satu per satu). Coding runtime tetap setelah EDGE.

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

Pada **konsolidasi**, semua leaf RAK aktiva dan semua leaf RAK passiva **saling eliminasi** sebagai dua keranjang (bukan per nama unit), karena jurnal lintas memakai RAK **lawan**:

```text
Contoh:
  Σ 1xxxxx RAK = 500.001
  Σ 2xxxxx RAK = 500.000
→ ambil yang lebih kecil (500.000), kurangi ke **kedua** sisi
→ sisa tampil: 1  |  0
→ ideal operasional: 0 | 0
```

> **Target sehat konsolidasi:** setelah eliminasi semua pasangan RAK, kontribusi RAK ke neraca konsolidasi = **0 / 0**. Selisih 1 (seperti contoh) = anomali/pembulatan yang harus terlihat & ditelusuri.

---

## 5. Keputusan terkunci — penomoran

Mengganti / memperluas CORE §0 no.22–22b **saat multi-cabang aktif**. Pusat `001` tetap memakai pola yang sama (bukan format lama tanpa kode cabang).

### 5.1 Nomor rekening kredit

| No | Topik | Keputusan |
| --- | --- | --- |
| 50 | Pola | **`{KODE_CABANG}{PREFIX}{YYYYY}`** |
| 51 | `KODE_CABANG` | 3 digit otomatis (`001`, `002`, …) — dari **cabang kontrak** saat rekening digenerate (Dropping Setuju) |
| 52 | `PREFIX` | Dari **Setting → Penomoran**; **boleh kosong**; **sama untuk semua cabang** |
| 53 | `YYYYY` | Sequence **5 digit** — **global satu perusahaan** (bukan per cabang). Counter `+1` lintas semua unit supaya tidak ada dua cabang dengan `YYYYY` sama (hindari salah input karena beda prefix cabang saja) |
| 54 | Bukan opsi | Prefix **tidak** beda per cabang. Yang membedakan kantor = **kode cabang** saja |
| 55 | Contoh | Cab `002`, prefix `01`, seq global `17` → `0020100017`. Prefix kosong → `00200017`. Cab `001` sebelumnya bisa sudah memakai seq `16` → `001…00016` |

### 5.2 Nomor kontrak (akad)

| No | Topik | Keputusan |
| --- | --- | --- |
| 56 | Pola | **`XXXX/{KODE}/{KODE_CABANG}/YYYY`** (bukan `KRD001` digabung di tengah) |
| 57 | `XXXX` | Sequence 4 digit — **global** per tahun kalender (sama alasan anti-duplikat dengan `YYYYY`) |
| 58 | `{KODE}` | Kode tengah dari Setting → Penomoran (seed `KRD`) — **satu** untuk semua cabang |
| 59 | `{KODE_CABANG}` | 3 digit **cabang kontrak** (`001` pusat, …) |
| 60 | `YYYY` | Tahun kalender server saat Setuju |
| 61 | Contoh | `0001/KRD/001/2026` (pusat); `0012/KRD/002/2026` (cabang 2) |

> **Dengan atau tanpa cabang tambahan:** format selalu memuat kode cabang. Hanya pusat → tetap **`001`**.

### 5.3 Di mana diatur

| No | Topik | Keputusan |
| --- | --- | --- |
| 62 | Kode cabang | **Bukan** di Setting → Penomoran. Terbit otomatis saat redeem BRANCH → slot Master Cabang |
| 63 | Setting Penomoran | Tetap: (1) kode tengah kontrak; (2) prefix rekening (opsional/boleh kosong). Preview harus menampilkan slot `{KODE_CABANG}` |
| 64 | Nomor existing (arah) | Saat multi-cabang hidup: nomor rekening/kontrak lama diarahkan ke **`001`** (sisip/set). **Prosedur migrasi sistem** detail = sesi terpisah (bukan spek Cabang) |
| 65 | Saat generate | Nomor akad + norek terbit **saat Setuju Dropping**, bersama pengikatan cabang kontrak (§13.8) |

---

## 6. Keputusan terkunci — user ↔ cabang

| No | Topik | Keputusan |
| --- | --- | --- |
| 70 | Binding | **1 user = tepat 1 home cabang** (wajib saat create user) |
| 71 | UI create/edit user | Dropdown cabang — untuk assign baru: **hanya unit AKTIF** yang sudah ber-nama |
| 72 | SA reassign | SA **boleh memindahkan** user ke cabang **aktif** lain setelah create |
| 73 | Migrasi | Semua user existing + seed SA/`admin` → home cabang **`001`** |
| 74 | Absensi vs home | Home cabang = identitas organisasi user. **Absen tidak terbatas** hanya di home (lihat §7); titik cabang **nonaktif** tidak menerima absen |
| 75 | Transaksi vs home | Home cabang = konteks pengaju untuk **hak/limit otor** (§14) dan sumber **cabang kontrak** Dropping (§13.8). Aturan tag jurnal per menu = §13 |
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

**Legenda prioritas:** **Must** = fondasi / benar-salah data · **EDGE** = bersama modul Edge · **Later** = bisa menyusul · **§13** = resolve transaksi→jurnal per menu (spek aktif).

### 9.1 Master data & settings

| Area | Sekarang | Penyesuaian cabang | Prioritas | Status spek |
| --- | --- | --- | --- | --- |
| Master Operasional → Cabang | Tidak ada (menu pusat redirect) | List unit; nama; aktif/nonaktif; kunci nama setelah jurnal | Must | §1 v0.4 terkunci |
| Lisensi BRANCH | Blueprint; UI tab belum | **Murni redeem** → +1 slot Master Cabang (kode auto, NONAKTIF) | Must | §0 v0.4 terkunci |
| COA | Global, tanpa RAK/unit | **Satu pohon**; flag RAK + dropdown unit; jurnal tag `kode_cabang` | Must | §2–§3 **v0.5 terkunci** |
| Master Transaksi (Titipan / Non Tunai) | Singleton global | Mapping leaf (pohon tunggal); tag cabang saat posting | Must | Resolve per menu §13 |
| Kas Teller / Kas Kasanah | Per-user → leaf global | Kas Teller per user; Kas Kasanah = satu leaf Khasanah tercentang; tag `kode_cabang` di jurnal | Must | §2 no.24; **§13.10** |
| Master Kredit (produk/biaya/PPKA COA) | Global | Leaf dari pohon tunggal; tag dari cabang kontrak | Must | §13.8 + **§13.9**; EOD menyusul |
| Master Pembukuan Inventaris/BDD | Global | Leaf pohon tunggal + tag cabang | Later/Must | Ikuti §2 |
| Hari Libur | Global | Tetap global (default) | Later | Default stay global |
| **Kehadiran** | Belum di kode; EDGE = 1 kantor | **Per cabang** jam+lat/lng+radius | EDGE/Must | §7 terkunci |
| Branding / kolom laporan prefs | Company | Tetap company-wide | Later | — |
| Gate COA / RAK | “COA Belum diatur” | + gate RAK lengkap → blok trx & EOD | Must | §3.1 terkunci |

### 9.2 User / auth / menu / limit

| Area | Sekarang | Penyesuaian | Prioritas | Status spek |
| --- | --- | --- | --- | --- |
| `users` | Tanpa home branch | Kolom home cabang wajib; migrasi `001` | Must | §6 terkunci |
| SA pindah cabang | Edit user ada | Boleh reassign home cabang | Must | §6 terkunci |
| Isolasi data (lihat lintas?) | Semua lihat semua | Scope **Master Laporan** + filter UI (§17); CIF list = semua | Must | **§16–§17 terkunci** |
| Menu / Lisensi tab | Tanpa BRANCH UI | Setting Lisensi CORE\|EDGE\|BRANCH | Must | §0 terkunci |
| Limit / hak otorisasi | Per user, tanpa cabang | Dimensi `kode_cabang` + UI `000` fast-input; cek runtime per cabang home pengaju | Must | **§14 v0.11 terkunci** |
| Push user ke Edge | Belum | Sertakan `home_branch` + titik kehadiran all | EDGE | §6–§7 |

### 9.3 Nasabah / kredit / dropping / agunan

| Area | Sekarang | Penyesuaian | Prioritas | Status spek |
| --- | --- | --- | --- | --- |
| Debitur/CIF | Seq global | Company-wide; list semua user; tambah/edit bebas; kredit-related = home | Policy Must | **§16 terkunci** |
| `loan_contracts` | Tanpa cabang kontrak | Simpan `kode_cabang` kontrak = home pengaju saat Setuju | Must | **§13.8** + §5 |
| Dropping / Setuju | Penomoran + jurnal global | Nomor §5; semua jurnal tag cabang kontrak; gate RAK | Must | **§13.8 terkunci** |
| Agunan | Via kontrak | View/proses TERBATAS scope ML; mutasi = home kontrak | Must | **§17** (+ §13.8) |
| Otorisasi dropping | Queue company | Kandidat = hak `DROPPING_KREDIT` di **home pengaju** | Must | **§14** |

### 9.4 Teller & transaksi

| Area | Sekarang | Penyesuaian | Prioritas | Status spek |
| --- | --- | --- | --- | --- |
| Setoran / penarikan / pendapatan / biaya | Titipan + kas global | Leaf mapping + tag `kode_cabang`; gate RAK | Must (fondasi) | Gate §3; resolve → **§13** |
| Pemindahbukuan | Same COA titipan | Lintas cabang → pola §3.2 + tag | Must | Resolve → **§13** |
| Reversal / pelunasan / manual debet | Lookup norek global | Tag dari konteks trx/kontrak | Must | §13.7 / **§13.9**; Manual Debet **wipe** (CORE) |
| Kas Kasanah / ledger lokal | Leaf user | Kas Kasanah = leaf Khasanah tercentang; Ledger Lokal hide/tolak leaf itu; tag home/konteks | Must | **§13.10** + §13.6 |
| Absen user lintas kantor | — | Absen boleh (§7); trx vs RAK per menu | — | §7 + §13 |

### 9.5 COA / jurnal / neraca / laporan keuangan

| Area | Sekarang | Penyesuaian | Prioritas | Status spek |
| --- | --- | --- | --- | --- |
| Journal / GL balances | Tanpa dimensi cabang | Tag **`kode_cabang`** per baris jurnal | Must (model) | §2 **v0.5 terkunci** |
| Neraca | Agregat semua | Filter cabang \| konsolidasi; RAK no-minus; hide own; eliminasi | Must | §4 terkunci |
| Laba rugi / buku besar / jurnal | Company-wide | Filter cabang \| konsolidasi | Must | Implied; detail open |
| Closing L/R EOD | Global (modal efektif + pour SOD 1 Jan) | **Tanpa** closing harian baru; cek neraca **per cabang + konsolidasi**; pour SOD 1 Jan **per tag** | Must | **§13.12** |

### 9.6 Penomoran

| Area | Sekarang | Penyesuaian | Prioritas | Status spek |
| --- | --- | --- | --- | --- |
| Kontrak / rekening | Tanpa `{KODE_CABANG}` | Pola §5; pusat tetap `001` | Must | §5 **v0.11** terkunci |
| Prefix kosong | Constraint digit-only | Izinkan kosong | Must | §5; gap vs kode sekarang |
| Sequence `XXXX` / `YYYYY` | Global (runtime) | **Tetap global** lintas cabang (terkunci) | Must | §5 no.53/57 **v0.11** |
| Backfill | Nomor lama | Arah Cabang: set/sisip **`001`** dulu | Must | Detail prosedur = sesi **migrasi sistem** (luar spek Cabang) |
| UI Penomoran | Preview tanpa cabang | Preview slot `{KODE_CABANG}` | Must | §5 |

### 9.7 EOD / PPKA / amor / auto debet

| Area | Sekarang | Penyesuaian | Prioritas | Status spek |
| --- | --- | --- | --- | --- |
| Tanggal sistem | 1 singleton | Tetap **satu** untuk semua cabang | Keep | — |
| Pipeline EOD | Semua kontrak | Gate RAK/COA → Gate A tag → pipeline → neraca B/C | Must | **§13.12** + Gate §3 |
| Auto debet / amor / PPKA | COA global | Leaf pohon tunggal + tag (kontrak / home pengaju) | Must | **§13.12** |
| Neraca akhir EOD | `requireBalanced` global | Per cabang + konsolidasi (+ eliminasi RAK) | Must | **§13.12** + §4 |

### 9.8 Pelaporan operasional

| Area | Sekarang | Penyesuaian | Prioritas | Status spek |
| --- | --- | --- | --- | --- |
| Neraca | Tanpa filter cabang | §4 + scope ML + §18 + **pixel §19.2** | Must | **§17–§19.2** |
| Laba Rugi | Tanpa filter | §18 + **pixel §19.3** | Must | **§17–§19.3** |
| Buku Besar | Tanpa filter | §18 + **pixel §19.4** | Must | **§17–§19.4** |
| Jurnal | Tanpa filter | §18 + **pixel §19.1** | Must | **§17–§19.1** |
| Inventaris / BDD | Tanpa filter | TERBATAS ML + §18 + **pixel §19.5–§19.6** (dimensi home pembuat) | Must | **§17–§19.6** |
| Rincian ABA | Tanpa filter cabang | Scope ML + **§19.7** (cap home; non-home view-only) | Must | **§17.5 / §19.7** |
| Nominatif / agunan / angsuran / transaksi | Tanpa filter | TERBATAS ML + §18 + **pixel §19.8** | Must | **§17–§19.8** |
| List Kredit / Dropping / Agunan proses | Tanpa filter | Scope ML + §18 + **pixel §19.9** (mutasi home) | Must | **§17.5 / §19.9** |
| Laporan nasabah | Tanpa filter | **BEBAS** — semua CIF (§16–§17) | Must | **§17** (tanpa kontrol cabang) |
| Laporan Kehadiran | Belum di kode CORE | TERBATAS ML `KEHADIRAN`; titik absen; **pixel §19.10** (lapisan Cabang saja) | Must | **§17 / §19.10** (absensi Edge di luar) |
| **Laporan Collector** | EDGE §4.6 tanpa filter cabang | TERBATAS ML `LAPORAN_COLLECTOR`; dimensi **cabang kontrak**; **pixel §19.12**; Edge pool tetap company-wide | Must | **§17 / §19.12** |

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
| `/master/operasional/cabang` (baru), `/master/operasional/kehadiran` (baru), `/master/laporan` (baru) | Ya |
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

**Policy / spek masih open:**

- Pesan UI exact string (BRANCH invalid / RAK belum lengkap / Kehadiran kosong / cabang nonaktif) — selain Gate A §13.12 + pesan scope kosong §18
- Interaksi cabang × multi-Edge (default tetap 1 Edge)
- Prosedur **migrasi sistem** nomor lama (di luar spek Cabang; arah Cabang = set/`001` dulu)
- Tool/prosedur **perbaikan tag jurnal kosong** (detektor = Gate A; UI fix menyusul)
- Inventaris sisa **Pengaturan / Master / Admin Kredit** — lihat **§15**
- Pixel list opsional sisa: Jadwal Angsuran / Pelunasan (bila perlu filter Cabang) — pola §19.0

**Tertutup v0.5:** teknik COA (satu pohon + tag `kode_cabang`; bukan gandakan leaf).  
**Tertutup v0.11:** seq `XXXX`/`YYYYY` **global**; Dropping §13.8; Hak/Limit otor × cabang §14.  
**Tertutup v0.12:** Pelunasan dipercepat §13.9 (tag cabang kontrak; tanpa RAK; tidak bisa reverse).  
**Tertutup v0.13:** Kas Kasanah §13.10 (satu leaf Khasanah; tag home teller; tanpa RAK; saldo UI/gate = slice home teller).  
**Tertutup v0.14:** EOD closeout lunas alami §13.11 + policy `PAID_OFF` titipan (uang masuk tolak / uang keluar boleh); **Manual Debet di-wipe** (lihat CORE) — tidak spek Cabang menu itu.  
**Tertutup v0.15:** **§13.12** tag EOD + Gate A (null tag di mana pun) → B (neraca per cabang) → C (konsolidasi); SOD pour per tag; header SISTEM; trx tidak diblok karena tag kosong.  
**Tertutup v0.16:** **§16 CIF** (company-wide) + **§17 Master Laporan** (scope + filter operasional/laporan TERBATAS).  
**Tertutup v0.17:** **§18** kerangka filter UI (satu-atau-semua; URL sync).  
**Tertutup v0.18:** **§19.1** pixel Laporan Jurnal.  
**Tertutup v0.19:** **§19.2–§19.4** pixel Neraca (+ detail), Laba Rugi (+ detail), Buku Besar.  
**Tertutup v0.20:** **§18** revisi label mode semua = **`000`** (UI/URL/export/filename); kontrol **selalu tampil**; **§19.0** pola bersama operasional (+ sync §19.1–§19.4 ke `000`).  
**Tertutup v0.21:** **§19.5–§19.6** pixel Inventaris + BDD; **§17.3** dimensi home pembuat; **§17.5** + **§19.7** Rincian ABA.  
**Tertutup v0.22:** **§19.8–§19.10** batch pixel Nominatif/Angsuran/Agunan/Transaksi + list Kredit/Dropping/Agunan + Kehadiran CORE; draft kredit = home pembuat; Collection = permukaan Laporan Angsuran.  
**Tertutup v0.23:** **§19.12** Laporan Collector TERBATAS (dimensi cabang kontrak; multi-kontrak = row di tiap `00X`); sync Kehadiran/Absensi Edge × §7 di **EDGE v0.19** (§2.14).

**Antrian spek aktif:** sisa open §10 (pesan UI / migrasi nomor / tool tag / multi-Edge / §15 residual / pixel Jadwal·Pelunasan bila perlu). Coding runtime Cabang tetap setelah EDGE. **HQ v0.3** terkunci (lisensi + package zip).

---

## 11. Urutan kerja disarankan (setelah EDGE)

1. Lisensi BRANCH (redeem murni) + **Master Operasional → Cabang** + seed `001` (nama/aktif/nonaktif §1)
2. `users.home_branch` + migrasi `001` + UI create/edit/reassign + tolak login jika cabang nonaktif
3. Penomoran format baru + preview + seq global + backfill arah `001` (prosedur migrasi sistem = sesi lain)
4. COA satu pohon + RAK leaf + gate + tag `kode_cabang` di jurnal (+ kunci rename setelah jurnal bertag)
5. Hak + Limit otor × cabang (§14)
6. Master Kehadiran per cabang + push all points + absensi any-office (skip titik nonaktif)
7. Denah Origin = nearest (+ tie-break; skip cabang nonaktif / tanpa koordinat)
8. Resolve transaksi/Dropping per menu (§13) → coding engine sesuai spek terkunci
9. Scope ML + kerangka filter (§16–§18) → coding engine; pixel **§19.0–§19.12** (COA + Inv/BDD/ABA + laporan/list batch + Kehadiran CORE + **Collector**)

---

## 12. Ringkas pointer ke CORE / EDGE

| Dokumen | Dampak |
| --- | --- |
| CORE §0 no.22 / 22a / 22b | Penomoran §5 |
| CORE §0 no.36 | COA satu pohon + tag `kode_cabang` / RAK / user / kehadiran / Dropping / Pelunasan / Kas Kasanah / EOD / CIF / Master Laporan / filter UI `000` / pixel §19 — Cabang **v0.23** (§13–§19.12 + Collector); Manual Debet wipe → CORE |
| CORE §0 no.50–52 | Master COA / **Master Transaksi** / Master Kredit: pohon tunggal; cabang di jurnal bukan di leaf. Nama “Master Teller” di CORE §12.14 = usang vs runtime |
| EDGE §2 Kehadiran / Absensi | Override “1 kantor MVP” → §7 dokumen ini; **payload/staging/import** = EDGE **§2.14** (v0.19) |
| EDGE §3 Denah Origin A | Override “1 Origin” → §8 dokumen ini |
| EDGE Laporan Kehadiran | Absensi lapangan = EDGE. **Pixel filter Cabang CORE** = **§19.10** (dimensi titik absen; ML `KEHADIRAN` sudah TERBATAS) |
| EDGE Laporan Collector | Edge pool **company-wide**. **Pixel filter Cabang CORE** = **§19.12** (dimensi cabang kontrak; ML `LAPORAN_COLLECTOR`) |

---

## 13. Resolve transaksi → jurnal (antrian spek per menu)

> **Status:** v0.23 — §13.1–§13.12 terkunci. CIF/ML/filter UI = **§16–§18** (mode semua = **`000`**). Pixel = **§19.0–§19.12** (+ Collector). Jangan coding runtime Cabang sampai spek terkait terkunci + EDGE selesai.

**Prinsip (sudah terkunci):**

- Leaf dari **satu** pohon; mapping lewat **Master Transaksi** / Master Kredit (bukan pasangan Dr/Cr “Master Teller” lama).
- Setiap jalur posting **wajib mengisi** tag **`kode_cabang`** di baris jurnal. Tag kosong **boleh tersimpan** (jangan gagalkan trx); EOD **Gate A** menolak sampai bersih (§13.12).
- **Siapa yang posting** = header jurnal `created_by_user_id` ( + `authorized_by_user_id` bila otor) — **bukan** diganti/digabung ke tag `kode_cabang`. Jurnal EOD: `created_by` null → tampil **SISTEM**; otor **-**.
- Patokan Setoran/Penarikan: **home cabang user yang posting** × **cabang norek** (kas/bank vs titipan).
- Patokan PB: **cabang norek sumber** × **cabang norek tujuan** saja (home teller **tidak** menambah baris/tag).
- **Dua rezim uang** (Pendapatan/Biaya): (1) **TUNAI/TRANSFER** — sisi kas/bank = **home** poster; (2) **TITIPAN** — tag titipan = **cabang norek** (bebas seperti PB); home hanya di `created_by`.
- Sisi P/L: **satu leaf + dropdown `kode_cabang`** (Cr pendapatan / Dr biaya) — bukan leaf berbeda per cabang.
- Same-office → **2 baris**, tanpa RAK. Lintas → **4 baris** + pasangan RAK **lawan** (bukan RAK sendiri).
- Konvensi RAK lintas: **Debet RAK selalu 1xxxxx**; **Kredit RAK selalu 2xxxxx**. Tiap kantor memakai leaf RAK **cabang lawan**.
- Konvensi RAK Setoran lintas: kantor **kas/bank** = **Cr RAK passiva (2xxxxx) unit norek**; kantor **norek** = **Dr RAK aktiva (1xxxxx) unit home**. Penarikan = kebalikan peran kas↔titipan, tetap Dr 1xxxxx / Cr 2xxxxx, tetap RAK lawan.
- Konvensi RAK PB lintas: unit **sumber** = **Cr RAK passiva (2xxxxx) unit tujuan**; unit **tujuan** = **Dr RAK aktiva (1xxxxx) unit sumber** (pola §3.2).
- Pendapatan/Biaya channel **TITIPAN** = kerangka sama PB (titipan ↔ lawan); beda hanya leaf lawan = Pendapatan/Biaya + dropdown cabang, bukan Titipan kedua.
- Tampilan neraca RAK no-minus / hide-own / eliminasi = §4 (bukan cara simpan jurnal).
- Gate RAK lengkap (§3.1) sebelum trx/EOD yang butuh posting.
- Copy Bantuan (bukan label form panjang) menyusul untuk menjelaskan rezim cabang.
- **Ledger Lokal:** M:M bebas — tiap baris leaf + dropdown cabang; RAK **auto pairwise lawan** (neto>0 Cr passiva lawan; neto<0 Dr aktiva lawan); urutan keluaran = **blok Dr–Cr per cabang** (bukan append RAK di ekor); tidak mengubah saldo titipan norek.
- **Reversal:** mirror penuh jurnal asal (termasuk tag + RAK); UI tetap input kode; cabang **tidak** dipilih ulang. **Pengecualian:** Pelunasan dipercepat **tidak** dapat di-reversal (§13.9).
- **Dropping Setuju:** cabang kontrak = **home pengaju**; semua jurnal aktivasi tag cabang itu; **tanpa RAK**; nomor §5 saat Setuju.
- **Pelunasan dipercepat:** channel TITIPAN; semua jurnal tag **cabang kontrak**; tanpa RAK; perilaku bisnis = runtime; otor §14 home pengaju; **tidak** bisa reverse.
- **Kas Kasanah:** satu leaf Khasanah tercentang untuk semua cabang; kedua sisi kas tag **home teller**; selalu same-home **tanpa RAK**; saldo UI/gate = **slice home teller**; mapping per user dihapus; leaf itu diblok di transaksi lain; otor §14 + limit `KAS_KASANAH`.
- **EOD closeout lunas alami:** setelah auto debet, jika **semua** baris jadwal `PAID` → `PAID_OFF` + `saldo_berjalan=0` + PPKA muntah + Pair 2; **titipan boleh sisa** (§13.11).
- **`PAID_OFF` + titipan:** **tolak semua uang masuk** ke titipan norek itu; **boleh semua uang keluar** (Penarikan, PB sebagai sumber, dll.) (§13.11).
- **Manual Debet:** **wipe** (CORE) — bukan jalur produksi; lunas alami = EOD.
- **Hak/Limit otor:** dimensi per `kode_cabang`; cek runtime = **home pengaju** (§14). `000` konsol = UI fast-input saja.

**Urutan bahas:**

| Urutan | Menu / alur | Status spek |
| --- | --- | --- |
| 1 | **Teller / Transaksi → Setoran** (TUNAI / TRANSFER) | **Terkunci** §13.1 |
| 2 | **Teller / Transaksi → Penarikan** (TUNAI / TRANSFER) | **Terkunci** §13.2 |
| 3 | Transaksi → **Pemindahbukuan** titipan | **Terkunci** §13.3 |
| 4 | Transaksi → **Pendapatan** | **Terkunci** §13.4 |
| 5 | Transaksi → **Biaya** | **Terkunci** §13.5 |
| 6 | Transaksi → **Ledger Lokal** (mutasi ledger) | **Terkunci** §13.6 |
| 7 | Transaksi → **Reversal** | **Terkunci** §13.7 |
| 8 | **Admin Kredit → Dropping → Setuju** (+ PPKA / Pair 1) | **Terkunci** §13.8 |
| 9 | Admin Kredit → **Pelunasan dipercepat** | **Terkunci** §13.9 |
| 10 | Transaksi → **Kas Kasanah** | **Terkunci** §13.10 |
| 11 | EOD — **closeout lunas alami** + policy `PAID_OFF` titipan | **Terkunci** §13.11 |
| 12 | Admin Kredit → **Manual Debet** | **Wipe** (CORE) — tidak spek Cabang |
| 13 | EOD — **tag jurnal + gate A/B/C** (neraca per cabang / konsolidasi) | **Terkunci** §13.12 |
| 14 | CIF/nasabah + **Master Laporan** | **Terkunci** §16–§17 |
| 15 | Kerangka filter UI cabang (`000` / `00X`) | **Terkunci** §18 (v0.20) |
| 16 | Pixel per layar | **§19.0–§19.12 terkunci** (batch laporan/list + Kehadiran CORE + **Collector**); sisa opsional Jadwal/Pelunasan |

**Template isi per menu:** sumber `kode_cabang` tiap baris · leaf Dr/Cr dari mapping mana · kapan RAK ikut · gate / blok · efek nonaktif cabang · catatan UI ID.

### 13.1 Setoran (TUNAI / TRANSFER) — terkunci v0.6

| Topik | Keputusan |
| --- | --- |
| Patokan | `home` = home cabang **user yang posting**; `norek` = `kode_cabang` tertanam / terikat **rekening kredit** tujuan |
| Label metode | **TUNAI** \| **TRANSFER** (runtime: `TRANSFER` = alias channel `NON_TUNAI`) |
| Leaf Titipan | Master Transaksi → **Titipan Nasabah** (global, 1 leaf) |
| Leaf kas (TUNAI) | Master Transaksi → **Kas Teller** user posting |
| Leaf bank (TRANSFER) | Leaf L5 di bawah induk Non Tunai Master Transaksi, **dipilih saat transaksi** |
| Same-office (`home` = `norek`) | **2 baris**, tanpa RAK |
| Lintas (`home` ≠ `norek`) | **4 baris** + RAK |
| Gate | Mapping Titipan / Kas / Non Tunai belum lengkap → **"COA Belum diatur"** (+ varian Titipan); gate RAK §3.1 |
| Nonaktif | Cabang `norek` atau unit yang akan bertag jurnal **nonaktif** → transaksi ditolak (§1 no.19). Home user nonaktif → login sudah ditolak (§1 no.19b) |
| UI ID (arah) | Pesan exact string menyusul; arah: sebut cabang nonaktif / RAK belum lengkap / COA belum diatur |

**Same-office — contoh posting `001`, norek `001`:**

```text
Dr  Kas Teller / Bank (leaf mapping)   nominal   tag 001
Cr  Titipan Nasabah                    nominal   tag 001
```

**Lintas — contoh posting `001`, norek `002`:**

```text
Dr  Kas Teller / Bank                  nominal   tag 001
Cr  RAK Cab1  (2xxxxx unit 002)        nominal   tag 001
Dr  RAK Pusat (1xxxxx unit 001)        nominal   tag 002
Cr  Titipan Nasabah                    nominal   tag 002
```

(TUNAI vs TRANSFER: struktur sama; beda leaf Dr kas vs bank saja.)

### 13.2 Penarikan / Tarikan (TUNAI / TRANSFER) — terkunci v0.6

| Topik | Keputusan |
| --- | --- |
| Patokan | Sama §13.1: **user posting** × **norek** |
| Label metode | **TUNAI** \| **TRANSFER** (samakan Setoran) |
| Leaf | Sama sumber Master Transaksi (§13.1) |
| Hubungan ke Setoran | **Kebalikan** jurnal Setoran (termasuk RAK) |
| Same-office | **2 baris**, tanpa RAK |
| Lintas | **4 baris** + RAK (mirror) |
| Gate / nonaktif / UI | Sama arah §13.1 |

**Same-office:**

```text
Dr  Titipan Nasabah                    nominal   tag home
Cr  Kas Teller / Bank                  nominal   tag home
```

**Lintas — contoh posting `001`, norek `002`:**

```text
Dr  Titipan Nasabah                    nominal   tag 002
Cr  RAK Pusat (2xxxxx unit 001)        nominal   tag 002
Dr  RAK Cab1  (1xxxxx unit 002)        nominal   tag 001
Cr  Kas Teller / Bank                  nominal   tag 001
```

### 13.3 Pemindahbukuan titipan — terkunci v0.7

| Topik | Keputusan |
| --- | --- |
| Patokan tag | **Cabang norek sumber** × **cabang norek tujuan** saja. Home user posting **tidak** menambah baris/tag |
| Siapa posting | Header jurnal `created_by_user_id` (+ `authorized_by_user_id` bila otor) |
| Leaf operasional | **Hanya** Titipan Nasabah (Master Transaksi global) — **tanpa** kas/bank |
| Same-office (sumber.cab = tujuan.cab) | **2 baris**, tanpa RAK |
| Lintas (sumber.cab ≠ tujuan.cab) | **4 baris** + RAK (pola §3.2) |
| Arah lintas | Semua kombinasi cabang **aktif** boleh (`001↔002`, `002→003`, …) |
| Konvensi RAK | Unit **sumber**: **Cr RAK passiva (2xxxxx) unit tujuan**; unit **tujuan**: **Dr RAK aktiva (1xxxxx) unit sumber** |
| Gate | Titipan belum diatur → gate COA Titipan; gate RAK §3.1 |
| Nonaktif | Cabang sumber atau tujuan nonaktif → PB ditolak (§1 no.19) |
| UI ID (arah) | Exact string menyusul |

**Same-office — contoh `001` → `001`:**

```text
Dr  Titipan Nasabah                    nominal   tag 001
Cr  Titipan Nasabah                    nominal   tag 001
```
(+ header: `created_by` = user posting)

**Lintas — contoh norek `002` → `003` (teller home boleh `001`; tidak mengubah tag):**

```text
Dr  Titipan Nasabah                    nominal   tag 002
Cr  RAK Cab2  (2xxxxx unit 003)        nominal   tag 002
Dr  RAK Cab1  (1xxxxx unit 002)        nominal   tag 003
Cr  Titipan Nasabah                    nominal   tag 003
```

### 13.4 Pendapatan — terkunci v0.8

| Topik | Keputusan |
| --- | --- |
| Channel | **TITIPAN** \| **TUNAI** \| **TRANSFER** (`NON_TUNAI`) — pola runtime (norek XOR bank; kosong = tunai) |
| Cr Pendapatan | **Satu leaf** (pilih user) + **dropdown `kode_cabang`** (unit aktif) |
| Rezim TUNAI/TRANSFER | Dr kas/bank tag = **home** poster; tanpa dropdown cabang di sisi uang |
| Rezim TITIPAN | Dr Titipan tag = **cabang norek** (norek **bebas** cabang); home **tidak** di tag — hanya `created_by` (kerangka **sama PB**) |
| Analogi PB | Dr Titipan @ norek + Cr Pendapatan @ dropdown ≈ PB Dr Titipan sumber + Cr Titipan tujuan; beda leaf lawan saja |
| Same | `uang_cab` = `pend_cab` → 2 baris tanpa RAK (`uang_cab` = home utk tunai/transfer; = norek.cab utk titipan) |
| Lintas | 4 baris + RAK |
| Konvensi RAK lintas | Sisi **uang/titipan**: **Cr RAK passiva unit pendapatan**; sisi **pendapatan**: **Dr RAK aktiva unit uang** (RAK lawan; Dr 1xxxxx / Cr 2xxxxx) |
| Otor | Dari user posting |
| Gate / nonaktif | COA channel + leaf pendapatan; unit bertag nonaktif → tolak; gate RAK §3.1 |
| UI / Bantuan | Dropdown cabang hanya di sisi kredit pendapatan; penjelasan panjang → Bantuan nanti |

**Same — TUNAI, home=`001`, pend=`001`:**

```text
Dr  Kas Teller                         nominal   tag 001
Cr  Pendapatan (leaf)                  nominal   tag 001
```

**Lintas — TRANSFER, home=`002`, pend=`001`:**

```text
Dr  Bank (leaf)                        nominal   tag 002
Cr  RAK (2xxxxx unit 001)              nominal   tag 002
Dr  RAK (1xxxxx unit 002)              nominal   tag 001
Cr  Pendapatan (leaf)                  nominal   tag 001
```

**Same — TITIPAN, norek=`001`, pend=`001` (home bebas, mis. `002`):**

```text
Dr  Titipan Nasabah                    nominal   tag 001
Cr  Pendapatan (leaf)                  nominal   tag 001
```

**Lintas — TITIPAN, norek=`001`, pend=`002` (home boleh `003`; tidak di tag):**

```text
Dr  Titipan Nasabah                    nominal   tag 001
Cr  RAK (2xxxxx unit 002)              nominal   tag 001
Dr  RAK (1xxxxx unit 001)              nominal   tag 002
Cr  Pendapatan (leaf)                  nominal   tag 002
```

### 13.5 Biaya — terkunci v0.8

| Topik | Keputusan |
| --- | --- |
| Channel penempatan | **TITIPAN** \| **TUNAI** \| **TRANSFER** — mirror runtime |
| Dr Biaya | **Satu leaf** + **dropdown `kode_cabang`** (unit aktif) |
| Rezim TUNAI/TRANSFER | Cr kas/bank tag = **home** poster; tanpa dropdown di sisi uang |
| Rezim TITIPAN | Cr Titipan tag = **cabang norek** (bebas); home hanya `created_by` (kerangka **sama PB**) |
| Analogi PB | Dr Biaya @ dropdown + Cr Titipan @ norek ≈ kebalikan kerangka PB/Pendapatan-titipan |
| Same / lintas | Sama logika §13.4 (`beban_cab` vs `uang_cab`) |
| Konvensi RAK lintas | Sisi **beban**: **Cr RAK passiva unit uang**; sisi **uang/titipan**: **Dr RAK aktiva unit beban** (RAK lawan; Dr 1xxxxx / Cr 2xxxxx) |
| Otor / gate / nonaktif / UI | Mirror §13.4 (dropdown cabang di sisi **debet biaya**) |

**Same — TUNAI, home=`001`, beban=`001`:**

```text
Dr  Biaya (leaf)                       nominal   tag 001
Cr  Kas Teller                         nominal   tag 001
```

**Lintas — TUNAI, home=`002`, beban=`001`:**

```text
Dr  Biaya (leaf)                       nominal   tag 001
Cr  RAK (2xxxxx unit 002)              nominal   tag 001
Dr  RAK (1xxxxx unit 001)              nominal   tag 002
Cr  Kas Teller                         nominal   tag 002
```

**Lintas — TITIPAN, norek=`001`, beban=`003` (home boleh `002`; tidak di tag):**

```text
Dr  Biaya (leaf)                       nominal   tag 003
Cr  RAK (2xxxxx unit 001)              nominal   tag 003
Dr  RAK (1xxxxx unit 003)              nominal   tag 001
Cr  Titipan Nasabah                    nominal   tag 001
```

### 13.6 Ledger Lokal (mutasi ledger) — terkunci v0.9

| Topik | Keputusan |
| --- | --- |
| Peran menu | Pembukuan / koreksi / transaksi non-standar teller; **bukan** pengganti Setoran/PB bertitipan |
| Bentuk | **M:M** — ≥1 baris Debet + ≥1 baris Kredit; Σ Dr = Σ Cr (baris user) dan > 0 |
| Tag cabang | **Setiap baris** leaf + **dropdown `kode_cabang`** (unit aktif). Tag = cabang yang dipilih di baris itu |
| Default dropdown | **Home** user login (boleh diganti) |
| Siapa posting | `created_by` = user login; **home tidak memaksa** tag baris |
| Titipan Nasabah | **Tetap dilarang** di picker (seperti runtime). Efek saldo norek **tidak** ada di LL |
| Leaf RAK (flag RAK di COA) | **Tidak boleh** dipilih sebagai baris manual — hanya hasil **auto** |
| RAK lintas | Jika setelah baris user ada **>1** `kode_cabang` atau imbalance per cabang: sistem **auto sisip** RAK **pairwise lawan**. Per cabang: `neto = ΣDr − ΣCr` (non-RAK). Cabang neto>0 dicocokkan greedy ke cabang neto<0 menurut urutan kemunculan. Untuk tiap pasangan: sumber **Cr RAK passiva (2xxxxx) unit tujuan**; tujuan **Dr RAK aktiva (1xxxxx) unit sumber**. **Urutan keluaran:** blok per cabang — neto>0 → baris user lalu Cr RAK; neto<0 → Dr RAK lalu baris user |
| Satu cabang semua baris | Tidak ada baris RAK auto |
| Edit RAK | User **tidak** menambah/ubah/hapus baris RAK |
| Preview | **Wajib** sebelum simpan / kirim otor: tampil baris user + baris RAK auto |
| Gate | Cabang nonaktif di baris → tolak; gate RAK §3.1 jika ada unit bertag yang butuh pasangan; exclude leaf lain mengikuti runtime (Laba/Rugi berjalan, dll.) |
| Otor | Limit `LEDGER` / `OTOR_TRANSAKSI` seperti sekarang (nominal = total Dr) |
| vs menu 1:1 | Aturan tag/RAK **keluarga sama** untuk kaki murni GL; beda = M:M + bebas leaf (non-titipan) + tanpa side-effect norek |

**Algoritma RAK auto (ringkas):**

1. Validasi Σ Dr_user = Σ Cr_user.  
2. Kelompokkan baris user per `kode_cabang` (urutan blok = kemunculan pertama).  
3. Hitung neto per cabang; cocokkan pairwise; sisip RAK lawan di **dalam** blok unit itu: neto>0 → user lalu Cr RAK passiva lawan; neto<0 → Dr RAK aktiva lawan lalu user; neto=0 → user saja.  
4. Pastikan Σ semua RAK Dr = Σ semua RAK Cr (identitas: total imbalance lintas cabang = 0).

**Contoh same (semua tag `001`) — tanpa RAK:**

```text
Dr  Biaya AT          100.000   tag 001
Cr  Kas Teller         100.000   tag 001
```

**Contoh 2 cabang (BNI pusat → BCA cabang) — konsolidasi Dr–Cr Dr–Cr:**

```text
Dr  Bank BNI           100.000   tag 001
Cr  RAK 002 (2xxxxx)   100.000   tag 001
Dr  RAK 001 (1xxxxx)   100.000   tag 002
Cr  Bank BCA           100.000   tag 002
```

**Contoh M:M 5 cabang (RAK sisip per blok, bukan append ekor):**

```text
Dr  Perlengkapan       100   tag 001
Cr  RAK 004 (2xxxxx)   100   tag 001
Dr  Biaya AT           200   tag 002
Cr  RAK 004 (2xxxxx)    80   tag 002
Cr  RAK 005 (2xxxxx)   120   tag 002
Dr  Bank BCA           150   tag 003
Cr  RAK 005 (2xxxxx)   150   tag 003
Dr  RAK 001 (1xxxxx)   100   tag 004
Dr  RAK 002 (1xxxxx)    80   tag 004
Cr  Kas Teller         180   tag 004
Dr  RAK 002 (1xxxxx)   120   tag 005
Dr  RAK 003 (1xxxxx)   150   tag 005
Cr  Hutang Usaha       270   tag 005
```

### 13.7 Reversal — terkunci v0.10

| Topik | Keputusan |
| --- | --- |
| UX | Tetap **input kode transaksi** → reverse (fungsi existing). **Tidak** ada picker cabang ulang di form reverse |
| Cakupan | Jenis transaksi yang punya jalur reverse di runtime (Setoran, Penarikan, PB, Pendapatan, Biaya, Ledger Lokal, dan jenis lain yang support reverse) |
| **Pengecualian** | **Pelunasan dipercepat tidak dapat di-reversal** (§13.9) — khusus menu ini; di luar cakupan reverse |
| Jurnal | **Mirror penuh** jurnal asal: tiap baris tukar Dr↔Cr, **nominal sama**, **tag `kode_cabang` sama**, baris **RAK ikut** mirror |
| Mapping | **Tidak** hitung ulang dari Master Transaksi / dropdown — ikut jejak jurnal dokumen asal |
| Siapa | **Hanya pengaju asal** (user yang memposting transaksi sumber) |
| Side-effect | Balik efek bisnis sesuai jenis sumber (saldo titipan, status dokumen, dll.) — sama spek menu asal, arah berlawanan |
| Cabang nonaktif | Reverse tetap mengacu tag jurnal asal; blok tambahan mengikuti aturan operasional existing + §1 bila relevan (tidak mengubah tag) |
| Otor | Mengikuti limit/hak reverse jenis terkait (seperti runtime) |

**Contoh — reverse Setoran lintas** (asal: Dr Kas `001` / Cr RAK `002` / Dr RAK `001` / Cr Titipan `002`):

```text
Dr  Titipan Nasabah                    nominal   tag 002
Cr  RAK (1xxxxx unit 001)              nominal   tag 002
Dr  RAK (2xxxxx unit 002)              nominal   tag 001
Cr  Kas Teller / Bank                  nominal   tag 001
```

**Contoh — reverse Ledger Lokal M:M:** mirror **semua** baris user + baris RAK auto dari jurnal asal (Dr↔Cr, tag tetap).

### 13.8 Dropping → Setuju (aktivasi) — terkunci v0.11

| Topik | Keputusan |
| --- | --- |
| Cabang kontrak | = **home cabang pengaju Dropping** (user yang mengajukan / `created_by` permintaan). **Bukan** dropdown; **bukan** home tukang otor |
| Kapan diikat | Saat **Setuju** — bersama generate nomor akad + norek (§5) + posting jurnal aktivasi |
| Nomor | Pola §5: akad `XXXX/{KODE}/{KODE_CABANG}/YYYY`; norek `{KODE_CABANG}{PREFIX}{YYYYY}`; `XXXX` & `YYYYY` **global** |
| Tag jurnal | **Semua** baris aktivasi (pencairan plafon, PPKA awal, Pair 1 tiap biaya) bertag **`kode_cabang` kontrak** |
| RAK | **Tidak ada** — seluruh dokumen same-cabang (tag seragam = cabang kontrak) |
| Home tukang otor | Hanya di `authorized_by_user_id`; **tidak** mengubah tag |
| Leaf | Tetap mapping produk (pokok) + Master Transaksi Titipan + mapping PPKA + Pair 1 jenis biaya — pohon tunggal |
| Gate | COA produk / PPKA / Pair 1 / Titipan (seperti runtime) + gate RAK §3.1 + cabang kontrak **aktif** |
| Nonaktif | Home pengaju / cabang kontrak nonaktif → Dropping/Setuju ditolak (§1 no.19 / 19b) |
| Otor | Hak `DROPPING_KREDIT` dicek di **home pengaju** (§14). Inbox tanpa filter cabang |
| UI ID (arah) | Exact string menyusul; arah: cabang nonaktif / RAK belum lengkap / COA belum diatur |

**Contoh — pengaju home `002`, Setuju:**

```text
— Pencairan (LOAN_DISBURSED) —
Dr  Pokok produk (leaf)                plafon    tag 002
Cr  Titipan Nasabah                    plafon    tag 002

— PPKA awal (jika target > 0) —
Dr  Beban pencadangan                  target    tag 002
Cr  Aset pencadangan                   target    tag 002

— Pair 1 tiap biaya (contoh potong titipan) —
Dr  Titipan Nasabah                    nominal   tag 002
Cr  Lawan Pair 1 (leaf jenis)          nominal   tag 002
```

(+ header: `created_by` = pengaju home `002`; `authorized_by` = tukang otor)

### 13.9 Pelunasan dipercepat — terkunci v0.12

Menu: **Admin Kredit → Pelunasan Dipercepat** (`/proses/pelunasan`).

| Topik | Keputusan |
| --- | --- |
| Channel | **TITIPAN saja** — tidak ada TUNAI/TRANSFER di menu ini (sama runtime) |
| Perilaku bisnis | **Tidak diubah** — hanya akomodasi tag `kode_cabang` + gate cabang agar multi-cabang tidak merusak flow |
| Tag jurnal | **Semua** baris (4 komponen pokok/bunga/penalty/denda + PPKA muntah + Pair 2 sisa amor) = **`kode_cabang` kontrak** |
| Home pengaju | Hanya di `created_by` (+ patokan otor §14); **bukan** sumber tag. Boleh ≠ cabang kontrak |
| RAK di dokumen | **Tidak ada** — tag seragam = cabang kontrak (same-cabang) |
| Lookup norek | **Global** (bukan filter home login) |
| Pengaju lintas | **Boleh** — user home lain boleh ajukan pelunasan kontrak cabang mana pun |
| Leaf | Mapping **produk** (pokok = reverse drop; bunga/denda/penalty arah bayar) + mapping PPKA + Pair 2 jenis biaya — pohon tunggal. **Bukan** Master Transaksi; **tanpa** dropdown cabang di UI |
| PPKA / Pair 2 | **Tetap** di alur Setuju pelunasan (bukan ditunda EOD) — ikut tag cabang kontrak |
| Otor | Selalu `OTOR_PELUNASAN_DIPERCEPAT` (tanpa limit nominal). Kandidat = hak di **home pengaju** (§14). Inbox tanpa filter cabang |
| Gate | COA produk pelunasan lengkap (runtime) + cabang kontrak **aktif** + gate RAK §3.1 |
| Nonaktif | Cabang kontrak nonaktif → ajukan/Setuju ditolak (§1 no.19) |
| **Reversal** | **Tidak dapat di-reversal** — pengecualian khusus dari §13.7 |
| UI ID (arah) | Exact string menyusul; arah: cabang nonaktif / RAK belum lengkap / COA belum diatur / saldo titipan kurang |

**Contoh — kontrak `002`, pengaju home `001`, Setuju:**

```text
— Komponen (nominal > 0; leaf dari mapping produk) —
Dr  Debet mapping (biasanya Titipan)   nominal   tag 002
Cr  Lawan pokok|bunga|penalty|denda    nominal   tag 002

— PPKA muntah (jika saldo PPKA > 0) —
Dr  Aset pencadangan                   saldo     tag 002
Cr  Pendapatan pemulihan               saldo     tag 002

— Pair 2 sisa amortisasi (jika ada) —
… pasangan jenis biaya …               …         tag 002

(+ header: created_by = pengaju home 001; authorized_by = tukang otor)
RAK: tidak ada
```

### 13.10 Kas Kasanah — terkunci v0.13 (revisi Khasanah per cabang)

Menu: **Transaksi → Kas Kasanah** (`/transaksi/kas-kasanah`).

| Topik | Keputusan |
| --- | --- |
| Perilaku bisnis | Mutasi Kas Kasanah ↔ Kas Teller milik user; jenis `PENERIMAAN` \| `PENGEMBALIAN`; tag `kode_cabang` + gate cabang |
| Tag jurnal | **Kedua** sisi (Dr & Cr) = **home cabang teller yang posting** |
| RAK | **Tidak ada** — selalu same-home (2 baris). **Tidak boleh** lintas cabang / “kasanah cabang lain” |
| Leaf | **Satu** leaf L5 dicentang **Khasanah** (singleton) untuk semua cabang. Seed innate: `111101` KAS KHASANAH. Mapping Kas Kasanah **per user dihapus**. Kas Teller tetap per user. Unik per cabang lewat tag jurnal `kode_cabang` + home teller |
| Saldo UI / gate | Slice home cabang teller/user terkait. Dua teller di cabang yang sama berbagi satu Khasanah cabang itu. Master Transaksi: jika SA memilih user X, saldo = Khasanah home cabang user X |
| Home / created_by | Home = sumber tag + patokan otor §14; `created_by` = teller posting |
| Otor | Overlimit → `OTOR_TRANSAKSI` + `limitJenis=KAS_KASANAH`. Limit & kandidat dicek di **home pengaju** (§14). Inbox tanpa filter cabang |
| Gate | Leaf Khasanah tercentang + Kas Teller user lengkap + gate RAK §3.1 + home aktif. Belum ada leaf tercentang → **COA Belum diatur** |
| Blok leaf | Leaf Khasanah **hanya** boleh dijurnal dari Transaksi Kas Kasanah + reversal transaksi itu. Jalur lain (Ledger Lokal, pendapatan, biaya, dropping, pelunasan, inventaris, BDD, persediaan, ABA, Master Kredit mapping, EOD, jurnal bebas) **wajib menolak** |
| Nonaktif | Unit home yang akan bertag nonaktif → transaksi ditolak (§1 no.19) |
| **Reversal** | **Boleh** — mirror penuh §13.7 (tag ikut; tanpa RAK di dokumen asal); membalik slice cabang yang sama |
| Laporan | Neraca, Buku Besar, Jurnal, Laba Rugi: Khasanah ikut filter cabang yang sudah ada (`001` / `002` / `000`) |
| UI ID (arah) | COA Belum diatur / RAK belum lengkap / cabang nonaktif / saldo tidak cukup / COA Khasanah hanya dapat digunakan di Transaksi Kas Kasanah |

**Penerimaan — contoh home `002`:**

```text
Dr  Kas Teller (leaf user)     nominal   tag 002
Cr  Kas Kasanah (leaf Khasanah) nominal   tag 002
```

**Pengembalian — contoh home `002`:**

```text
Dr  Kas Kasanah (leaf Khasanah) nominal   tag 002
Cr  Kas Teller (leaf user)     nominal   tag 002
```

(+ header: `created_by` = teller home `002`; `authorized_by` bila otor)

### 13.11 EOD — closeout lunas alami + policy `PAID_OFF` titipan — terkunci v0.14

> Melengkapi CORE §5.8 B (auto debet di EOD). Tag EOD penuh → **§13.12**. **Manual Debet Angsuran di-wipe** — lihat `BLUEPRINT-CORE-XENTRIX.md`.

#### A. Closeout lunas alami (di dalam EOD)

| Topik | Keputusan |
| --- | --- |
| Kapan | Setelah langkah **auto debet** pada tanggal `D`, per kontrak yang masih `ACTIVE` |
| Trigger | **Semua** baris jadwal kontrak berstatus **`PAID`** (bukan syarat titipan = 0) |
| Bukan trigger | `saldo_titipan` — **boleh sisa** setelah lunas angsuran |
| `saldo_berjalan` | = **baki debet / sisa pokok outstanding** (bukan titipan). Saat closeout → **di-nolkan** (safety; sudah turun tiap potong pokok) |
| Efek | Status → **`PAID_OFF`**; `saldo_berjalan = 0`; muntah PPKA (jika saldo PPKA > 0) + Pair 2 sisa amor — mirror closeout Manual Debet / Pelunasan **tanpa** penalty / `EARLY_PAYOFF_*` |
| Urutan EOD | `(1) auto debet` → **`(1b) closeout lunas alami`** → `(2) amortisasi…` → seterusnya (CORE §5.8 B2) |
| Early payoff | Tetap menu **Pelunasan dipercepat** (bukan EOD) |
| Manual Debet | **Dihapus** dari produk — lunas penuh natural **hanya** lewat EOD (atau Pelunasan early) |

#### B. Policy titipan setelah `PAID_OFF`

| Arah | Keputusan | Contoh |
| --- | --- | --- |
| **Uang masuk** ke titipan norek `PAID_OFF` | **Tolak semua** (cara apa pun) | Setoran; PB **tujuan** = norek lunas; channel lain yang **menaikkan** titipan norek itu |
| **Uang keluar** dari titipan norek `PAID_OFF` | **Boleh semua** (cara apa pun) | Penarikan; PB **sumber** = norek lunas; Biaya/Pendapatan channel TITIPAN yang **memotong** titipan; dll. |
| Saldo titipan saat closeout | **Tidak diubah** oleh closeout EOD / Pelunasan (sisa boleh ditarik / dipindah kemudian) | — |

> Runtime hari ini menolak Penarikan/PB pada `PAID_OFF` (“Kredit sudah lunas”) — **diubah** mengikuti tabel B saat coding (bersama wipe Manual Debet + langkah EOD 1b).

#### C. Cabang

| Topik | Keputusan |
| --- | --- |
| Tag jurnal closeout (PPKA / Pair 2) | **Cabang kontrak** (selaras §13.9 / §13.12) |
| RAK di dokumen closeout | **Tidak** (tag seragam cabang kontrak) |
| Gate | Cabang kontrak aktif + RAK §3.1 + COA PPKA/Pair 2 + gate EOD §13.12 |

### 13.12 EOD — tag jurnal + gate neraca per cabang — terkunci v0.15

> Melengkapi §13.11 + CORE §5.8 B2. **Tidak** menambah closing L/R harian. Coding runtime Cabang **setelah** EDGE. **Jangan** bump `app.version` hanya karena spek.

#### A. Kebijakan tag di semua jurnal

| Topik | Keputusan |
| --- | --- |
| Dimensi | Tag **`kode_cabang`** di **baris** jurnal (bukan di leaf COA) |
| Kewajiban coding | Setiap jalur `postPair` / `postMulti` **wajib mengisi** tag sesuai matriks di bawah |
| Trx tanpa tag | **Jangan** gagalkan transaksi / tolak simpan jurnal hanya karena tag kosong — hindari silent fail (trx OK, jurnal hilang) |
| Tag kosong | Boleh tersimpan (`null` / blank) → terdeteksi **Gate A** EOD |
| Histori | Tidak seed/auto-isi massal di spek ini; perbaikan tag kosong = **prosedur/tool menyusul**; sampai bersih EOD gagal Gate A |
| Kartu Inv/BDD | **Tidak** wajib kolom cabang di master aset — cukup tag di jurnal |

#### B. Matriks sumber tag

| Keluarga jurnal | Tag `kode_cabang` | RAK |
| --- | --- | --- |
| §13.1–§13.10 (Setoran…Kas Kasanah, LL, Reversal) | Aturan menu masing-masing (sudah terkunci) | Sesuai menu |
| Dropping Setuju / Pelunasan dipercepat | **Cabang kontrak** | Tidak |
| EOD (1) Auto debet P/B/D | **Cabang kontrak** | Tidak |
| EOD (1b) Closeout (PPKA muntah + Pair 2 sisa) | **Cabang kontrak** | Tidak |
| EOD (2) Amor biaya kredit Pair 2 | **Cabang kontrak** | Tidak |
| EOD (5) PPKA harian | **Cabang kontrak** | Tidak |
| Inventaris / BDD (trx + settle) | **Home pengaju** | Sesuai pola menu (bila lintas) |
| EOD amor Inventaris / BDD Pair 2 | **Home pengaju** (dokumen asal) | Tidak (tag seragam) |
| SOD 1 Jan pour L/R → Tahun Lalu | **Dipecah per** `kode_cabang` (P/B tag X ↔ Tahun Lalu tag X) | Tidak |
| Manual Debet (histori; menu wipe) | Harus bertag agar lolos Gate A | — |

Langkah non-jurnal EOD `(3)(4)(6)(7)` — **tidak** membentuk jurnal; tidak relevan tag.

#### C. Header jurnal EOD / sistem

| Topik | Keputusan |
| --- | --- |
| `created_by_user_id` | **`null`** → tampilan **SISTEM** (selaras runtime) |
| `authorized_by_user_id` | **`null`** → tampilan **-** |
| Pemicu EOD | Tetap di `eod_run.triggered_by_user_id` — **bukan** diganti ke header jurnal |
| Bentuk dokumen | Tetap pola runtime (`postPair` / `postMulti` per event) — **jangan** diganti-ganti |

#### D. Urutan gate & pipeline satu EOD (tanggal `D`)

```text
Pra-pipeline (gagal → tanggal tetap; jangan masuk langkah (1)):
  (0a) Gate konfigurasi — RAK §3.1 lengkap + COA PPKA / mapping terkait (seperti sekarang)
  (0b) Gate A — tag: ada baris jurnal (SEMUA tanggal) tanpa kode_cabang (null/blank)?
        → FAIL segera; pesan UI ID (arah):
        "Terdapat N jurnal tanpa kode cabang dari tanggal {earliest}. Lengkapi tag sebelum EOD."
        {earliest} = business_date paling awal di antara baris tanpa tag

Pipeline bisnis (CORE §5.8 B2; tidak diubah urutan):
  (1) Auto debet → (1b) Closeout → (2) Amor biaya (+ Inv/BDD Pair2 runtime)
  → (3)(4) Tunggak/denda/KOL → (5) PPKA → (6) Snapshot

Pasca-pipeline (sebelum D+1):
  (0c) Gate B — neraca PER kode_cabang (slice tag; termasuk unit nonaktif bila masih ada saldo)
        rumus sama: A = K + (M + P − B); baris RAK ikut persamaan slice
        (hide-own / no-minus §4 = aturan TAMPILAN laporan, bukan rumus gate)
        gagal → sebut cabang + selisih (cukup untuk cek layar Neraca; jangan dump semua jurnal)
  (0d) Gate C — neraca KONSOLIDASI (+ eliminasi RAK §4); gagal → selisih konsolidasi
  (7) Maju tanggal sistem D → D+1
```

Satu kontrak / satu gate gagal → **seluruh** EOD gagal (tanggal tidak maju).

#### E. “Closing” — apa yang dimaksud (dan apa yang tidak)

| Topik | Keputusan |
| --- | --- |
| Closing L/R **harian** di EOD | **Tidak ada** (tetap modal efektif seperti runtime `NeracaService`) |
| Cek klop | **Per cabang (Gate B)** dan **konsolidasi (Gate C)** |
| Pour SOD 1 Jan | Tetap di **Start of Day** 1 Januari; jurnal **dipecah per tag** cabang |

#### F. Catatan model coding (bukan bump version)

- GL / saldo turun dari jurnal bertag → dimensi efektif `(coa_id, kode_cabang)`.
- Query Gate A = hitung baris tanpa tag + `MIN(business_date)` — diharapkan murah.

---

## 14. Hak & Limit otorisasi × cabang — terkunci v0.11

Berlaku untuk **semua** jenis hak: `DROPPING_KREDIT`, `OTOR_TRANSAKSI`, `OTOR_REVERSAL`, `OTOR_PELUNASAN_DIPERCEPAT`, `PENGKINIAN_DATA`, dan **semua** jenis limit (`SETORAN`, `PENARIKAN`, …).

### 14.1 Model

| Topik | Keputusan |
| --- | --- |
| Dimensi | Hak & limit punya `kode_cabang` konkret (`001`, `002`, …) |
| `000` konsol | **Alat bantu UI / isi cepat saja** — **bukan** jalur cek runtime |
| Cek runtime | Selalu evaluasi hak/limit di **`kode_cabang = home pengaju`** (bukan tag jurnal, bukan norek, bukan `000`) |
| Dropping | Home pengaju = cabang kontrak → sama patokan |
| Transaksi (termasuk PB lintas) | Patokan tetap **home pengaju** meski tag jurnal beda cabang |
| Migrasi | Hak/limit existing → anggap mencakup semua cabang aktif saat itu lewat UI `000` / salinan ke tiap `00X` |
| Hanya pusat | Jika jumlah cabang terdaftar = **1** (`001` saja): opsi **`000` disembunyikan**; tidak diperlukan |

### 14.2 UI Hak otorisasi (multi-centang)

| Aturan | Perilaku |
| --- | --- |
| Per jenis hak | Centang cabang `001`, `002`, … (+ `000` jika cabang > 1) |
| Urutan tampilan | **`000` paling atas**, lalu `001`…`00X` (angka saja). Hanya urutan UI — perilaku tidak berubah |
| Label opsi | **Angka saja** (`000`, `001`, …) — tanpa nama cabang di kontrol centang |
| Centang `000` | **Semua** `00X` aktif ikut tercentang |
| Semua `00X` tercentang | `000` **otomatis** tercentang |
| Uncentang satu `00X` saat `000` aktif | `000` **otomatis** uncentang; centang cabang lain tetap |
| Cabang baru (redeem → slot `003`) | `000` **uncentang**; **`003` kosong** (semua jenis); centang `001`/`002` **tetap** |
| Persistensi | Simpan hak **per cabang konkret**; state `000` di UI = turunan (semua `00X` aktif tercentang) |

### 14.3 UI Limit otorisasi

| Aturan | Perilaku |
| --- | --- |
| Angka | Per `(user, kode_cabang, jenis_limit)` |
| Urutan / label | Sama §14.2: **`000` paling atas**; label **angka saja** |
| Isi di `000` | **Isi sekali → salin** ke tiap baris cabang aktif |
| Setelah salin | Angka per cabang **boleh beda** |
| Jika angka cabang sudah beda | Field `000` **dikosongkan** (jangan tampilkan satu angka “gabungan” — membingungkan) |
| Cek overlimit | Baca angka di **`home pengaju`** saja |

### 14.4 Pemilihan tukang otor

| Topik | Keputusan |
| --- | --- |
| Filter kandidat | Punya hak jenis terkait di **home pengaju** (cabang konkret). Contoh: pengaju `001` → kandidat harus punya hak di `001`; user yang hanya `002`+`003` **tidak** muncul |
| Label dropdown | **Tetap nama saja** seperti sekarang (tanpa daftar scope cabang) |
| Limit (bila dipakai) | Juga angka di home pengaju |
| Inbox otorisasi | **Semua** permintaan yang di-assign ke user itu; **tanpa** filter cabang wajib |

**Contoh:** A home `001` ajukan → jurnal tag `001`. B punya hak efektif di semua cabang (via isi cepat `000` yang menyalin ke `001`…) → B muncul. B hanya `002`+`003` → tidak muncul.

---

## 15. Inventaris sebelum spek laporan — Pengaturan / Master / Admin Kredit

> Checklist spek/implementasi yang masih perlu disesuaikan **sebelum** masuk sesi filter laporan operasional. Coding tetap setelah EDGE + spek terkait terkunci.

### 15.1 Pengaturan (`/setting`)

| Area | Perlu sesuaikan? | Status spek | Catatan |
| --- | --- | --- | --- |
| Lisensi → BRANCH | Ya | §0 terkunci | Redeem murni → +slot Master Cabang |
| Users (home cabang) | Ya | §6 terkunci | Create/edit/reassign; tolak login jika home nonaktif |
| Hak otorisasi | Ya | **§14 terkunci** | Multi-centang cabang + `000` |
| Limit otorisasi | Ya | **§14 terkunci** | Salin dari `000`; cek per home pengaju |
| Penomoran | Ya | §5 **v0.11** | Preview `{KODE_CABANG}`; seq global; generate saat Setuju |
| Menu akses | Lemah | — | Tidak perlu dimensi cabang di menu code |
| Kolom laporan | Nanti | Open (sesi laporan) | Prefs company; filter cabang di laporan |
| Sesi / keamanan | Tidak | — | Company-wide |
| Sistem (tgl, dll.) | Lemah | Tanggal sistem tetap 1 | — |

### 15.2 Master

| Area | Perlu sesuaikan? | Status spek | Catatan |
| --- | --- | --- | --- |
| Operasional → **Cabang** | Ya | §1 terkunci | Menu baru |
| Operasional → **Kehadiran** | Ya | §7 terkunci | Per cabang; **EDGE** |
| **Master Laporan** (`MASTER_LAPORAN`) | Ya | **§17 terkunci** | SA only; scope cabang per user |
| Operasional → Hari Libur | Tidak (default) | Later | Tetap global |
| Pembukuan → COA (+ RAK) | Ya | §2–§3 terkunci | Flag RAK + bind unit; pohon tunggal |
| Pembukuan → Inventaris / BDD mapping | Ya (tag saat trx) | Later/Must | Leaf global; tag di transaksi pembukuan |
| Transaksi → Titipan / Kas / Non Tunai | Ya | §2 no.24 + §13 + **§13.10** | Mapping leaf; tag saat posting (Kas Kasanah = home) |
| Kredit → Produk (COA pokok/bunga/…) | Ya (tag) | §13.8 + **§13.9** | Leaf global; tag dari cabang kontrak |
| Kredit → Jenis biaya Pair 1/2 | Ya (tag) | §13.8 + **§13.9** (+ EOD Pair 2 harian) | Tag cabang kontrak saat drop/pelunasan/EOD |
| Kredit → Kolektibilitas / PPKA COA | Ya (tag) | §13.8 + **§13.9** + EOD | Tag cabang kontrak |
| Kredit → Auto debet / jadwal / peringatan / pelunasan param | Lemah | Param global; tag di **§13.9** / EOD | Efek tag pipeline EOD masih open |
| COA Warna | Tidak | — | Tampilan |

### 15.3 Admin Kredit (`/proses`)

| Area | Perlu sesuaikan? | Status spek | Catatan |
| --- | --- | --- | --- |
| Nasabah / CIF | Policy | **§16 terkunci** | Company-wide; list semua; tambah/edit bebas |
| Kredit (input draft) | Ya | §13.8 + **§17** | Setuju = home; list/view = scope ML + filter |
| **Dropping** | Ya | **§13.8** + **§17** | Nomor + jurnal; view scope ML; ajukan = home |
| Agunan | Ya | **§17** | View TERBATAS ML; mutasi = home kontrak |
| Jadwal | Lemah | §17 (ikut kontrak) | Filter list = cabang kontrak dalam scope |
| **Pelunasan dipercepat** | Ya | **§13.9 terkunci** | Tag cabang kontrak; tanpa RAK; tidak bisa reverse |
| Manual Debet | — | **Wipe** (CORE) | Tidak spek Cabang; histori `MANUAL_DEBET` tetap dilabel di laporan |
| EOD closeout lunas | Ya | **§13.11 terkunci** | Semua jadwal PAID → PAID_OFF; titipan boleh sisa |
| EOD tag + gate neraca | Ya | **§13.12 terkunci** | Gate A/B/C; tag kontrak / home pengaju; SOD pour per tag |
| Otorisasi (inbox) | Ya | §14 | Filter kandidat; inbox tanpa filter cabang |

### 15.4 Sengaja ditunda (bukan blocking master sekarang)

- Pixel opsional sisa: **Jadwal Angsuran** / **Pelunasan** (bila perlu) — pola **§19.0** (batch utama = **§19.8–§19.10**)
- **Tool perbaikan tag jurnal kosong** — detektor = Gate A §13.12
- **Migrasi sistem** nomor lama → `001`
- **Wipe Manual Debet** (kode/menu) — dijadwalkan CORE; bukan spek Cabang menu
- Sync spek **EDGE** absensi lapangan × Master Kehadiran §7 → **EDGE §2.14** (v0.19). Laporan Kehadiran CORE filter = **§19.10**. Laporan Collector CORE filter = **§19.12**.

---

## 16. CIF / Nasabah — terkunci v0.16

Company-wide. **Bukan** master cabang; **tanpa** field `kode_cabang` di master nasabah.

### 16.1 Identitas & KOL

| Topik | Keputusan |
| --- | --- |
| Cakupan | **1 company** — semua cabang berbagi pool CIF yang sama |
| Format / sequence | **Sama runtime** hari ini (tidak diubah pola/seq karena cabang) |
| NIK | **1 NIK = 1 CIF** (unik company-wide) |
| Field cabang di master | **Tidak ada** |
| Multi-kontrak | Satu CIF boleh punya kontrak di **banyak** cabang |
| KOL CIF | **Agregat semua kontrak** company (rumus **tidak** berubah di spek ini — hanya visibility/scope yang di-handle) |
| Master Kredit / kolek / param | **Tidak** disentuh spek ini |

### 16.2 Akses operasional

| Topik | Keputusan |
| --- | --- |
| List / lihat nasabah | **Semua user** melihat **semua** CIF — **tanpa** filter cabang di list |
| Tambah CIF | **Bebas** (siapa saja yang punya menu) |
| Edit / pengkinian data CIF | **Bebas** dari cabang mana pun; otorisasi pengkinian ikut jalur existing (`PENGKINIAN_DATA` / §14 = home **pengaju**) — detail alur otor tidak dibuka di spek ini |
| Yang terkait kredit / norek | **Hanya home** pengaju (pembentukan norek & cabang kontrak saat Setuju = §13.8) |
| Lookup CIF / norek lintas | **Boleh** (selaras §13) |

---

## 17. Master Laporan + scope operasional — terkunci v0.16

Satu sumber scope cabang per user untuk **laporan TERBATAS** dan **list operasional ber-cabang**. **Tidak** ada master scope operasional terpisah. **Tidak** menyentuh Master Kredit / kolek / param.

### 17.1 Menu & siapa yang mengatur

| Topik | Keputusan |
| --- | --- |
| Menu | **Master → Master Laporan** (`menu_code` **`MASTER_LAPORAN`**) |
| Siapa edit | **SA only** |
| Non-SA | **Tidak** perlu layar ini — scope mereka terlihat lewat **filter cabang** di list/laporan |
| UI pola | Pilih user → centang cabang `000` / `00X` — **sama §14** (hide `000` jika hanya `001` terdaftar); **`000` paling atas**; label **angka saja** |

### 17.2 Arti centang & persistensi

| Topik | Keputusan |
| --- | --- |
| `00X` | User boleh melihat data / filter laporan untuk cabang itu (dalam kelas TERBATAS / list ber-scope) |
| `000` | = semua cabang aktif **dan** mengizinkan opsi filter **konsolidasi** di laporan TERBATAS |
| Persistensi | **Sama §14**: simpan hak scope **per `00X` konkret**; state UI `000` = turunan (semua `00X` aktif tercentang) |
| Centang `000` | Semua `00X` aktif ikut tercentang |
| Semua `00X` tercentang | `000` otomatis tercentang |
| Uncentang satu `00X` saat `000` aktif | `000` otomatis uncentang |
| Cabang baru (redeem → slot baru) | Untuk user biasa: `000` **uncentang**; `00X` baru **kosong**; centang lama tetap |
| Default / migrasi user | Auto-centang **HOME saja** |
| SA | `000` **innate terkunci** (tidak bisa uncentang); default **centang semua**; redeem cabang baru → `00X` baru **auto-centang** untuk SA |
| Scope kosong (nol centang) | Laporan TERBATAS + list ber-scope = **kosong** langsung |
| Cabang nonaktif | Boleh **hilang** dari preview filter laporan |

### 17.3 Kelas laporan

| Kelas | Isi | Scope |
| --- | --- | --- |
| **BEBAS** | `LAPORAN_NASABAH` saja | **Tidak** dipotong Master Laporan — semua CIF (§16) |
| **TERBATAS** | `NERACA`, `LABA_RUGI`, `BUKU_BESAR`, `JURNAL`, `NOMINATIF_KREDIT`, `ANGSURAN`, `TRANSAKSI`, `INVENTARIS`, `BDD`, `AGUNAN`, `KEHADIRAN`, **`PERSEDIAAN`**, **`LAPORAN_COLLECTOR`** | Wajib dalam scope Master Laporan |

**Dimensi filter** (kontrol UI = **§18**):

| Laporan / area | Dimensi utama |
| --- | --- |
| Neraca / LR / BB / Jurnal / transaksi pembukuan | **Tag jurnal** `kode_cabang` (+ eliminasi RAK pada mode **`000`** **jika** laporan menampilkan RAK — §4 / §18) |
| Nominatif / angsuran / agunan (laporan) | **Cabang kontrak** |
| **Kredit draft** (belum Setuju) | **Home user pembuat** draft — setelah Setuju = **cabang kontrak** (§13.8) |
| List Dropping / Agunan proses / Collection (Angsuran) | **Cabang kontrak** (draft dropping = home pembuat sampai Setuju) |
| **Inventaris / BDD** (laporan) | **Home user pembuat dokumen** (input awal) — sama Inventaris & BDD; selaras tag jurnal Inv/BDD = home pengaju §13.12 |
| **Persediaan** (laporan) | **Home user pembuat** dokumen — selaras Inventaris; spek → `BLUEPRINT-PERSEDIAAN-XENTRIX.md` |
| **Rincian ABA** (Tabungan / Giro / Deposito) | **Home user** saat buka/penempatan (cap kartu; **bukan** tag baris Ledger Lokal) — pixel **§19.7** |
| Kehadiran (laporan CORE) | **Titik absen** (cabang GPS match, §7) — bukan home user; scope = Master Laporan **`KEHADIRAN`** (sudah kelas TERBATAS) |
| **Laporan Collector** (CORE) | **Cabang kontrak** — grain list tetap **1 row / CIF** (≥1 feedback); CIF masuk filter `00X` jika punya **≥1 kontrak** di `00X` (multi-kontrak → row muncul di **setiap** `00X` terkait); scope = ML **`LAPORAN_COLLECTOR`**. Edge pool Collector **tetap company-wide** (tanpa filter cabang) — pixel **§19.12** |
| Mode **`000`** (semua dalam scope) | Hanya jika user punya centang / turunan **`000`** di Master Laporan |

### 17.4 Filter UI di list & laporan (dalam scope)

| Topik | Keputusan |
| --- | --- |
| Sumber max scope | Master Laporan (§17.2) |
| Default filter | **Home** cabang user |
| Home tidak ada di scope | Loncat ke cabang ter-scope lain — **kode terkecil** |
| Di luar scope | Tidak bisa dipilih / tidak menampilkan data |
| Kerangka kontrol cabang | **§18 terkunci** |
| Pixel field non-cabang per layar | **Open** — sesi menyusul |

### 17.5 Matriks operasional Admin Kredit + Rincian ABA (ringkas)

| Menu | View / list | Tambah | Edit / mutasi |
| --- | --- | --- | --- |
| Nasabah / CIF | Semua CIF (§16) | Bebas | Bebas (+ otor pengkinian existing) |
| Kredit (draft → sebelum/saat Setuju) | Draft = **home pembuat** ∈ scope ML + filter; pasca Setuju = **cabang kontrak** | Hanya **home** | Hanya **home** (pembentukan norek). Mode `000`: non-home **view-only** |
| Dropping | Scope ML + filter (dimensi = home pembuat / cabang kontrak draft) | Ajukan / Setuju patokan **home** (§13.8) | Non-home **view-only** (tombol otor/ajukan hilang) |
| Agunan (proses) | **TERBATAS** scope ML (selaras laporan Agunan; dimensi cabang kontrak) | Hanya jika kontrak = **home** | Hanya **home** kontrak; non-home view-only |
| Collection / JTO | = permukaan **Laporan Angsuran** (`/pelaporan/angsuran`; redirect `/collection/*`) — kontrak ∈ scope ML + filter; **read-only** | — | — |
| Lookup CIF / norek | Lintas OK (§13) | — | — |
| **Rincian ABA** (Tabungan / Giro / Deposito) | Scope ML + filter Cabang (§18 / §19.7) | Buka/penempatan lewat **Ledger Lokal**; kartu dicap **home** pengaju (tag baris LL tetap bebas) | Hanya kartu **home** — non-home **view-only** (tombol hilang/disabled). Pencairan LL kartu non-home **ditolak** |

**Notifikasi Deposito** (`ABA_DEPOSITO_PERPANJANG`): tampil untuk user yang punya menu `PEMBUKUAN_RINCIAN_ABA` dan ada Deposito jatuh tempo dalam **scope ML** yang boleh dilihat; deep-link ke Rincian ABA tab Deposito. Aksi perpanjang di layar tetap **read-only** bila kartu ≠ home.

### 17.6 Catatan EDGE

Laporan **Kehadiran** CORE = kelas TERBATAS menu **`KEHADIRAN`** di Master Laporan. Dimensi filter = **titik absen**. Pixel Cabang = **§19.10**. Absensi lapangan / push Edge = companion EDGE **§2.14**.

Laporan **Collector** CORE = kelas TERBATAS menu **`LAPORAN_COLLECTOR`**. Dimensi filter = **cabang kontrak**. Pixel Cabang = **§19.12**. Modul Collector di Edge (cari CIF / feedback / Gmap / Angsuran / Pantau) = **company-wide** — tidak dipotong Master Laporan.

---

## 18. Kerangka filter UI cabang / `000` — terkunci v0.17 · revisi label v0.20

Kerangka **bersama** untuk laporan TERBATAS + list operasional ber-cabang. Filter existing (periode, status, q, dll.) **tetap tidak berubah caranya**; spek ini hanya menambah **satu filter lagi: Cabang**, yang selalu **AND** dengan filter lain.

> **v0.20:** Mode semua di UI/URL/export/filename = **`000`** (bukan `Keseluruhan` / `Semua Cabang` / `KESELURUHAN`). Kontrol Cabang **selalu tampil**. Istilah spek **konsolidasi** (Gate/EOD) tidak wajib di UI.

### 18.1 Kontrol & opsi

| Topik | Keputusan |
| --- | --- |
| Bentuk | **Satu dropdown** (bukan multi-centang) |
| Pilihan | **Satu** `00X` **atau** mode semua **`000`** — **tidak** ada gabungan parsial |
| Isi opsi `00X` | Hanya cabang yang ada di **scope Master Laporan** user |
| Mode semua | Hanya jika user punya **`000`** di ML (semua `00X` aktif tercentang) |
| Tanpa `000` di ML | Dropdown = daftar `00X` scope saja; **tanpa** opsi `000` |
| Urutan opsi | **`000` paling atas** (bila ada), lalu `001`…`00X` |
| Label opsi | **Angka saja** — `000` / `001` / `002` … (selaras Hak / Limit / Master Laporan) |
| Label field | **`Cabang`** |
| Satu template | Laporan pelaporan **dan** list operasional memakai **pola dropdown yang sama** (tidak ada label “Keseluruhan” / “Semua Cabang”) |
| Istilah spek / Gate / EOD | Tetap **konsolidasi** (UI tidak memakai kata itu) |
| Visibilitas kontrol | **Selalu tampil** — meski scope hanya 1 cabang (dropdown 1 opsi). **Revisi v0.20** (dulu: sembunyikan jika scope tunggal) |
| Hanya `001` di company | Di **Master Laporan / Hak / Limit**: `000` tetap disembunyikan (§14). Di **filter laporan/list**: jika user tidak punya `000` di ML → tidak ada opsi `000`; kontrol tetap tampil |

### 18.2 Default, kosong, load, URL

| Topik | Keputusan |
| --- | --- |
| Default | **Home** cabang user |
| Home di luar scope | Loncat ke cabang ter-scope **kode terkecil** |
| Scope kosong | Data **kosong**; pesan UI: `Scope laporan belum diatur. Minta Super Admin mengaktifkan cabang di Master → Master Laporan.` |
| Pola load | Ikuti kebiasaan layar (Tampilkan / Muat / Terapkan / live filter); Cabang ikut paket filter yang sama |
| URL sync Cabang | **Wajib** — `cabang=001` \| `cabang=000` |
| URL filter lain | Ikut kebiasaan layar: yang sudah sync tetap penuh + `cabang=`; yang belum → cukup wajib `cabang=` dulu |
| Interaksi URL | Ganti Cabang **tidak** menghapus param filter lain. Reset → `cabang=` = home + param lain balik default |

### 18.3 Perilaku data

| Mode | Laporan menampilkan RAK (mis. Neraca; BB/Jurnal bila RAK tampil) | Laporan / list tanpa RAK |
| --- | --- | --- |
| Satu `00X` | Slice / filter dimensi cabang itu (tag jurnal / cabang kontrak / titik absen — §17.3) | Sama: hanya dimensi cabang itu |
| **`000`** | Gabung semua cabang dalam **scope ML** + **eliminasi RAK §4** (kejar 0\|0; sisa nominal = anomali, harus terlihat) | Gabung semua baris dalam **scope ML** — **tanpa** eliminasi |

`LAPORAN_NASABAH` (**BEBAS**): **tanpa** kontrol cabang / `000` — semua CIF (§16–§17).

Inbox otorisasi: **tanpa** filter cabang wajib (§14) — di luar kerangka ini.

### 18.4 Header, export, kolom, operasional

| Topik | Keputusan |
| --- | --- |
| Header layar | = kontrol filter **Cabang** (+ meta export). **Tidak** wajib subtitle/Alert khusus cabang |
| Export Excel / PDF | Meta cantumkan `Cabang: 001` atau `Cabang: 000` (+ filter lain aktif) |
| Filename mode semua | Segmen **`000`** (bukan `KESELURUHAN`) |
| Kolom Cabang di tabel | Mode **`000`** → **tampilkan** kolom Cabang; mode satu `00X` → kolom boleh disembunyikan |
| List operasional (kredit, dropping, collection, agunan proses, dll.) | Pola kontrol **sama** §18.1–18.2; tambah/mutasi tetap aturan **home** §17.5 |

### 18.5 Di luar spek ini

- Pixel field non-cabang + copy unik per layar → **§19**.
- Sync EDGE absensi / Kehadiran → EDGE §2.14; pixel Laporan Kehadiran / Collector CORE → §19.10 / §19.12 (§17.6).

---

## 19. Pixel per layar — cabang di filter / export

Kerangka kontrol = **§18**. Bagian ini mengunci **tata letak + Reset + URL + meta export + filename** per menu. **Tidak** mengubah rumus §4 / scope §17.

### 19.0 Pola bersama (COA + operasional) — terkunci v0.20

Berlaku untuk **semua** layar ber-filter cabang kecuali dicatat beda di subseksi.

| Topik | Keputusan |
| --- | --- |
| Model | Cabang = **filter tambahan**; `hasil = filter_existing ∩ filter_Cabang` (**AND**). Cara filter existing **tidak berubah** |
| Label field | `Cabang` |
| Opsi | §18.1 — `000` (bila ML), lalu `001`…; kontrol **selalu tampil** |
| Slot | **Paling kiri** di filter bar |
| Default | Home (§18.2) |
| Reset | Cabang → **home** + filter non-cabang → **default layar itu** |
| Subtitle / Alert cabang | **Tidak** |
| URL | Wajib `cabang=001\|000`; filter lain = kebiasaan layar (§18.2) |
| Kolom tabel | Mode `000` → tampilkan kolom **Cabang**; satu `00X` → boleh hide |
| Export meta | Kiri atas setelah letterhead: `Cabang: 001` \| `Cabang: 000` + filter lain aktif |
| Filename | Sertakan `{001\|000}` |
| Detail page | Load by **id** (jangan gate fetch dengan `cabang=`). Filter Cabang hidup di list/console; tombol kembali bawa return query (`cabang` + filter list) |
| Di luar | Nasabah BEBAS; inbox otorisasi; Kehadiran (EDGE) |

### 19.1 Laporan Jurnal (`/pelaporan/jurnal`) — terkunci v0.18 · sync `000` v0.20

Runtime sekarang: `Range tanggal | Muat` (+ Export kanan atas). Pixel menambah Cabang + Reset + URL + meta/filename.

| Topik | Keputusan |
| --- | --- |
| Route / menu | `/pelaporan/jurnal` · `LAPORAN_JURNAL` |
| Urutan filter | **Cabang** → **Range tanggal** → **Muat** → **Reset** |
| Range tanggal | Tetap seperti runtime: RangePicker `DD/MM/YYYY`, `allowClear=false`; default tgl sistem–tgl sistem |
| Tombol aksi | **Muat** (primary) + **Reset** |
| Alert info | Alert runtime tentang jurnal otomatis **tetap** (tanpa teks cabang) |
| Reset | Cabang → **home**; range → **tgl sistem – tgl sistem**; lalu **Muat** ulang |
| Pola load | Default terisi di kontrol; data jalan setelah **Muat** |
| URL sync | `cabang=001` \| `cabang=000` + `from=YYYY-MM-DD` + `to=YYYY-MM-DD` |
| Dimensi data | Slice baris jurnal by tag `kode_cabang` (§17.3). Mode **`000`** = semua dalam scope ML; baris RAK **boleh tampil** → §18.3 |
| Export Excel / PDF | Meta: `Cabang: 001` \| `Cabang: 000` + `Periode: {from} – {to}` (+ meta baris yang sudah ada) |
| Filename | `laporan-jurnal-{from}_{to}-{001\|000}.{xlsx\|pdf}` |
| Di luar §19.1 | Kolom tabel / prefs Kolom Laporan / mapping jurnal — tidak diubah |

### 19.2 Laporan Neraca (+ detail) — terkunci v0.19 · sync `000` v0.20

Runtime sekarang: `Periode | Pembanding | Tampilkan / Reset` (+ Export). Detail: `/pelaporan/neraca/:section` (`aset` \| `kewajiban` \| `modal`).

| Topik | Keputusan |
| --- | --- |
| Route / menu | Console `/pelaporan/neraca` · Detail `/pelaporan/neraca/{aset\|kewajiban\|modal}` · `LAPORAN_NERACA` |
| Urutan filter | **Cabang** → **Periode** → **Pembanding** → **Tampilkan** → **Reset** |
| Periode / Pembanding | Tetap seperti runtime (DatePicker; Periode wajib; Pembanding opsional; sama Periode → diabaikan; tidak boleh setelah tgl sistem) |
| Tombol aksi | **Tampilkan** (primary) + **Reset** |
| Alert posisi | Copy runtime **tetap** — **tanpa** sisipan cabang |
| Reset | Periode → **tgl sistem**; Pembanding → **kosong**; Cabang → **home**; lalu **load** ulang |
| Pola load | §18.2 / runtime Neraca: default terisi; data setelah **Tampilkan** (mount awal ikut URL bila ada) |
| URL sync | `cabang=` + `periode=` + `pembanding=` (pembanding hanya jika ada) — console **dan** detail |
| Navigasi console → detail | Bawa query filter yang sama (termasuk `cabang`); detail load by section+filter |
| Detail | Filter bar **sama** pola console |
| Dimensi data | Slice tag jurnal (§17.3). Neraca **menampilkan RAK** → satu `00X` = §4 hide-own / no-minus; mode **`000`** = eliminasi RAK §4 / §18.3 |
| Export Excel / PDF | Meta: `Cabang: 001` \| `Cabang: 000` + `Periode:` + `Pembanding:` bila ada |
| Filename console | `laporan-neraca-{periode}-{001\|000}-{tanggalSistem}.{xlsx\|pdf}` |
| Filename detail | `laporan-neraca-{aset\|kewajiban\|modal}-{periode}-{001\|000}-{tanggalSistem}.{xlsx\|pdf}` |
| Di luar §19.2 | Rumus saldo / struktur seksi / warna COA — tidak diubah |

### 19.3 Laporan Laba Rugi (+ detail) — terkunci v0.19 · sync `000` v0.20

Mirror Neraca. Runtime: `Periode | Pembanding | Tampilkan / Reset`. Detail: `/pelaporan/laba-rugi/:section` (`pendapatan` \| `beban`).

| Topik | Keputusan |
| --- | --- |
| Route / menu | Console `/pelaporan/laba-rugi` · Detail `/pelaporan/laba-rugi/{pendapatan\|beban}` · `LAPORAN_LABA_RUGI` |
| Urutan filter | **Cabang** → **Periode** → **Pembanding** → **Tampilkan** → **Reset** |
| Periode / Pembanding / Alert / load | Sama pola Neraca §19.2 |
| Reset | Periode → tgl sistem; Pembanding kosong; Cabang → home; load ulang |
| URL sync | `cabang=` + `periode=` + `pembanding=` — console **dan** detail |
| Navigasi console → detail | Bawa query filter yang sama (termasuk `cabang`) |
| Detail | Filter bar sama pola console |
| Dimensi data | Slice tag jurnal. LR = Pendapatan/Beban — **RAK biasanya tidak tampil** → mode **`000`** tanpa eliminasi (§18.3 kolom kanan). Jika baris RAK ikut tampil → kolom kiri §18.3 |
| Export Excel / PDF | Meta: `Cabang:` + `Periode:` + `Pembanding:` bila ada |
| Filename console | `laporan-laba-rugi-{periode}-{001\|000}-{tanggalSistem}.{xlsx\|pdf}` |
| Filename detail | `laporan-laba-rugi-{pendapatan\|beban}-{periode}-{001\|000}-{tanggalSistem}.{xlsx\|pdf}` |
| Di luar §19.3 | Rumus LR / pohon L2→L5 — tidak diubah |

### 19.4 Laporan Buku Besar (`/pelaporan/buku-besar`) — terkunci v0.19 · sync `000` v0.20

Runtime sekarang: `COA leaf | Range tanggal | Muat` (+ Export). Pixel menambah Cabang + Reset + URL penuh.

| Topik | Keputusan |
| --- | --- |
| Route / menu | `/pelaporan/buku-besar` · `LAPORAN_BUKU_BESAR` (path lama `/pembukuan/gl` dialihkan) |
| Urutan filter | **Cabang** → **COA leaf** → **Range tanggal** → **Muat** → **Reset** |
| COA leaf / Range | Tetap seperti runtime |
| Tombol aksi | **Muat** (primary) + **Reset** |
| Ringkasan akun / subtitle | Copy runtime **tetap**; **tanpa** sisipan cabang |
| Reset | Cabang → **home**; range → **tgl sistem – tgl sistem**; COA → **kosong**; data tabel → **kosong** |
| Pola load | Default Cabang + range terisi; data setelah **Muat** (wajib pilih COA) |
| URL sync | `cabang=` + `from=` + `to=` + `coa=` |
| Dimensi data | Slice by tag `kode_cabang`. Leaf **RAK** → §18.3; leaf non-RAK → tanpa eliminasi |
| Export Excel / PDF | Meta: `Cabang:` + `Periode: {from} – {to}` + identitas akun |
| Filename | `laporan-buku-besar-{kode}-{from}_{to}-{001\|000}.{xlsx\|pdf}` |
| Di luar §19.4 | Kolom / prefs Kolom Laporan / rumus saldo running — tidak diubah |

### 19.5 Laporan Inventaris (`/pelaporan/inventaris`) — terkunci v0.21

Runtime sekarang: tab Berwujud / Tidak Berwujud · `Posisi Tanggal | Status | User | Cari | Cari/Reset` (+ Export); modal Jadwal (bukan detail page). Pixel menambah Cabang + pola §19.0.

| Topik | Keputusan |
| --- | --- |
| Route / menu | `/pelaporan/inventaris` · `LAPORAN_INVENTARIS` · kelas **TERBATAS** |
| Urutan filter | **Cabang** → **Posisi Tanggal** → **Status** → **User** → **Cari** → **Cari / Reset** |
| Filter non-cabang | Tetap seperti runtime (Posisi wajib default tgl sistem; Status default AKTIF; User/Cari kosong; tab default Berwujud) |
| Tab | Berwujud / Tidak Berwujud — ganti tab reload list; filter form tetap |
| Reset | Cabang → **home**; posisi → tgl sistem; status → AKTIF; user/q → kosong; tab **tidak** di-reset; lalu load |
| URL sync | Wajib `cabang=001\|000` + `tab=berwujud\|tidak-berwujud` (atau setara runtime). Filter posisi/status/user/q: bila belum kebiasaan sync → cukup `cabang`+`tab` dulu (§18.2) |
| Dimensi data | **Home user pembuat dokumen** (§17.3). Mode **`000`** = semua dalam scope ML |
| Kolom Cabang | Mode **`000`** → tampil; satu `00X` → boleh hide |
| Detail / jadwal | **Tidak** ada detail route — modal Jadwal load by **id** dokumen (jangan gate fetch dengan `cabang=`). Kembali ke list bawa return query |
| Export Excel / PDF | Meta: `Cabang: 001\|000` + posisi + jenis tab + status (+ user/q bila aktif) |
| Filename | `laporan-inventaris-{posisi}-{jenis}-{001\|000}.{xlsx\|pdf}` |
| Di luar §19.5 | Prefs kolom INVENTARIS / rumus amor / proses `/pembukuan/inventaris` — tidak diubah |

### 19.6 Laporan BDD (`/pelaporan/bdd`) — terkunci v0.21

Runtime sekarang: `Posisi Tanggal | Status | User | Cari | Cari/Reset` (+ Export); modal Jadwal. Pixel = pola Inventaris **tanpa** tab jenis.

| Topik | Keputusan |
| --- | --- |
| Route / menu | `/pelaporan/bdd` · `LAPORAN_BDD` · kelas **TERBATAS** |
| Urutan filter | **Cabang** → **Posisi Tanggal** → **Status** → **User** → **Cari** → **Cari / Reset** |
| Filter non-cabang | Sama runtime (default posisi tgl sistem; status AKTIF; user/q kosong) |
| Reset | Cabang → **home**; posisi → tgl sistem; status → AKTIF; user/q → kosong; lalu load |
| URL sync | Wajib `cabang=001\|000`. Filter posisi/status/user/q: §18.2 (cukup `cabang=` dulu bila belum kebiasaan) |
| Dimensi data | **Sama Inventaris** — home user pembuat dokumen (§17.3) |
| Kolom Cabang | Mode **`000`** → tampil; satu `00X` → boleh hide |
| Detail / jadwal | Modal Jadwal by **id**; tanpa detail route; return query dari list |
| Export Excel / PDF | Meta: `Cabang: 001\|000` + posisi + status (+ user/q bila aktif) |
| Filename | `laporan-bdd-{posisi}-{001\|000}.{xlsx\|pdf}` |
| Di luar §19.6 | Prefs kolom BDD / proses `/pembukuan/bdd` — tidak diubah |

### 19.7 Rincian ABA (`/pembukuan/rincian-aba`) — terkunci v0.21

Runtime sekarang: tab Tabungan / Giro / Deposito · `Status` (+ `Balance` hanya Deposito) · `Cari` · `Muat ulang` · Export; aksi Bunga / Perpanjang. **Bukan** laporan TERBATAS — list operasional ber-scope (§17.5). Pixel menambah Cabang + Reset + mutasi home-only.

| Topik | Keputusan |
| --- | --- |
| Route / menu | `/pembukuan/rincian-aba` · `PEMBUKUAN_RINCIAN_ABA` |
| Urutan filter | **Cabang** → **Status** → **[Balance]** (tab Deposito saja) → **Cari** → **Muat ulang** → **Reset** |
| Tab | `tabungan` \| `giro` \| `deposito` — query `?tab=` tetap; ganti tab tidak mengosongkan Cabang |
| Cap cabang kartu | **Home user** saat buka/penempatan (via Ledger Lokal). Tag dropdown baris LL **tetap bebas**; kartu ABA **tidak** ikut ganti tag |
| Mutasi | Filter = **home** → full ctrl seperti runtime sekarang. Kartu **≠ home** (termasuk saat mode `000`) → **view-only** (tombol Bunga / Perpanjang / aksi lain **hilang atau disabled**). Pencairan / buka untuk kartu non-home via LL **ditolak** |
| Mode `000` | Lihat semua dalam scope ML; kolom **Cabang** di baris; aksi **per baris** (hanya home) |
| Filter satu `00X` ≠ home | Semua baris di slice itu view-only |
| Reset | Cabang → **home**; Status/Balance/Cari → default existing; **tab tidak** di-reset; lalu muat ulang |
| URL sync | Wajib `cabang=001\|000` + `tab=` (sudah ada). Status/balance/q: §18.2 |
| Export | Ikuti filter aktif (termasuk baris non-home yang terlihat). Meta: `Cabang: 001\|000` (+ status/balance/q bila aktif) |
| Filename | `rincian-aba-{tabungan\|giro\|deposito}-{001\|000}.{xlsx\|pdf}` |
| Notifikasi Deposito | §17.5 — scope lihat; aksi di layar tetap home-only |
| Di luar §19.7 | Mapping induk Non Tunai Master Transaksi; rumus Balance; alur field LL penempatan — tidak diubah kecuali gate mutasi non-home |

### 19.8 Batch laporan sisa — terkunci v0.22

Pola bersama = **§19.0** / **§18**. Filter non-cabang **tidak diubah**. Sisip **Cabang** paling kiri; Reset = home + default existing (kecuali dicatat); mode **`000`** → kolom Cabang; URL wajib `cabang=`; export meta/filename sertakan `{001\|000}`.

| Layar | Route / menu | Dimensi | Urutan filter (Cabang + existing) | Detail / catatan |
| --- | --- | --- | --- | --- |
| Nominatif Kredit | `/pelaporan/nominatif-kredit` · `LAPORAN_NOMINATIF_KREDIT` | Cabang kontrak | **Cabang** → Posisi → Cari → Status → KOL → KOL CIF → Produk → Tgl mulai → outstanding → Terapkan / Reset | Detail `…/:loanContractId` load by id (+ `posisi`); return query bawa `cabang`. Reset **tidak** mengubah Posisi (kebiasaan runtime) |
| Angsuran (JTO/Kolek) | `/pelaporan/angsuran` · `LAPORAN_ANGSURAN` | Cabang kontrak | **Cabang** → Tanggal laporan → (filter tab) → Terapkan / Reset | Tab JTO \| Kolek tetap; = permukaan Collection (§19.9). Filename sertakan tab bila relevan |
| Agunan (laporan) | `/pelaporan/agunan` · `LAPORAN_AGUNAN` | Cabang kontrak | **Cabang** → Cari → Terapkan / Reset | Detail `…/:agunanId` by id; return query |
| Transaksi | `/pelaporan/transaksi` · `LAPORAN_TRANSAKSI` | Tag jurnal `kode_cabang` | **Cabang** → Tanggal → User → Jenis → Cari → Cari / Reset | Detail `…/:kodeTransaksi` by kode; return query. RAK bila tampil → §18.3 |

Filename pola: `laporan-{nama}-{meta_filter}-{001\|000}.{xlsx\|pdf}` (meta = posisi/periode/tab sesuai runtime).

### 19.9 Batch list operasional — terkunci v0.22

Pola filter = **§19.0**. Mutasi = **§17.5**: **home = full ctrl** (tambah/edit/ajukan seperti runtime sekarang); **non-home = view-only** (tombol aksi hilang/disabled). Mode **`000`**: aksi **per baris/dokumen** (hanya home).

| Layar | Route / menu | Dimensi list | Filter | Mutasi |
| --- | --- | --- | --- | --- |
| Kredit | `/proses/kredit` · `KREDIT` | Draft = **home pembuat**; pasca Setuju = **cabang kontrak** | **Cabang** kiri + Cari/status existing | Draft Baru / edit / Setuju path hanya **home** |
| Dropping | `/proses/dropping` · `DROPPING` | Home pembuat / cabang kontrak draft | **Cabang** + list existing | Ajukan / panel otor / Setuju hanya **home** pengaju (§13.8 / §14) |
| Agunan proses | `/proses/agunan` · `AGUNAN` | Cabang kontrak | **Cabang** + Cari existing | Tambah/edit hanya kontrak **home** |
| Collection / JTO | Redirect → `/pelaporan/angsuran` | Cabang kontrak | Ikut **§19.8** Angsuran | **Read-only** (bukan form mutasi) |

URL: wajib `cabang=`; filter/q lain = kebiasaan layar (§18.2). Detail/form load by **id** (jangan gate fetch dengan `cabang=`); tombol kembali bawa return query.

**Di luar §19.9:** Nasabah (BEBAS §16); inbox otorisasi (tanpa filter cabang §14); Jadwal / Pelunasan (pixel Cabang opsional — antrian §19.11).

### 19.10 Laporan Kehadiran CORE (`/pelaporan/kehadiran`) — terkunci v0.22

Belum ada di frontend; spek isi laporan = **EDGE §2.10** (row-by-row, mode hari kerja/kalender, user, status keterangan, Excel). Sesi ini **hanya** mengunci lapisan Cabang di CORE — **bukan** redesign kolom/absensi Edge.

| Topik | Keputusan |
| --- | --- |
| Route / menu | `/pelaporan/kehadiran` · masuk kelas **TERBATAS** `KEHADIRAN` di **Master Laporan** (sudah di daftar §17.3 — centang cabang per user = siapa boleh lihat cabang mana) |
| Dimensi data | **Titik absen** (cabang GPS match §7) — bukan home user |
| Urutan filter | **Cabang** → filter existing EDGE §2.10 (mode tanggal, rentang, user, status, …) → Muat/Terapkan / Reset |
| Pola Cabang | §19.0 / §18 — default home; mode `000` bila ML; kolom Cabang saat `000`; tanpa subtitle/Alert cabang |
| Reset | Cabang → home + default filter non-cabang §2.10 |
| URL | Wajib `cabang=001\|000` (+ param tanggal/user bila diimplementasikan) |
| Export | Excel sesuai filter; meta `Cabang: 001\|000`; filename `laporan-kehadiran-…-{001\|000}.xlsx` |
| Read-only | Laporan — tidak ada mutasi absen di layar ini |
| Di luar §19.10 | Master Kehadiran setup; absensi Edge; face/GPS; kalender pribadi/appeal; Import Absensi — companion EDGE / spek absensi |

### 19.11 Antrian pixel / spek berikutnya

| Item | Status |
| --- | --- |
| Jadwal Angsuran `/proses/jadwal` · Pelunasan `/proses/pelunasan` | Opsional — pola §19.0 bila perlu filter Cabang |
| Pesan UI exact / migrasi nomor / tool tag kosong / multi-Edge | Open §10 |
| Coding runtime Cabang | **Setelah** EDGE |

### 19.12 Laporan Collector CORE — terkunci v0.23

Isi kolom list/detail/export = **EDGE §4.6** (1 row/CIF ≥1 feedback; double-click timeline; Excel/PDF filter-aware). Sesi ini **hanya** lapisan Cabang di CORE. **Edge Collector lapangan tetap company-wide** (tanpa filter cabang).

| Topik | Keputusan |
| --- | --- |
| Route / menu | `/pelaporan/collector` (atau path EDGE yang dipakai) · masuk kelas **TERBATAS** **`LAPORAN_COLLECTOR`** di **Master Laporan** |
| Dimensi data | **Cabang kontrak** — CIF masuk filter `00X` jika punya **≥1 kontrak** dengan `kode_cabang` = `00X` **dan** ≥1 feedback. Multi-kontrak (`001`+`002`) → row muncul di **kedua** filter |
| Grain | Tetap **1 row / CIF** (bukan per feedback / per norek) |
| Urutan filter | **Cabang** → filter existing EDGE §4.6 (periode, nama/CIF, submitter, …) → Muat/Terapkan / Reset |
| Pola Cabang | §19.0 / §18 — default home; mode `000` hanya jika ML punya `000`; tanpa subtitle/Alert cabang |
| Mode `000` | Semua CIF ber-feedback yang punya ≥1 kontrak di **salah satu** cabang dalam scope ML; kolom **Cabang** tampil — isi **gabung** kode kontrak terkait (urut naik, mis. `001, 002`) |
| Reset | Cabang → home + default filter non-cabang §4.6 |
| URL | Wajib `cabang=001\|000` (+ param filter lain bila diimplementasikan) |
| Detail | Load by CIF/id; jangan gate fetch dengan `cabang=`; kembali bawa return query; timeline = **semua** feedback CIF |
| Export | Meta `Cabang: 001\|000`; filename `laporan-collector-…-{001\|000}.{xlsx\|pdf}` |
| Read-only | Laporan — tidak ada mutasi feedback di layar ini |
| Di luar §19.12 | Pool/feedback/Gmap/Angsuran/Pantau Edge; Master Collector filter tunggak/KOL — tetap EDGE §4 (company-wide) |

---

## 100. Riwayat versi

| Ver | Tanggal | Ringkas |
| --- | --- | --- |
| 0.1 | 2026-11-17 | Stub: kunci lisensi tambah cabang sekali pakai + lokasi di CORE |
| 0.2 | 2026-11-17 | Kunci domain: kode cabang auto `001+`; COA per cabang; RAK leaf+dropdown+pasangan 1xxxxx/2xxxxx; gate RAK → blok transaksi & EOD; neraca no-minus + filter cabang/konsolidasi + eliminasi; rekening `{CAB}{PREFIX}{YYYYY}`; kontrak `XXXX/KODE/CAB/YYYY`; prefix boleh kosong & sama semua cabang |
| 0.3 | 2026-11-18 | User home cabang (1:1, SA reassign, migrasi `001`); Kehadiran per cabang (jam+lat/lng+radius); absen any-office + catat titik match + jam dari titik absen; overlap → nearest / kode kecil; Denah Origin = nearest Kehadiran (tie-break kode kecil); push semua titik ke Edge; inventaris dampak full CORE (§9); transaksi/jurnal RAK detail **ditunda** |
| 0.4 | 2026-11-18 | Pisah concern: Lisensi BRANCH **murni redeem**; **Master Operasional → Cabang** untuk nama/aktif/nonaktif; redeem → +slot kode auto NONAKTIF nama kosong; aktif hanya jika ber-nama; rename boleh sampai ada jurnal lalu terkunci; nonaktif blok jurnal+absen; aktifkan lagi boleh; `001` tidak boleh nonaktif; user home di cabang nonaktif → login ditolak; kontrak existing read-only |
| 0.5 | 2026-11-18 | **COA model:** satu pohon + tag jurnal **`kode_cabang`** (bukan gandakan leaf / bukan UUID unit); cabang baru aktif = wajib RAK saja; Master Teller = semua leaf; rename kunci by jurnal bertag; backfill nomor arah `001` (migrasi sistem = sesi lain); kerangka **§13** resolve transaksi per menu; isolasi+laporan digabung nanti |
| 0.6 | 2026-11-18 | **§13.1 Setoran** + **§13.2 Penarikan** terkunci (home × norek; 2/4 baris + konvensi RAK); rename spek **Master Transaksi** (runtime `MASTER_TRANSAKSI`; “Master Teller” usang); antrian berikutnya = Pemindahbukuan |
| 0.7 | 2026-11-18 | **§13.3 Pemindahbukuan** terkunci (tag norek sumber×tujuan; home teller hanya di `created_by`; 2/4 baris + RAK); prinsip header user posting; antrian berikutnya = Pendapatan + Biaya |
| 0.8 | 2026-11-18 | **§13.4 Pendapatan** + **§13.5 Biaya**: rezim TUNAI/TRANSFER (uang=home) vs TITIPAN (tag norek bebas seperti PB; home=`created_by`); P/L = leaf + dropdown cabang; analogi PB untuk channel titipan; antrian berikutnya = Ledger Lokal |
| 0.9 | 2026-11-18 | **§13.6 Ledger Lokal**: M:M leaf+dropdown cabang; RAK auto net-per-cabang; larang Titipan & leaf RAK manual; default cabang=home; preview wajib; antrian berikutnya = Reversal |
| 0.10 | 2026-11-18 | **§13.7 Reversal**: mirror penuh (tag+RAK); hanya pengaju asal; semua jenis via input kode; cabang tidak dipilih ulang; antrian berikutnya = Pelunasan dipercepat |
| 0.11 | 2026-11-18 | **§13.8 Dropping**: cabang kontrak=home pengaju; nomor+tag saat Setuju; tanpa RAK. **§5** seq `XXXX`/`YYYYY` **global**. **§14** Hak/Limit otor per cabang (`000`=fast-input; cek=home pengaju). **§15** inventaris Pengaturan/Master/Admin Kredit sebelum laporan. Antrian berikutnya = Pelunasan dipercepat |
| 0.12 | 2026-11-18 | **§13.9 Pelunasan dipercepat**: tag semua jurnal = cabang kontrak; tanpa RAK; channel TITIPAN; PPKA+Pair2 tetap di alur; otor §14 home pengaju; lookup global; **tidak dapat reverse** (pengecualian §13.7). Antrian berikutnya = EOD |
| 0.13 | 2026-11-18 | **§13.10 Kas Kasanah**: tag kedua sisi = home teller; tanpa RAK / tanpa lintas; otor §14 + limit `KAS_KASANAH`; reverse mirror §13.7. Revisi Khasanah per cabang: satu leaf tercentang; saldo UI/gate = slice home teller; mapping per user dihapus; leaf diblok di transaksi lain. Antrian berikutnya = Manual Debet → EOD |
| 0.14 | 2026-11-18 | **§13.11** EOD closeout lunas alami (semua jadwal PAID → PAID_OFF; `saldo_berjalan=0`; titipan boleh sisa; PPKA+Pair2). Policy `PAID_OFF`: tolak uang masuk / izinkan uang keluar titipan. **Manual Debet = wipe** (CORE). Antrian berikutnya = tag EOD sisa + CIF/isolasi/closing |
| 0.15 | 2026-11-19 | **§13.12** EOD tag + gate: pra = RAK/COA lalu Gate A (null/blank tag di mana pun; pesan N + earliest `business_date`); pasca pipeline = Gate B neraca per cabang + Gate C konsolidasi; matriks tag (kontrak / home pengaju / §13.x); SOD pour per tag; header SISTEM; trx tidak diblok karena tag kosong. Antrian berikutnya = CIF + Master Laporan |
| 0.16 | 2026-11-19 | **§16 CIF** company-wide (list semua; tambah/edit bebas; kredit/norek = home; KOL CIF agregat tanpa ubah rumus). **§17 Master Laporan** (`MASTER_LAPORAN`, SA only; `000`/persistensi = §14; default/migrasi HOME; SA innate `000` + auto cabang baru). Scope satu untuk list operasional + laporan TERBATAS; BEBAS = nasabah saja; Kehadiran = titik absen; filter default home / fallback kode terkecil; scope kosong = kosong. Antrian berikutnya = pixel UI filter laporan + sync EDGE Kehadiran |
| 0.17 | 2026-11-19 | **§18** kerangka filter UI: dropdown satu `00X` atau Keseluruhan/Semua Cabang (hanya jika `000`); tanpa gabungan parsial; `000`/Keseluruhan paling atas; label angka saja; default home; load = pola Neraca; URL `cabang=`; RAK eliminasi §4 pada Keseluruhan bila laporan menampilkan RAK; pesan scope kosong; header+export+list operasional ikut. Sync urutan `000` atas di §14/§17. Antrian berikutnya = pixel per layar atau sync EDGE Kehadiran |
| 0.18 | 2026-11-19 | **§19.1** pixel Laporan Jurnal: filter `Cabang \| Range \| Muat \| Reset`; label `Cabang`; tanpa subtitle/Alert cabang; Reset → home + range tgl sistem; URL `cabang`+`from`+`to`; export meta kiri atas `Cabang:` + Periode; filename `laporan-jurnal-{from}_{to}-{001\|KESELURUHAN}.{ext}`. Antrian berikutnya = pixel Neraca / LR / BB atau sync EDGE Kehadiran |
| 0.19 | 2026-11-19 | **§19.2–§19.4** pixel Neraca (+ detail), Laba Rugi (+ detail), Buku Besar: pola Cabang di depan; tanpa subtitle/Alert cabang; Reset → home; URL penuh; export meta semua filter; filename detail dengan kode cabang/KESELURUHAN. Antrian berikutnya = pixel operasional lain atau sync EDGE Kehadiran |
| 0.20 | 2026-11-20 | **§18** revisi: mode semua = **`000`** di UI/URL/export/filename (ganti Keseluruhan/Semua Cabang/KESELURUHAN); kontrol Cabang **selalu tampil**; Cabang = filter AND; kolom Cabang saat mode `000`. **§19.0** pola bersama operasional + sync §19.1–§19.4 ke `000`. Antrian berikutnya = pixel Inventaris + BDD |
| 0.21 | 2026-11-20 | **§19.5–§19.6** pixel Inventaris + BDD (dimensi **home pembuat**; slot Cabang kiri; mode `000` kolom Cabang; modal jadwal by id). **§17.3** dimensi Inv/BDD + ABA. **§17.5** + **§19.7** Rincian ABA: scope ML; cap kartu = home; LL tag bebas; non-home view-only; notifikasi Deposito dalam scope. Antrian berikutnya = Nominatif/dll. atau sync EDGE Kehadiran |
| 0.22 | 2026-11-20 | **§19.8–§19.10** batch pixel: Nominatif/Angsuran/Agunan/Transaksi; list Kredit/Dropping/Agunan (home full / non-home view); Collection = Angsuran; Kehadiran CORE (titik absen; ML `KEHADIRAN`; lapisan Cabang saja). Draft kredit = home pembuat. Antrian = Jadwal/Pelunasan opsional + open §10 |
| 0.22.1 | 2026-11-20 | Sync spek Persediaan: §17.3 TERBATAS + dimensi laporan **`PERSEDIAAN`** (home pembuat); companion `BLUEPRINT-PERSEDIAAN-XENTRIX.md`. Domain pixel tetap v0.22 |
| 0.23 | 2026-11-20 | **§19.12** Laporan Collector TERBATAS (`LAPORAN_COLLECTOR`; dimensi cabang kontrak; multi-kontrak = row di tiap `00X`; kolom `000` gabung kode; Edge pool tetap company-wide). Pointer sync Kehadiran/Absensi → EDGE **§2.14**. Antrian MD = HQ |
| 0.24 | 2026-12-10 | **§13.6** urutan RAK Ledger Lokal: sisip per blok cabang (neto>0 → user+Cr RAK; neto<0 → Dr RAK+user) agar konsolidasi terbaca Dr–Cr beruntun; sisi/akun RAK tidak berubah |
| 0.25 | 2026-12-26 | **RAK lawan:** lintas cabang memakai leaf RAK unit lawan (bukan RAK sendiri); Debet RAK selalu 1xxxxx, Kredit RAK selalu 2xxxxx; Ledger Lokal pairwise; neraca hide-own; eliminasi konsolidasi = keranjang semua RAK aktiva vs passiva |
