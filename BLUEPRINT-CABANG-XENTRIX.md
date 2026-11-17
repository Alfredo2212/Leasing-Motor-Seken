# Blueprint — Cabang (Xentrix CORE)

> **Status:** Domain **v0.2** — lisensi + COA per cabang + RAK + penomoran terkunci; coding **setelah** EDGE  
> **Tanggal:** 17 November 2026  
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
| 7 | Nonaktif cabang | Slot / kode **tidak** bisa dipakai ulang (bukan refund) |
| 8 | Input di mana | **Pengaturan → Lisensi → tab BRANCH** (tab nampak; isi hanya jika CORE UNLOCKED) |
| 9 | Trial | **Tidak ada** trial untuk penambahan cabang |
| 10 | Urutan kerja | Coding Cabang **setelah** coding+uji EDGE |

---

## 1. Keputusan terkunci — master cabang & kode cabang

| No | Topik | Keputusan |
| --- | --- | --- |
| 11 | Saat redeem `BRANCH-…` | User **wajib isi nama cabang** (label bebas). **Kode cabang digenerate otomatis** — bukan input manual |
| 12 | Format kode cabang | **3 digit numerik**, zero-padded |
| 13 | Pusat | Kode cabang pusat **selalu `001`** (seed bersama Lisensi CORE / MVP) |
| 14 | Cabang tambahan | Penomoran otomatis berikutnya: `002`, `003`, … per slot lisensi yang berhasil di-redeem |
| 15 | Yang boleh diubah | **Nama/label** cabang (setelah dibuat). **Kode cabang tidak berubah** setelah terbit |
| 16 | Urutan di UI lisensi | Input kode lisensi `BRANCH-…` → isi **nama cabang** → sistem assign `kode_cabang` otomatis → cabang aktif |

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

### 3.2 Contoh jurnal lintas cabang (PB titipan)

PB saldo titipan dari rekening **cabang 1** ke rekening **cabang 2**:

| Akun | Dr | Cr |
| --- | ---: | ---: |
| Titipan nasabah cab 1 | ✓ | |
| RAK cab 1 | | ✓ |
| RAK cab 2 | ✓ | |
| Titipan nasabah cab 2 | | ✓ |

(Posisi RAK aktiva vs passiva pada posting mengikuti aturan neraca §5 — saldo RAK tidak ditampilkan negatif.)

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
- Cab 2 **piutang dari sudut pusat** (pusat berhutang / cab 2 berpiutang ke pusat — sesuai arah saldo) → isi di **posisi 1xxxxx**; sisi lawan nol.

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
| 53 | `YYYYY` | Sequence **5 digit** — digenerate sistem (detail seq per-cabang vs global = open implementasi, default usulan: **per cabang** agar tidak bentrok visual) |
| 54 | Bukan opsi | Prefix **tidak** beda per cabang. Yang membedakan kantor = **kode cabang** saja |
| 55 | Contoh | Cab `002`, prefix `01`, seq `17` → `0020100017`. Prefix kosong → `00200017` |

### 5.2 Nomor kontrak

| No | Topik | Keputusan |
| --- | --- | --- |
| 56 | Pola | **`XXXX/{KODE}/{KODE_CABANG}/YYYY`** |
| 57 | `XXXX` | Sequence 4 digit |
| 58 | `{KODE}` | Kode tengah dari Setting → Penomoran (seed `KRD`) |
| 59 | `{KODE_CABANG}` | 3 digit cabang kontrak (`001` pusat, …) |
| 60 | `YYYY` | Tahun kalender server saat Setuju |
| 61 | Contoh | `0001/KRD/001/2026` (pusat); `0012/KRD/002/2026` (cabang 2) |

### 5.3 Di mana diatur

| No | Topik | Keputusan |
| --- | --- | --- |
| 62 | Kode cabang | **Bukan** di Setting → Penomoran. Terbit otomatis saat **tambah cabang di tab Lisensi BRANCH** |
| 63 | Setting Penomoran | Tetap: (1) kode tengah kontrak; (2) prefix rekening (opsional/boleh kosong). Preview harus menampilkan slot `{KODE_CABANG}` |

---

## 6. Open (belum dikunci)

- Isolasi data antar cabang (user login terikat cabang mana; boleh lihat lintas cabang?)
- Cara teknis gandakan COA leaf vs dimensi cabang di jurnal
- Sequence rekening/kontrak: tegas **per cabang** vs global (usulan default: per cabang untuk rekening)
- Engine lengkap semua transaksi lintas cabang selain PB titipan
- Pesan UI exact string saat kuota BRANCH habis / kode invalid / RAK belum lengkap
- Interaksi cabang × Edge (satu CORE satu Edge tetap vs multi-Edge)
- Nonaktif cabang: syarat saldo RAK harus nol dulu?
- Migrasi instalasi MVP lama (rekening/kontrak tanpa `KODE_CABANG`) → backfill `001`

---

## 7. Ringkas dampak ke CORE (pointer)

| CORE topik | Dampak Cabang |
| --- | --- |
| §0 no.22 kontrak | Jadi `XXXX/{KODE}/{KODE_CABANG}/YYYY` |
| §0 no.22a rekening | Jadi `{KODE_CABANG}{PREFIX}{YYYYY}`; prefix boleh kosong |
| §0 no.22b penomoran | Prefix tetap global; kode cabang dari lisensi BRANCH |
| §0 no.36 / COA | COA per cabang; RAK 2 leaf/cabang; gate transaksi+EOD |
| Neraca | Filter cabang \| konsolidasi; RAK no-minus + eliminasi |

Detail coding & migrasi = fase setelah EDGE.

---

## 100. Riwayat versi

| Ver | Tanggal | Ringkas |
| --- | --- | --- |
| 0.1 | 2026-11-17 | Stub: kunci lisensi tambah cabang sekali pakai + lokasi di CORE |
| 0.2 | 2026-11-17 | Kunci domain: kode cabang auto `001+`; COA per cabang; RAK leaf+dropdown+pasangan 1xxxxx/2xxxxx; gate RAK → blok transaksi & EOD; neraca no-minus + filter cabang/konsolidasi + eliminasi; rekening `{CAB}{PREFIX}{YYYYY}`; kontrak `XXXX/KODE/CAB/YYYY`; prefix boleh kosong & sama semua cabang |
