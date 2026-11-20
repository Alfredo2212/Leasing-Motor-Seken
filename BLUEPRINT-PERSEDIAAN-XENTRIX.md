# Blueprint — Persediaan (Xentrix CORE)

> **Status:** Spek **terkunci v0.1** — siap acuan coding; **belum diimplementasi**  
> **Tanggal:** 20 November 2026  
> **Induk:** Modul pembukuan di **Xentrix CORE**  
> **Companion:** `BLUEPRINT-CORE-XENTRIX.md` · `BLUEPRINT-CABANG-XENTRIX.md`  
> **Playbook coding:** `PLAYBOOK-IMPLEMENTASI-XENTRIX.md` (Section 9 — boleh paralel EDGE; harden cabang di Section 13–15)  
> **Acuan track runtime:** Pembukuan Inventaris (menu, Master COA induk, jurnal Dr/Cr, otor, laporan TERBATAS) — **bukan** copy 1:1 (lihat §8)

---

## 0. Keputusan terkunci (ringkas)

| No | Topik | Keputusan |
| --- | --- | --- |
| 1 | Parent menu | **Pembukuan** |
| 2 | Child menu | **Persediaan** · `menu_code` **`PEMBUKUAN_PERSEDIAAN`** · path **`/pembukuan/persediaan`** |
| 3 | UI | Satu halaman, **2 tab**: **Kendaraan** · **Lainnya** |
| 4 | Hak otor | **Satu** hak baru: **`OTOR_PERSEDIAAN`** (label UI: **Otorisasi Persediaan**) — dipakai pengkinian Kendaraan, pengkinian Lainnya, dan convert → Agunan |
| 5 | Limit nominal | **Tidak ada** — create **selalu langsung** (tanpa otor) |
| 6 | Create | **Tanpa otor** + jurnal Dr/Cr langsung |
| 7 | Edit / pengkinian | **Wajib otor** `OTOR_PERSEDIAAN` (pola snapshot seperti pengkinian Agunan) |
| 8 | COA create | User pilih **Debet** + **Kredit** (mirip Inventaris Pair 1; **tanpa** Pair 2 / amortisasi) |
| 9 | COA setelah create | **Terkunci** — pengkinian **tidak** memilih COA ulang |
| 10 | Pengkinian harga | Δ harga → jurnal penyesuaian otomatis ke **leaf COA yang sama** (Dr/Cr create) |
| 11 | Convert Kendaraan → Agunan | **One-way**; wajib pilih **kontrak kredit**; isi ulang **nilai taksasi** di form convert; jurnal keluar: **Cr** leaf Persediaan (sama) / **Dr** leaf **user pilih** di form convert; setelah Setuju Persediaan keluar stok aktif |
| 12 | Balik Agunan → Persediaan | **Dilarang** |
| 13 | Nilai taksasi di Persediaan | **Tidak ada** — hanya diminta saat convert → Agunan |
| 14 | Link kredit di Persediaan | **Tidak** — baru terikat kredit saat convert |
| 15 | Laporan | **`LAPORAN_PERSEDIAAN`** · `/pelaporan/persediaan` |
| 16 | Master Laporan | Kelas **TERBATAS** — kunci **`PERSEDIAAN`** (SA centang cabang per user) |
| 17 | Cabang (saat hidup) | Tag jurnal = **home pengaju**; mutasi = home record; otor kandidat = hak di home pengaju; laporan filter = scope ML + dimensi home pembuat (selaras Inventaris) |
| 18 | Runtime hari ini | Single office `001` sampai coding Cabang |

---

## 1. Posisi bisnis

| Modul | Fungsi | Neraca? | Ikat kredit? |
| --- | --- | --- | --- |
| **Persediaan** | Stok aset milik unit (motor / barang lain) sebelum jadi jaminan | Ya | Belum |
| **Agunan** | Jaminan terikat kontrak | Tidak (katalog) | Ya |
| **Inventaris** | Aset tetap + amortisasi Pair1/Pair2 | Ya + amor EOD | Tidak |

Alur Kendaraan:

```text
Create Persediaan Kendaraan
  → Dr Persediaan / Cr (user) = harga
  → [opsional] pengkinian field/harga (otor; Δ harga ke COA sama)
  → Jadikan Agunan (otor): pilih kontrak + nilai taksasi + Dr keluar
       → Cr Persediaan (leaf sama) / Dr (user)
       → Agunan baru terikat kontrak
       → Persediaan status terminal (keluar list aktif)
  ✗ tidak bisa balik ke Persediaan
```

COA seed sudah punya induk `192000` / `192100` PERSEDIAAN (+ leaf contoh) — kandidat Master induk.

---

## 2. Menu, hak, master

| Item | Nilai |
| --- | --- |
| Menu transaksi | `PEMBUKUAN_PERSEDIAAN` → Pembukuan / Persediaan |
| Menu laporan | `LAPORAN_PERSEDIAAN` → Pelaporan / Laporan Persediaan |
| Hak | `OTOR_PERSEDIAAN` di Setting → Hak Otorisasi |
| Master COA | **Master Pembukuan → Persediaan**: induk L2–L4 untuk **Kendaraan** dan **Lainnya** (boleh sama atau beda) |
| Gate | Induk belum di-set → blok + pesan COA belum diatur (pola Inventaris) |
| Create Debet | Leaf di bawah induk jenis tab |
| Create Kredit | Leaf bebas (ikuti exclude yang dipakai Inventaris bila relevan) |

---

## 3. Tab Kendaraan

### 3.1 Field

**Katalog kendaraan** = Agunan (semua optional di create, selaras §0 no.35 CORE / Agunan sekarang):

- Jenis kendaraan, Merk, Tipe, Tahun, No polisi, Warna, No mesin, No rangka  
- STNK (nomor, berlaku mulai, s.d.)  
- BPKB (atas nama, nomor, tanggal, pemilik)  
- Keterangan, Foto  

**Tidak ada di Persediaan:** `loanContractId`, `nilaiTaksasi`.

**Akuntansi (wajib create):**

| Field | Keterangan |
| --- | --- |
| `harga` | Nilai buku / harga catat |
| `coaDebetId` | Leaf Dr (biasanya di bawah induk Persediaan) |
| `coaKreditId` | Leaf Cr (user pilih) |
| `kodeCabang` | Tag jurnal = home pengaju (nanti) |
| `status` | `AKTIF` → `DIPINDAHKAN_AGUNAN` (terminal) |

### 3.2 Lifecycle

| Aksi | Otor? | Efek GL / data |
| --- | --- | --- |
| **Create** | Tidak | Jurnal Dr Debet / Cr Kredit = `harga`; status `AKTIF`; COA **di-set sekali** |
| **Pengkinian** (field kendaraan, foto, **atau harga**) | Ya `OTOR_PERSEDIAAN` | Live tidak berubah sampai Setuju. **COA tidak dipilih ulang.** Jika harga berubah: jurnal penyesuaian **Δ** ke **leaf create yang sama** |
| **Jadikan Agunan** | Ya `OTOR_PERSEDIAAN` | Form: wajib **kontrak kredit** + **nilai taksasi** (isi ulang) + pilih **COA Dr keluar**. Setelah Setuju: (1) jurnal **Cr** leaf Persediaan create / **Dr** leaf form; (2) buat Agunan terikat kontrak (copy field+foto + taksasi); (3) Persediaan → `DIPINDAHKAN_AGUNAN` / keluar list aktif. One-way |

---

## 4. Tab Lainnya

| Field | Aturan |
| --- | --- |
| Nama | Wajib |
| Kuantitas | Wajib — **pencatatan saja** (tidak mengalikan harga) |
| Keterangan | Opsional |
| Harga | Wajib = **harga total** |
| COA Debet / Kredit | Wajib di create; **terkunci** setelahnya |

| Aksi | Otor? |
| --- | --- |
| Create | Tidak + jurnal Dr/Cr |
| Pengkinian (nama/qty/ket/harga) | Ya `OTOR_PERSEDIAAN`; Δ harga → COA sama; **tidak** pilih COA ulang |

Tidak ada convert ke Agunan.

---

## 5. Otorisasi

| Peristiwa | Jenis hak | Catatan |
| --- | --- | --- |
| Create (kedua tab) | — | Langsung |
| Pengkinian field / harga | `OTOR_PERSEDIAAN` | Snapshot + assignee MEJA/REMOTE (pola pengkinian / otor transaksi yang sudah ada) |
| Convert → Agunan | `OTOR_PERSEDIAAN` | Termasuk jurnal keluar + create Agunan di satu putusan Setuju |
| Agunan setelah convert | `PENGKINIAN_DATA` | Ikut aturan Agunan biasa |

Satu hak menutup **kedua tab** + convert.

---

## 6. Laporan & Master Laporan

| Item | Keputusan |
| --- | --- |
| Menu | `LAPORAN_PERSEDIAAN` |
| Kelas ML | **TERBATAS** — kunci **`PERSEDIAAN`** di Master → Master Laporan |
| Scope | SA centang cabang per user → user boleh lihat cabang mana saja (pola Inventaris/Agunan) |
| Dimensi filter | **Home user pembuat** dokumen (selaras Inventaris / tag jurnal = home pengaju) |
| Filter UI | §18 Cabang (`00X` / `000` jika ada di scope) |

Kunci TERBATAS `PERSEDIAAN` **sudah** di `BLUEPRINT-CABANG-XENTRIX.md` §17.3 (sync v0.22.1). Coding pixel/filter → `PLAYBOOK-IMPLEMENTASI-XENTRIX.md` Section 9 + 15.14.

---

## 7. Multi-cabang (arah)

| Aspek | Aturan |
| --- | --- |
| Kepemilikan baris | `kode_cabang` = home pengaju saat create |
| Tag jurnal | Semua baris jurnal Persediaan bertag cabang itu |
| Mutasi | Hanya home = cabang record (+ menu) |
| Otor kandidat | Punya `OTOR_PERSEDIAAN` di home pengaju (Cabang §14) |
| Convert | Agunan hasil = terikat kontrak → cabang kontrak; inventaris stok keluar di cabang home Persediaan |

Satu pohon COA + tag `kode_cabang` — tidak gandakan leaf.

---

## 8. Bandingkan dengan track Inventaris

Persediaan **hampir sama track-nya** dengan Inventaris di lapisan: parent Pembukuan, Master induk COA, user pilih Dr/Cr, jurnal ke neraca, menu laporan TERBATAS + Master Laporan, tag cabang = home pengaju.

### 8.1 Yang sama / hampir sama

| Aspek | Inventaris | Persediaan |
| --- | --- | --- |
| Parent sidebar | Pembukuan | Pembukuan |
| Master induk COA | Master Pembukuan → Inventaris | Master Pembukuan → Persediaan |
| User pilih Dr/Cr saat create | Ya (Pair 1 + Pair 2) | Ya (**hanya Pair masuk** Dr/Cr) |
| Posting neraca | Ya | Ya |
| Gate “COA Belum diatur” | Ya | Ya |
| Tag cabang / laporan | Home pengaju / home pembuat | Sama arah |
| Menu laporan + ML TERBATAS | `LAPORAN_INVENTARIS` | `LAPORAN_PERSEDIAAN` |

### 8.2 Yang beda (spill)

| Aspek | Inventaris | Persediaan |
| --- | --- | --- |
| Tujuan bisnis | Aset tetap dipakai operasional | **Stok** sebelum jadi agunan / barang dagangan |
| COA pairs | **4 leaf** (Pair1 akuisisi + Pair2 amortisasi EOD) | **2 leaf** saja (masuk); keluar convert = Cr sama + Dr baru |
| Amortisasi / Pair 2 / EOD amor | Ada | **Tidak ada** |
| Edit setelah aktif | **Tidak** (hanya penyelesaian/settle) | **Ya** — pengkinian field + harga |
| Create otor | Bisa **overlimit** → `OTOR_TRANSAKSI` + limit `INVENTARIS` | **Tidak pernah** — tanpa limit |
| Hak khusus | Tidak (reuse `OTOR_TRANSAKSI`) | **`OTOR_PERSEDIAAN`** |
| Field domain | Jenis BERWUJUD/TIDAK_BERWUJUD, jangka waktu, amor mulai, keterangan, nominal | Tab Kendaraan ≈ **Agunan** + harga; Tab Lainnya = nama/qty/ket/harga |
| Link Agunan / kredit | Tidak | Kendaraan → **convert one-way** ke Agunan (wajib kontrak + taksasi) |
| Nilai taksasi | N/A | Hanya di form convert |
| Penyelesaian / settle | Ada (SELESAI + jurnal settle) | Diganti **convert keluar** (Kendaraan) atau pengkinian saja (Lainnya) |
| Pengkinian harga | N/A (tidak edit) | Δ otomatis ke **COA create yang sama**; **tidak** pilih COA ulang |

---

## 9. Deliverable coding (urutan kasar)

1. `MenuCodes` / catalog / AppShell: `PEMBUKUAN_PERSEDIAAN` + `LAPORAN_PERSEDIAAN`  
2. `HakOtorisasiCodes`: `OTOR_PERSEDIAAN`  
3. Master Pembukuan: section/tab Persediaan (induk Kendaraan / Lainnya)  
4. Entity + API create/list/pengkinian + jurnal Pair Dr/Cr  
5. Convert Kendaraan → Agunan + jurnal keluar + otor  
6. Halaman laporan + extend Master Laporan TERBATAS `PERSEDIAAN` (saat ML/Cabang hidup; single-office dulu OK)  
7. Bantuan catalog (opsional bersamaan)

**Jangan** bump `app.version` hanya karena spek blueprint.

---

## Riwayat revisi

| Versi | Tanggal | Catatan |
| --- | --- | --- |
| 0.1 | 2026-11-20 | Spek terkunci: menu Pembukuan/Persediaan 2 tab; create tanpa otor; edit/convert otor `OTOR_PERSEDIAAN`; COA set di create saja; pengkinian harga Δ ke COA sama tanpa pilih ulang; convert wajib kontrak + taksasi + Dr user; laporan + ML TERBATAS; banding Inventaris §8 |
