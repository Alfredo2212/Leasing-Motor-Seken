# Overview MVP — Big Picture & Status

> **Fungsi dokumen ini:** peta besar + status progress. **Tanpa** katalog field / rumus detail.  
> **Detail teknis / menu / field:** `BLUEPRINT-SISTEM-KREDIT.md` (**v0.21**) — **satu file**, tersegmentasi (jangan pecah menu ke MD baru).  
> **Cara pakai:** centang phase yang sudah selesai; perbaiki baris “salah arah” jika agent/chat lama menyimpang.  
> **Update terakhir:** 24 September 2026 (sync v0.21 — denda akumulasi + snapshot angsuran post-EOD)

---

## Posisi sekarang

| Item | Status |
|------|--------|
| Blueprint detail **v0.21** | ✅ Dikunci (dokumen) — otorisasi + limit + reversal + penomoran + rekening + setoran + **auto debet/denda/EOD minimal** + **saldo titipan** + **denda akumulasi** + **snapshot angsuran post-EOD** |
| PDF blueprint | ⚠️ Masih versi lama — regenerate hanya jika diminta |
| Coding / scaffold | ❌ **Belum mulai** (sengaja — dokumen dulu) |
| **Phase aktif berikutnya** | **Phase 1 — Foundation** (setelah diminta code) |

---

## Brand & stack (ingat singkat)

| Item | Keputusan v0.21 |
|------|-----------------|
| Brand UI | **MotoKredit** |
| Monorepo | Spring Boot (**Maven**) + React (**Vite** + **Ant Design**) + PostgreSQL |
| Auth | **Session cookie** |
| Login / shell | Ikuti **mockup**; Dashboard = **notebook kosong** (+ popup otor) |
| Seed SA (dev) | `admin` / `Admin@123` |
| Menu | Mapping mockup → modul di blueprint **§7** |
| Hak otorisasi | Checklist SA: `DROPPING_KREDIT`, `OTOR_TELLER`, `OTOR_REVERSAL` |
| Limit User | `limit_teller` + `limit_reversal` (SA juga diisi); dropping **tanpa** limit |
| Penomoran | Setting → Penomoran: `{KODE}` bebas + `{PREFIX}` **digit saja** (seed `01`; kunci setelah nomor pertama) |
| Teller menu | `TELLER_SETORAN` + `TELLER_REVERSAL` (aktif **terpisah**); lookup **rekening kredit** |
| Auto debet | **Master → Parameter → Pengaturan Auto Debet**; jalan hanya di dalam **EOD** |
| Saldo | Nama UI: **saldo titipan** (per rekening kredit / kontrak) |
| Slot Laporan / Notifikasi / Bantuan / Log | **“Segera hadir”** |

---

## Alur besar (happy path)

```
[ Putusan kredit di LUAR sistem ]
              │
              ▼
     ① NASABAH (Perorangan)          ← wajib awal
              │
              ▼
     ② KREDIT  ← wajib pilih nasabah  ← wajib awal
              │
       ┌──────┴──────┐
       ▼             ▼
  ③ DROPPING    ④ AGUNAN (boleh nanti)
  + OTORISASI   wajib pilih **satu** kredit
  window otor   **1 kredit : banyak agunan**
  Setuju/Tolak/  foto tanpa GPS
  Revisi
       │
       ▼
  ⑤ AKTIF (Setuju) + NO. KONTRAK + REKENING KREDIT + JADWAL FLAT
     + SNAPSHOT auto debet (urutan P/B/D, thresh, mode denda)
     (JT = hari anniversary + clamp akhir bulan)
     atau DITOLAK (Tolak) → buat kredit draft baru
     atau Revisi → draft + Keterangan Otorisasi
       │
       ▼
  ⑥ TELLER — SETORAN (TUNAI/TRANSFER) → SALDO TITIPAN   ← Phase 4A
     (± overlimit → window otor + limit teller)
       │
       ├──► ⑥a REVERSAL (submenu terpisah)     ← Phase 4A
       │      list POSTED tanggal sistem hari ini milik login
       │      reverse penuh + alasan wajib
       │      ± overlimit → OTOR_REVERSAL
       │
       ▼
  ⑥b EOD (manual user) — AUTO DEBET + ACCRUE DENDA + SNAPSHOT ANGSURAN  ← Phase 4B
     (1) potong saldo titipan → OVERDUE → DUE; urutan = snapshot; no FUTURE
     (2) accrue denda: **tambah** delta 1 hari (bukan timpa × hari_telat)
     (3) snapshot tiap baris angsuran (untuk preview backdate)
     (4) tanggal sistem D → D+1
       │
       ├──► ⑦ COLLECTION (JTO / DPD / PTP)
       └──► ⑧ PEMBUKUAN (event → jurnal → GL)
```

**Syarat dropping:** nasabah + data kredit + window pilih tukang otor. **Bukan** syarat: agunan.

**Status kredit:**  
`DRAFT_INPUT` → `MENUNGGU_OTORISASI_DROPPING` → `ACTIVE` → `PAID_OFF`  
                      ↘ `DITOLAK` (terminal)  
                      ↘ Revisi → kembali `DRAFT_INPUT`

**Otorisasi (ingat — v0.17):**  
- Window **kompak** (sejajar form input): Dropdown → **Minta Otorisasi** → password + **Setuju** langsung → Status + Keterangan.  
- Sisi assignee (login): **Setuju / Tolak / Revisi** + password login; detail data transaksi **wajib jelas** (pixel diperjelas kemudian).  
- Dropping: HAK saja (tanpa limit). Teller overlimit: HAK `OTOR_TELLER` + limit ≥ nominal. Reversal overlimit: HAK `OTOR_REVERSAL` + limit ≥ nominal.  
- Race: assignee menang. Tutup window setelah Setuju/Tolak → form ikut tutup; setelah Revisi → form tetap.  
- Detail → blueprint **§5.6 + §12.6 + §12.8**.

**Jadwal, teller, auto debet (ingat — v0.21):**  
- JT = hari anniversary Tanggal Mulai + **clamp / pukul mundur ke akhir bulan**. Detail → **§12.7 C**.  
- Teller **4A:** lookup rekening → nominal + TUNAI/TRANSFER + keterangan + tanggal **sistem** → **saldo titipan**.  
- **Reversal 4A:** list `POSTED` tanggal sistem hari ini milik login; reverse penuh + alasan wajib.  
- **Tidak ada** auto debet manual / jam terjadwal. Auto debet = **langkah di dalam EOD** (EOD selalu **manual** user).  
- Setting: **Master → Parameter → Pengaturan Auto Debet** (urutan P/B/D, `% thresh`, 3 mode denda) → **snapshot** saat Setuju.  
- Hari JTO: denda **0**, auto debet boleh; setelah EOD hari JTO denda mulai (**+delta** akumulasi).  
- Denda = **tambah** harian setelah auto debet (bukan timpa `× hari_telat`). Detail → **§13.2**.  
- Tiap EOD: **snapshot angsuran** (state P/B/D per baris) untuk **preview backdate** bila dibutuhkan.  
- Tanggal sistem: gagal EOD → tanggal tetap; multi-close OK (contoh Jumat tutup 3 hari). Hari libur master = sesi EOD berikutnya.  
- Jadwal Angsuran ≠ layar teller.

**Relasi (terkunci):**
- **1 nasabah : banyak kredit**
- **1 kredit : banyak agunan** (setiap agunan milik tepat satu kredit; bukan N:N)
- **1 kredit : 1 rekening kredit : 1 saldo titipan**

---

## Progress per phase

Tandai: ✅ selesai · 🔄 sedang · ❌ belum · ⏸ ditunda

| Phase | Nama | Status | Inti (satu kalimat) |
|-------|------|--------|---------------------|
| — | Blueprint + keputusan **v0.21** | ✅ | Auto debet/denda akumulasi + snapshot angsuran post-EOD + saldo titipan (dokumen) |
| **1** | Foundation | ❌ | Monorepo, login, SA, menu + HAK + Limit + **Penomoran**, master, Dashboard |
| **2** | Nasabah | ❌ | CRUD nasabah saja (**tanpa** agunan) |
| **3** | Kredit + Otorisasi + Agunan | ❌ | Window otor + Setuju → kontrak + rekening + jadwal + snapshot auto debet; Tolak=`DITOLAK` |
| **4A** | Teller + overlimit + reversal | ❌ | Lookup rekening + Setoran + Reversal + saldo titipan |
| **4B** | Auto debet + denda (di EOD) | ❌ | Parameter Auto Debet + engine di EOD (accrue + snapshot angsuran) + tanggal sistem (hari libur menyusul) |
| **5** | Collection | ❌ | Layar JTO / DPD / PTP |
| **6** | Accounting (Pembukuan) | ❌ | Event → jurnal → GL (tanpa PDF); COA tunai vs transfer nyata |
| **Kemudian** | Validasi + multi-cabang + **EOD penuh** (hari libur) | ⏸ | Hard-wajib; cabang; slip print; master hari libur |
| **Terakhir** | Audit / Laporan / KPI | ⏸ | Isi slot yang Segera hadir |

**Aturan:** satu phase selesai + smoke lulus → baru lanjut. Jangan campur phase. **Jangan code sebelum diminta.**

---

## Checklist cepat Phase 1 (nanti, saat coding)

- [ ] Monorepo Spring Boot + React (Ant Design) + PostgreSQL (Compose)
- [ ] Login mockup (session cookie); tanpa SSO / tanpa selector bahasa
- [ ] Seed Security Administrator (semua menu + semua HAK; tidak bisa nonaktif/hapus)
- [ ] User + checklist **menu** (termasuk `TELLER_SETORAN` / `TELLER_REVERSAL` / `SETTING_PENOMORAN`) + **HAK OTORISASI** + **Limit User**
- [ ] **Penomoran:** seed kode tengah `KRD` + prefix `01` (**digit saja**); kunci setelah nomor pertama
- [ ] Seed satu pusat + produk / parameter / bank-kas
- [ ] Shell mockup + **Dashboard notebook kosong** (tanpa KPI; hook popup otor)
- [ ] Menu sesuai blueprint §7; slot Laporan/dll = Segera hadir
- [ ] UI Bahasa Indonesia
- [ ] Smoke: SA aman; user tanpa menu X tidak bisa buka X; cabut hak diblok jika ada otor nyangkut

---

## Sidebar (ringkas — detail §7 blueprint)

```
Dashboard | Setting (User | Aktifkan Menu | Limit User | Penomoran) | Master
  (Pusat | Produk | Parameter←Pengaturan Auto Debet | Bank & Kas)
| Teller (Setoran | Reversal) | Proses Pinjam
  (Nasabah, Kredit, Dropping, Otorisasi←Inbox/Outbox, Agunan, Jadwal)
| Pembukuan | Collection | Laporan* | Notifikasi* | Bantuan* | Log*
```

\* = Segera hadir

---

## In vs Out (ringkas)

| ✅ Masuk MVP | ❌ / ditunda |
|-------------|--------------|
| Nasabah Perorangan wizard | Analisa kredit / SLIK / OCR |
| Kredit kendaraan + flat | Badan Usaha; GPS |
| Dropping + otorisasi (window + 3 tombol + password) | RBAC; larangan self-authorize |
| Limit User + overlimit teller / reversal | — |
| Penomoran SA (`{KODE}` bebas + `{PREFIX}` digit) | Ubah kode/prefix setelah nomor terpakai; prefix huruf |
| No. kontrak + rekening kredit saat Setuju | — |
| Jadwal flat — JT clamp akhir bulan | Pukul maju ke bulan berikutnya jika hari tidak ada |
| Teller **TUNAI/TRANSFER** → **saldo titipan** (4A) | Bayar langsung ke jadwal tanpa saldo; COA bank nyata (Phase 6) |
| **Reversal** setoran tanggal sistem hari ini | Reverse lewat tanggal / partial |
| Auto debet = langkah EOD; snapshot P/B/D + 3 mode denda | Auto debet manual; jam EOD terjadwal; catch-up otomatis |
| Tanggal sistem + EOD manual multi-close | Master hari libur (sesi EOD berikutnya) |
| Agunan — **1 kredit : banyak agunan** (boleh nanti) | GPS; N:N; agunan wajib sebelum drop |
| Collection, pembukuan COA/jurnal/GL | **Fitur** Laporan, dashboard angka, PDF; Audit Trail akhir |
| Satu pusat; Dashboard + popup otor | Multi-cabang |
| Validasi field longgar dulu | Hard-wajib; slip print teller (nanti) |
| Slot menu Segera hadir | Fitur di balik slot itu |

---

## Keputusan kunci (ingat ini saja)

1. **Dropping** = nasabah + kredit + window pilih tukang otor (HAK, tanpa limit).  
2. **HAK OTORISASI** ≠ menu ≠ **Limit User**.  
3. Window otor: Minta Otorisasi **dan/atau** otor langsung (password); di assignee: Setuju/Tolak/**Revisi**.  
4. **Nasabah–kredit** = **1 nasabah : banyak kredit**.  
5. **Agunan** = wajib pilih **satu** kredit; **1 kredit : banyak agunan**; boleh nanti.  
6. **No. kontrak** `XXXX/{KODE}/YYYY` — `{KODE}` dari Penomoran; saat **Setuju** saja.  
6a. **Rekening kredit** `{PREFIX}{YYYYY}` — `{PREFIX}` **digit saja** (seed `01`); 1:1 kontrak; saat **Setuju**.  
6b. **Penomoran** terkunci setelah nomor pertama terpakai.  
7. **Setuju** = `ACTIVE` + jadwal + nomor + **snapshot auto debet**. **Tolak** = `DITOLAK`. **Revisi** = draft + keterangan.  
7a. **JT jadwal** = anniversary + clamp akhir bulan.  
7b. **Teller 4A** = setoran/reversal → **saldo titipan**; tanggal **sistem**.  
7c. **Auto debet** hanya di **EOD** (manual user); urutan/mode/thresh **freeze** per kontrak; JTO denda 0 dulu; denda **akumulasi** (+delta); snapshot angsuran post-EOD.  
8. **Monorepo** + session cookie + Ant Design + **MotoKredit**.  
9. **Tanpa GPS**; foto upload biasa.  
10. Detail → `BLUEPRINT-SISTEM-KREDIT.md` **v0.21**.

---

## Salah arah / versi lama (jangan diikuti)

| ❌ Salah / usang | ✅ Yang benar (v0.21) |
|------------------|----------------------|
| Antrian otor = semua pemegang menu Otorisasi | Hanya **assignee** / otor langsung di meja |
| Hak otor = punya menu Otorisasi | Hak = **HAK OTORISASI** (SA), terpisah dari menu |
| Otor hanya Setuju/Tolak | Ada **Revisi**; keterangan Tolak/Revisi wajib |
| Tolak → kembali `DRAFT_INPUT` + ajukan ulang | Tolak → **`DITOLAK`** terminal; **buat kredit baru** |
| JT “pukul maju” jika hari tidak ada | **Clamp / pukul mundur** ke **akhir bulan** (§12.7 C) |
| Setoran langsung alokasi ke jadwal | Setoran → **saldo titipan**; potong jadwal = **auto debet di EOD** |
| Saldo per nasabah / “saldo kontrak” sebagai nama UI | **Saldo titipan** per rekening kredit |
| Teller: nasabah → dropdown kontrak | Teller: lookup **nomor rekening kredit** |
| Auto debet manual / jam terjadwal | Auto debet **hanya** langkah EOD; EOD **manual** user |
| Alokasi selalu hardcode pokok→bunga→denda | Urutan = **snapshot** kombinasi P/B/D saat Setuju |
| Denda 0,5% fixed tanpa mode / tanpa snapshot | `% thresh` + **3 mode** + freeze per kontrak |
| Denda sudah jalan di siang hari JTO | Hari JTO denda **0**; accrue setelah EOD hari JTO |
| Denda timpa = `dasar × thresh × hari_telat` | Denda **tambah** delta 1 hari setelah auto debet (§13.2) |
| EOD tanpa jejak state angsuran | **Snapshot angsuran** post-EOD untuk preview backdate |
| EOD ikut kalender server / catch-up otomatis | **Tanggal sistem**; gagal = tetap; multi-close manual |
| Reversal di Phase 4B bersama EOD | Reversal di **4A**; auto debet di **4B** (dalam EOD) |
| Agunan wajib sebelum dropping | Dropping tanpa wajib agunan |
| “1 nasabah = 1 kredit saja” | **1 nasabah : banyak kredit** |
| Phase 2 = Nasabah & Agunan bersama | Phase 2 = **Nasabah saja**; agunan di Phase 3 |
| JWT / auth rumit | Session cookie |
| Hard-validasi semua field sekarang | Validasi longgar dulu |
| State `DROPPED` / `DISBURSED` | Langsung `ACTIVE` (Setuju) |
| Bangun fitur Laporan / KPI sekarang | Slot Segera hadir; fitur ditunda |
| PDF / chat / scaffold prematur sebagai sumber | Sumber = `.md` **v0.21** |
| Coding sudah jalan | Coding **belum** mulai |

---

## Modul vs phase (big picture)

```
Phase 1    Setting (+ Penomoran) + Master (+ Parameter/Auto Debet seed) + shell + HAK + Limit
Phase 2    Proses Pinjam → Nasabah
Phase 3    Kredit + Dropping + Otorisasi + Agunan
           (Setuju → no. kontrak + rekening + jadwal + snapshot auto debet)
Phase 4A   Teller → Setoran + Reversal → saldo titipan
Phase 4B   EOD minimal: auto debet + accrue denda + snapshot angsuran + tanggal sistem
           (hari libur + langkah EOD lain = kemudian)
Phase 5    Collection
Phase 6    Pembukuan (COA tunai/transfer nyata, jurnal AUTO_DEBIT)
nanti      Validasi keras, multi-cabang, slip print, EOD penuh
akhir      Isi Laporan / Log / KPI
```

---

## Catatan update

| Tanggal | Catatan |
|---------|---------|
| 2026-09-22 | File dibuat (v0.10). Coding belum. |
| 2026-09-22 | **Sync v0.11:** IA mockup, kardinalitas, Phase 2=Nasabah, stack session/AntD, Segera hadir, coding tetap belum. |
| 2026-09-23 | **Sync v0.12:** otorisasi = 1 assignee + HAK OTORISASI ≠ menu; popup/Inbox/Outbox; Tolak=`DITOLAK`+kredit baru; Setuju=`ACTIVE`; edit/ganti otor selama menunggu. Coding tetap belum. |
| 2026-09-23 | **Sync v0.13:** JT jadwal = anniversary + clamp akhir bulan; alokasi bayar catatan = pokok→bunga→denda. Coding tetap belum. |
| 2026-09-23 | **Sync v0.14:** Teller 4A = cash→saldo kontrak; EOD/auto debet ditunda (+pembukuan); reversal+otor note; COA placeholder. Coding tetap belum. |
| 2026-09-23 | **Sync v0.15:** otorisasi window (Minta Otorisasi + langsung + password); Setuju/Tolak/Revisi; Limit User; overlimit teller; window kompak sejajar form; reversal flow spesial menyusul. Coding tetap belum. |
| 2026-09-23 | **Sync v0.16:** reversal terkunci — submenu terpisah; hari ini (server); milik login; penuh; alasan wajib; limit/otor sama pola setoran; Phase 4A. Coding tetap belum. |
| 2026-09-23 | **Sync v0.17:** penomoran SA (`{KODE}` + `{PREFIX}`); rekening kredit 1:1 saat Setuju; teller lookup rekening; kunci edit setelah nomor pertama. Coding tetap belum. |
| 2026-09-23 | **Sync v0.18:** form setoran = rekening + nominal + TUNAI/TRANSFER + keterangan wajib + tanggal auto; alur limit sama; COA nyata tetap Phase 6. Coding tetap belum. |
| 2026-09-24 | **Sync v0.19:** `{PREFIX}` rekening kredit = **digit saja** (seed `01`; contoh `012345`; leading zero boleh; tanpa batas panjang); `{KODE}` tetap bebas. Coding tetap belum. |
| 2026-09-24 | **Sync v0.20:** auto debet = langkah EOD (tanpa manual/jam); **saldo titipan**; Pengaturan Auto Debet (urutan P/B/D, thresh, 3 mode) + snapshot; denda JTO=0 + recalc timpa; tanggal sistem + multi-close; hari libur menyusul. Coding tetap belum. |
| 2026-09-24 | **Sync v0.21:** denda = **akumulasi** (+delta setelah auto debet), bukan timpa × hari_telat; **snapshot angsuran post-EOD** untuk preview backdate. Coding tetap belum. |

*(Tambah baris di sini setiap phase selesai atau keputusan berubah.)*
