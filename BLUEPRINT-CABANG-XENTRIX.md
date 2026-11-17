# Blueprint — Cabang (Xentrix CORE)

> **Status:** Stub **v0.1** — keputusan terkunci; detail domain menyusul **setelah** blueprint EDGE selesai  
> **Tanggal:** 17 November 2026  
> **Induk:** Fitur cabang hidup **di dalam Xentrix CORE** — **bukan** produk/SKU terpisah (“Xentrix BRANCH” tidak dipakai)  
> **Companion:** `BLUEPRINT-CORE-XENTRIX.md` · `BLUEPRINT-EDGE-XENTRIX.md` · `BLUEPRINT-HQ-XENTRIX.md`

---

## 0. Keputusan terkunci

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
| 10 | Urutan kerja | Detail MD ini dilengkapi **setelah** EDGE MD; coding Cabang **setelah** coding+uji EDGE |

---

## 1. Open (belum diisi)

- Model data cabang / isolasi data antar cabang
- UI master cabang + dampak penomoran / laporan
- Pesan UI saat kuota cabang habis / kode invalid
- Interaksi cabang × Edge (satu CORE satu Edge tetap; multi-cabang vs multi-Edge = open sampai dikunci)

---

## 100. Riwayat versi

| Ver | Tanggal | Ringkas |
| --- | --- | --- |
| 0.1 | 2026-11-17 | Stub: kunci lisensi tambah cabang sekali pakai + lokasi di CORE |
