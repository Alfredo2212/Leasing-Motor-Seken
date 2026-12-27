# Checklist uji manual — semua blueprint Xentrix

> Acuan: `BLUEPRINT-CORE-XENTRIX.md` · `BLUEPRINT-EDGE-XENTRIX.md` · `BLUEPRINT-CABANG-XENTRIX.md` · `BLUEPRINT-PERSEDIAAN-XENTRIX.md` · `BLUEPRINT-HQ-XENTRIX.md` · `PLAYBOOK-IMPLEMENTASI-XENTRIX.md` (1.x–20.x)  
> Lab EDGE 2 PC: [`lab-edge/01-lab-2pc-checklist.md`](./lab-edge/01-lab-2pc-checklist.md)  
> Cara pakai: centang `[x]` setelah lulus. Isi **Catatan** saat uji.  
> Jangan uji item di bagian **Sengaja tidak diuji**.

**Tanggal uji:** ________   **Penguji:** ________   **Versi app:** ________

---

## 0. Prasyarat lab

- [ ] CORE API + UI jalan (`:8080` / `:5173`)
- [ ] Postgres CORE hidup; Flyway ≥ V106
- [ ] Jam OS mendekati **WIB**
- [ ] Login SA berhasil
- [ ] *(untuk EDGE)* PC kedua + Postgres EDGE + UI Edge `:5174` API `:8090`
- [ ] *(untuk Cabang)* sudah ada slot `001` + `002` (lisensi BRANCH)
- [ ] *(untuk HQ)* app `hq/` terpisah, akun **bukan** user CORE

**Lab hijau?** [ ] Ya · Catatan: ________________________________

---

## 1. CORE — happy path kredit (BLUEPRINT-CORE §14.3 + §5)

### 1.1 Master & pengaturan (SA)

- [ ] Pengaturan Penomoran: kode tengah kontrak + prefix rekening
- [ ] Master Parameter hidup
- [ ] Pengaturan Auto Debet
- [ ] Pengaturan JTO + Hari Libur
- [ ] Master Kolektibilitas (KOL 1–5)
- [ ] Pengaturan Pelunasan Dipercepat (mode + penalty %)
- [ ] Buat user non-SA: alokasi **menu** + **hak otorisasi** + **limit**
- [ ] SA tidak bisa nonaktif/hapus diri sendiri
- [ ] Master COA (termasuk flag amortisasi parent bila dipakai)
- [ ] Master Transaksi (Kas Teller, Titipan, Non Tunai, mapping jurnal)
- [ ] Master Kredit (biaya ± Pair 2 + PPKA)

### 1.2 Nasabah & kredit

- [ ] Input nasabah **Perorangan** wizard Step 1–4
- [ ] 1 nasabah boleh banyak kredit
- [ ] Input kredit kendaraan + flat, wajib link nasabah
- [ ] Input agunan terkait **tepat satu** kredit; 1 kredit : banyak agunan
- [ ] Agunan boleh diinput **setelah** kredit ada (bukan gate dropping)
- [ ] Dropping → minta otor → **Setuju**
- [ ] Setelah Setuju: status **ACTIVE** + no. kontrak + rekening + jadwal + KOL=1
- [ ] PPKA awal + jurnal Pair 1 biaya (amor mulai JTO baris 1)

### 1.3 Teller / pembayaran

- [ ] Setoran TUNAI → saldo titipan naik
- [ ] Setoran TRANSFER (pilih leaf bank)
- [ ] Reversal setoran OK (pengaju asal)
- [ ] Pelunasan dipercepat (saldo cukup) → otor → **PAID_OFF** + muntahkan PPKA + sisa amor
- [ ] Menu **Manual Debet tidak ada** (wipe 18.1)

### 1.4 EOD

- [ ] EOD tutup tanggal D sukses
- [ ] Auto debet dari titipan
- [ ] Amortisasi biaya jika D = JTO
- [ ] Tunggak / pour / denda terhitung
- [ ] Update KOL + PPKA + snapshot → tanggal sistem D+1
- [ ] Kontrak semua jadwal PAID → **PAID_OFF** alami; `saldo_berjalan=0`; titipan boleh sisa
- [ ] Setelah PAID_OFF: **tolak uang masuk** titipan; **izinkan uang keluar** titipan

### 1.5 Collection & accounting (tanpa multi-cabang dulu)

- [ ] Layar Angsuran / Collection: tab JTO dan Kolek
- [ ] Laporan Jurnal / Neraca / Laba Rugi / Buku Besar bisa dimuat
- [ ] Inbox/Outbox otorisasi: Setuju / Tolak / Revisi + password

---

## 2. EDGE — lisensi & fondasi (BLUEPRINT-EDGE §0)

### 2.1 Lisensi di CORE (tanpa Edge dulu)

- [ ] Pengaturan → Lisensi: tab **CORE | EDGE | BRANCH**
- [ ] CORE belum UNLOCKED → tab EDGE/BRANCH terlihat tapi **disabled**
- [ ] CORE UNLOCKED, belum Lisensi EDGE → menu Edge di-**hide** (bukan abu-abu):
  - [ ] Pengajuan Kredit → BAP / Foto Agunan / Denah
  - [ ] Master Pengajuan Kr
  - [ ] Master Lainnya → Collector
  - [ ] Otorisasi Email khusus Edge
  - [ ] Master Operasional → Kehadiran + Laporan Kehadiran
  - [ ] Pengaturan user → Menu Edge / Akses Edge
  - [ ] Jadwal Otomatisasi job push/pull Edge
  - [ ] URL Edge / API key / Model AI Foto Agunan
- [ ] Checklist Kredit & Scoring **tetap** muncul (bukan gate EDGE)
- [ ] Redeem Lisensi EDGE → menu di atas muncul sesuai grant user
- [ ] Ganti URL Edge **tidak** butuh lisensi baru

### 2.2 Koneksi + user + wajah (EDGE §0.1–§0.2) — lab 2 PC

- [ ] URL Edge di CORE = `http://IP-Windows:8090` (**bukan** localhost)
- [ ] API key CORE = `EDGE_API_KEY` Edge
- [ ] Firewall Edge: 8090 + 5174 dari LAN
- [ ] User: Akses Edge ON + grant menu `EDGE_*`
- [ ] **Push User** (jadwal / Jalankan sekarang)
- [ ] Login UI Edge sukses
- [ ] Gate **wajah** wajib sebelum aksi (bukan absen)
- [ ] Ubah password / toggle Akses Edge / ubah menu Edge → push segera
- [ ] User nonaktif → tidak bisa login Edge

### 2.3 Lab HP (EDGE §6.4)

- [ ] HP satu Wi-Fi; buka `http://IP-EDGE:5174`
- [ ] Kamera + GPS (catat bila browser blok HTTP insecure origin)

Detail lab: [`lab-edge/01-lab-2pc-checklist.md`](./lab-edge/01-lab-2pc-checklist.md)

---

## 3. EDGE — Absensi (BLUEPRINT-EDGE §2 + Cabang §7 / §2.14)

- [ ] Master Operasional → Kehadiran: jam + lat/lng + radius **per cabang**
- [ ] Absen masuk/pulang di Edge + GPS
- [ ] Absen di cabang mana pun yang match radius (bukan hanya home)
- [ ] Overlap titik → nearest / kode cabang kecil
- [ ] Import Absensi di CORE (5 menit / Tarik sekarang) membawa `kode_cabang` titik
- [ ] Kalender dashboard per user (warna kepatuhan hari kerja)
- [ ] Laporan Kehadiran CORE: filter Cabang = **titik absen** (bukan home user)
- [ ] Mode `000`: kolom Cabang tampil; Reset → home

---

## 4. EDGE — BAP (BLUEPRINT-EDGE §1)

- [ ] Form BAP di Edge: draft → complete (pool foto satu batch)
- [ ] Jam/tanggal ikut server Edge (WIB)
- [ ] CORE **pull** / Tarik sekarang → BAP masuk
- [ ] Laporan BAP di CORE
- [ ] Master Pengajuan Kr (setting cetak) hidup setelah lisensi EDGE
- [ ] Foto Agunan: kelola + PDF grid
- [ ] Model AI: train + cek ulang terjadwal / job

---

## 5. EDGE — Denah (BLUEPRINT-EDGE §3 + Cabang §8)

- [ ] Master Nasabah: lat/lng + foto lokasi (null ≠ 0,0)
- [ ] Menu Denah: slot DOMISILI / KTP / TEMPAT KERJA + flag aktif
- [ ] Origin = **titik Kehadiran terdekat** (tie-break kode kecil)
- [ ] Generate Map + Print PDF
- [ ] Push Denah ke Edge
- [ ] Tanpa kunci Google: menu Denah ter-gate sesuai spek

---

## 6. EDGE — Collector (BLUEPRINT-EDGE §4)

- [ ] Master Lainnya → Collector: pool bersama (bukan assignment per petugas)
- [ ] Default Pantau: Cek NPL ON, X_min=80, W=10 (hari tunggak 80…90)
- [ ] Push pool → Edge: pilih CIF + submit feedback (timestamp = server Edge)
- [ ] Tarik feedback → Laporan Collector CORE (1 row / CIF)
- [ ] Double-click → timeline semua feedback CIF
- [ ] Filter Cabang laporan = **cabang kontrak**; multi-kontrak muncul di kedua `00X`
- [ ] Edge pool **tanpa** filter cabang (company-wide)
- [ ] Gmap di detail CIF Collector
- [ ] Snapshot Angsuran di Edge (read-only)
- [ ] Pantau Cek NPL / Cek Setoran sesuai master ON/OFF

---

## 7. EDGE — Otorisasi Web + Email (BLUEPRINT-EDGE §5)

- [ ] Pengaju minta otor di **CORE** (jenis apa pun yang aktif)
- [ ] Assignee punya `EDGE_OTORISASI` + wajah hari itu
- [ ] Pending muncul di tab Otorisasi Edge (~10 dtk, **bukan** job Jadwal Otomatisasi)
- [ ] Putus di Edge: Setuju / Tolak / Revisi + password; Tolak/Revisi wajib keterangan
- [ ] Loading sampai Core konfirmasi
- [ ] **Cabut** hanya di Core, tidak di Edge
- [ ] Race: putus di Core dulu → Edge dapat “sudah di Core” / Gagal
- [ ] History penuh hanya di Core
- [ ] Email SMTP: request/status × Core/Edge sesuai toggle Master Lainnya

---

## 8. Persediaan (BLUEPRINT-PERSEDIAAN)

### 8.1 Master & create

- [ ] Menu Pembukuan → Persediaan (`/pembukuan/persediaan`) 2 tab: Kendaraan | Lainnya
- [ ] Hak **Otorisasi Persediaan** (`OTOR_PERSEDIAAN`) ada di Setting
- [ ] Master Pembukuan → Persediaan: set induk Kendaraan & Lainnya
- [ ] Induk belum di-set → blok + pesan COA belum diatur
- [ ] Create Kendaraan **tanpa otor** + jurnal Dr/Cr = harga; status AKTIF
- [ ] Create **tidak** minta kontrak / nilai taksasi
- [ ] COA terkunci setelah create (pengkinian tidak pilih COA ulang)
- [ ] Create Lainnya: nama + qty (catat saja, tidak × harga) + harga total + jurnal

### 8.2 Pengkinian & convert

- [ ] Pengkinian field/harga → **wajib otor** `OTOR_PERSEDIAAN`
- [ ] Live tidak berubah sampai Setuju
- [ ] Δ harga → jurnal penyesuaian ke **leaf create yang sama**
- [ ] Convert Kendaraan → Agunan: wajib kontrak + taksasi + COA Dr keluar
- [ ] Setelah Setuju: Cr leaf Persediaan / Dr leaf form; Agunan terbuat; status **DIPINDAHKAN_AGUNAN**; hilang dari list aktif
- [ ] Tidak bisa balik Agunan → Persediaan
- [ ] Tab Lainnya **tidak** punya convert
- [ ] Tidak ada limit nominal / create tidak pernah overlimit

### 8.3 Laporan & cabang

- [ ] Laporan Persediaan; Master Laporan kunci **TERBATAS `PERSEDIAAN`**
- [ ] Filter Cabang = home pembuat; mode `000` kolom Cabang
- [ ] Jurnal Persediaan bertag **home pengaju**
- [ ] Otor kandidat = hak di home pengaju

---

## 9. Cabang — fondasi (BLUEPRINT-CABANG §0–§6)

- [ ] Tab Lisensi BRANCH selalu terlihat; isi hanya setelah CORE UNLOCKED
- [ ] Redeem BRANCH `seat=2` → slot **002** muncul, **NONAKTIF**, nama kosong
- [ ] Redeem `seat=2` lagi ditolak jika 002 sudah ada; `seat=3` menunggu sampai 002 ada
- [ ] Isi nama → boleh **aktif**; aktif hanya jika ber-nama
- [ ] `001` **tidak** boleh nonaktif
- [ ] Rename boleh sampai ada jurnal, lalu terkunci
- [ ] Nonaktif: blok jurnal + absen; user home di cabang nonaktif → **login ditolak**
- [ ] User 1:1 `home_branch`; SA boleh reassign
- [ ] Gate RAK: cabang aktif wajib pasangan leaf RAK; belum lengkap → blok trx + EOD
- [ ] Penomoran: rekening `{CAB}{PREFIX}{YYYYY}`; kontrak `XXXX/KODE/CAB/YYYY`; prefix boleh kosong
- [ ] Preview `{KODE_CABANG}` di Pengaturan Penomoran
- [ ] Nomor lama ter-backfill ke `001`

---

## 10. Cabang — jurnal per menu (BLUEPRINT-CABANG §13)

Uji tiap jenis **same-office (2 baris, tanpa RAK)** dan **lintas (4 baris + RAK)** bila spek menyebut lintas.

### 10.1 Setoran / Penarikan / PB / P&L / LL / Reversal

- [ ] Setoran TUNAI/TRANSFER same-office: 2 baris, tag home=norek
- [ ] Setoran lintas home ≠ norek: 4 baris + RAK lawan (Dr kas home, Cr RAK passiva norek, Dr RAK aktiva home, Cr titipan norek)
- [ ] Penarikan = kebalikan setoran (termasuk RAK)
- [ ] Pemindahbukuan titipan: tag norek sumber×tujuan; 2/4 baris + RAK
- [ ] Pendapatan TUNAI/TRANSFER: uang = home; TITIPAN: tag norek bebas
- [ ] Biaya: pola sama Pendapatan
- [ ] Ledger Lokal: M:M leaf+dropdown cabang; **larang** Titipan & leaf RAK manual; preview wajib
- [ ] Reversal: mirror penuh; hanya pengaju asal; cabang tidak dipilih ulang
- [ ] Mapping belum lengkap → **COA Belum diatur**
- [ ] Cabang norek nonaktif → transaksi ditolak

### 10.2 Dropping / Pelunasan / Kas Kasanah / EOD

- [ ] Dropping Setuju: cabang kontrak = home pengaju; nomor+tag saat Setuju; **tanpa RAK**
- [ ] Pelunasan dipercepat: semua jurnal tag cabang kontrak; tanpa RAK; **tidak dapat reverse**
- [ ] Kas Kasanah: kedua sisi tag home teller; tanpa RAK / tanpa lintas
- [ ] EOD Gate A: jurnal tanpa `kode_cabang` → gagal + pesan N + tanggal earliest
- [ ] EOD Gate B: neraca per cabang
- [ ] EOD Gate C: konsolidasi
- [ ] Histori Manual Debet lama tetap ber-tag (lolos Gate A)
- [ ] Inventaris / BDD / Persediaan jurnal tag **home pengaju**

### 10.3 Hak & limit × cabang (§14)

- [ ] UI hak/limit per `kode_cabang`; `000` = fast-input
- [ ] Runtime cek = **home pengaju**
- [ ] Inbox otorisasi **tanpa** filter cabang
- [ ] `OTOR_PERSEDIAAN` ikut per cabang

---

## 11. Cabang — CIF, Master Laporan, filter UI (§16–§19)

- [ ] Nasabah **company-wide**: list semua; tambah/edit bebas (kelas BEBAS)
- [ ] Kredit/norek baru hanya di **home**
- [ ] KOL CIF agregat (rumus tidak diubah)
- [ ] Master Laporan (SA): TERBATAS vs BEBAS; default HOME; SA innate `000`
- [ ] User TERBATAS tanpa cabang di-centang → data kosong
- [ ] Filter UI: dropdown `001`… + `000` paling atas (jika ML); **bukan** gabungan parsial
- [ ] Default filter = home; URL `cabang=001|000`
- [ ] Mode `000` → kolom Cabang tampil; satu `00X` boleh hide
- [ ] Reset → Cabang kembali **home** + default layar
- [ ] Tidak ada subtitle/alert teks cabang
- [ ] Export meta kiri atas `Cabang: 001|000`; filename mengandung `{001|000}`
- [ ] Detail load by **id** (jangan gagal hanya karena query `cabang=`)
- [ ] Kembali ke list membawa return query

### Pixel layar (satu per satu)

**Laporan**

- [ ] Jurnal — Cabang → Range → Muat → Reset
- [ ] Neraca console + detail aset/kewajiban/modal — RAK hide-own satu cabang; mode `000` **eliminasi RAK**
- [ ] Laba Rugi console + detail pendapatan/beban
- [ ] Buku Besar — Cabang → COA → Range → Muat
- [ ] Inventaris — dimensi home pembuat; tab berwujud/tidak
- [ ] BDD — sama Inventaris tanpa tab jenis
- [ ] Persediaan (laporan)
- [ ] Nominatif Kredit — dimensi cabang kontrak
- [ ] Angsuran JTO/Kolek
- [ ] Agunan (laporan)
- [ ] Transaksi
- [ ] Kehadiran — dimensi **titik absen**
- [ ] Collector — dimensi cabang kontrak; 1 row/CIF

**Operasional (home full / non-home view-only; mode 000 aksi per baris home)**

- [ ] Rincian ABA: kartu ≠ home → Bunga/Perpanjang disabled; LL tag tetap bebas
- [ ] Kredit `/proses/kredit` — draft baru hanya home
- [ ] Dropping — ajukan/Setuju hanya home pengaju
- [ ] Agunan proses — tambah/edit hanya kontrak home

**Opsional / skip**

- [ ] ~~Jadwal `/proses/jadwal` + Pelunasan filter cabang~~ — **skip 15.16**, jangan dianggap wajib

---

## 12. HQ (BLUEPRINT-HQ)

- [ ] Login HQ **terpisah** dari CORE
- [ ] CRUD perusahaan: nama + notes
- [ ] Issue lisensi wajib pilih perusahaan + tempel MID
- [ ] Generate CORE (longgar, boleh berkali-kali)
- [ ] Generate EDGE (longgar)
- [ ] Generate BRANCH: dropdown seat merah (belum) / hijau (sudah); awal hanya `002`
- [ ] Tidak bisa loncat `004` sebelum `003` pernah di-generate
- [ ] Regenerate seat hijau = **baris riwayat baru** (bukan timpa)
- [ ] Token berlaku **~1 jam**; regenerate = token baru
- [ ] **Tidak ada** blacklist/revoke
- [ ] Private key tidak ikut paket buyer
- [ ] Redeem CORE: CORE/EDGE sudah aktif → token tambahan no-op / “sudah aktif”
- [ ] Redeem BRANCH `seat=2` sukses di lab CORE
- [ ] Export riwayat lisensi CSV/Excel ikut filter
- [ ] Package **Update** satu tangga: From→To cocok manifest → unduh **Delta** (`Xentrix-update-*.zip`); zip ada `manifest.json` + `payload/`
- [ ] Package **Update** loncat (mis. 08→12): satu unduhan **Full** (`Xentrix.zip`), bukan rantai delta; riwayat tampil From→To
- [ ] Package **Full** init/repair: pilih versi Y; instruksi **jangan timpa .env**
- [ ] Init perusahaan baru = Full (bukan jenis ketiga)
- [ ] Request package wajib pilih perusahaan + tercatat riwayat

---

## 13. Factory wipe & bantuan (Cabang §9.10)

- [ ] Factory wipe **tidak** menghapus master cabang / RAK
- [ ] Bantuan memuat: penomoran, RAK, kehadiran, lisensi, persediaan

---

## 14. Uji ujung-ke-ujung disarankan (urutan 1 hari)

1. [ ] CORE happy path 1 kantor (nasabah → kredit → setoran → EOD)
2. [ ] Redeem EDGE + hide/show menu
3. [ ] Lab 2 PC: Push User → wajah → 1 aksi → Tarik sekarang
4. [ ] Persediaan create → pengkinian otor → convert Agunan
5. [ ] Redeem BRANCH 002 → isi nama → aktif → set RAK
6. [ ] User home 002: setoran lintas ke norek 001 (4 baris + RAK)
7. [ ] Filter laporan `001` vs `000` (Neraca eliminasi RAK)
8. [ ] Otorisasi putus dari Edge (~10 dtk) + race Core-wins
9. [ ] HQ issue BRANCH seat=3 + package delta
10. [ ] EOD Gate A/B/C + PAID_OFF alami

---

## 15. Sengaja tidak diuji (bukan gagal)

| Item | Alasan |
| --- | --- |
| Analisa kredit / badan usaha / GPS agunan CORE / RBAC | CORE ditunda |
| Audit Trail modul penuh | Ditunda |
| Native mobile | Ditunda |
| Blacklist lisensi | HQ MVP tidak |
| Multi-Edge | Parking |
| Pixel filter cabang Jadwal/Pelunasan | Skip 15.16 |
| Vendor VPS / domain / Cloudflare produksi | EDGE §6.7 open |
| Exact string token `CORE-`/`EDGE-`/`BRANCH-` | Parking HQ §8 |
| Tool UI perbaiki tag jurnal kosong | Parking Cabang §10 |
| Rewrite seluruh slot “Segera hadir” | Ditunda |

---

## Rekap sesi

| Area | Lulus | Gagal | Skip |
| --- | --- | --- | --- |
| 1 CORE happy path | | | |
| 2 EDGE lisensi/fondasi | | | |
| 3 Absensi | | | |
| 4 BAP | | | |
| 5 Denah | | | |
| 6 Collector | | | |
| 7 Otorisasi Edge | | | |
| 8 Persediaan | | | |
| 9 Cabang fondasi | | | |
| 10 Jurnal §13 | | | |
| 11 Filter/pixel | | | |
| 12 HQ | | | |
| 13 Wipe/bantuan | | | |

**Catatan gagal (wajib isi):**  
________________________________
