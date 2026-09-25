# Overview MVP — Big Picture & Status

> **Fungsi dokumen ini:** peta besar + status progress. **Tanpa** katalog field / rumus detail.  
> **Detail teknis / menu / field:** `BLUEPRINT-SISTEM-KREDIT.md` (**v0.27**) — **satu file**, tersegmentasi (jangan pecah menu ke MD baru).  
> **Cara pakai:** centang phase yang sudah selesai; perbaiki baris “salah arah” jika agent/chat lama menyimpang.  
> **Update terakhir:** 25 September 2026 (sync v0.27 — PPKA pencadangan terkunci)

---

## Posisi sekarang

| Item | Status |
|------|--------|
| Blueprint detail **v0.27** | ✅ Dikunci — PPKA flow + rumus + mapping 3 leaf Master Kredit; Master Teller/Kredit v0.26; COA v0.25 |
| PDF blueprint | ⚠️ Masih versi lama — regenerate hanya jika diminta |
| Coding / scaffold | ❌ **Belum mulai** (sengaja — dokumen dulu) |
| **Phase aktif berikutnya** | **Phase 1 — Foundation** (setelah diminta code) |
| **Sesi dokumen berikutnya** | Sumber dana dropping / piutang hybrid / `AUTO_DEBIT` mapping — atau UI Collection JTO |

---

## Brand & stack (ingat singkat)

| Item | Keputusan v0.27 |
|------|-----------------|
| Brand UI | **MotoKredit** |
| Monorepo | Spring Boot (**Maven**) + React (**Vite** + **Ant Design**) + PostgreSQL |
| Auth | **Session cookie** |
| Login / shell | Ikuti **mockup**; Dashboard = **notebook kosong** (+ popup otor) |
| Seed SA (dev) | `admin` / `Admin@123` |
| Menu | Mapping mockup → modul di blueprint **§7** |
| Hak otorisasi | Checklist SA: `DROPPING_KREDIT`, `OTOR_TELLER`, `OTOR_REVERSAL`, `OTOR_PELUNASAN_DIPERCEPAT` |
| Limit User | `limit_teller` + `limit_reversal` (SA juga diisi); dropping & **pelunasan tanpa** limit |
| Penomoran | Setting → Penomoran: `{KODE}` bebas + `{PREFIX}` **digit saja** (seed `01`; kunci setelah nomor pertama) |
| Teller menu | `TELLER_SETORAN` + `TELLER_REVERSAL` + `TELLER_PELUNASAN_DIPERCEPAT` (aktif **terpisah**) |
| Auto debet | **Master → Parameter → Pengaturan Auto Debet** (thresh + mode); jalan hanya di **EOD** |
| Kolek / JTO / Libur | Master Parameter: **Kolektibilitas**, **Pengaturan JTO**, **Hari Libur** |
| Pelunasan | Master Parameter: **Pengaturan Pelunasan Dipercepat** (mode bunga + penalty % default) — **global** |
| COA | **Master → Chart of Account** (`MASTER_COA`): 5 root terkunci; 5 level; hanya leaf; seed hanya root — §12.13 |
| Master Teller | **Per user** — Setoran TUNAI/TRANSFER + Pelunasan P/B/Penalty/Denda; Reversal = mirror; gate **“COA Belum diatur”** — §12.14 |
| Master Kredit | **Global** — jenis biaya dinamis + Dr/Cr + **blok Mapping PPKA (3 leaf fix)** — §12.15 |
| PPKA | Bentuk drop; EOD langkah (4); KOL1–2 baki×%; KOL3–5 (baki−ΣT×80%)×%; jurnal hanya delta ≠ 0 — §5.11 / §13.6 |
| Jurnal | **Otomatis** dari mapping + nominal transaksi (bukan input manual teller) |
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
     + SNAPSHOT thresh/mode denda (+ KOL=1)
     + **bentuk PPKA awal** (gate COA PPKA)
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
       ├──► ⑥c PELUNASAN DIPERCEPAT (submenu)  ← Phase 4A v0.24
       │      lookup norek → jadwal + hitung (mode Master + penalty)
       │      selalu otor OTOR_PELUNASAN_DIPERCEPAT
       │      Setuju → potong titipan + PAID_OFF + **muntahkan PPKA segera**
       │
       ▼
  ⑥b EOD (manual user) — AUTO DEBET + TUNGGAK/DENDA + KOL + PPKA + SNAPSHOT  ← Phase 4B
     (1) potong saldo titipan → OVERDUE → DUE; urutan = **KOL kontrak**; no BEFOREDUE
     (2) hari_tunggak / pour libur + accrue denda (n× delta)
     (3) update KOL = MAX hari_tunggak
     (4) **PPKA** — target vs saldo tercatat; jurnal hanya jika delta ≠ 0
     (5) snapshot tiap baris angsuran (preview backdate)
     (6) tanggal sistem D → D+1
       │
       ├──► ⑦ COLLECTION (JTO / Kolek / PTP)
       └──► ⑧ PEMBUKUAN (COA → Master Teller/Kredit → jurnal AUTO → GL; sumber dana drop menyusul)
```

**Syarat dropping:** nasabah + data kredit + window pilih tukang otor + **COA PPKA lengkap**. **Bukan** syarat: agunan (kecuali nanti EOD KOL ≥ 3 butuh Σ taksasi).

**Status kredit:**  
`DRAFT_INPUT` → `MENUNGGU_OTORISASI_DROPPING` → `ACTIVE` → `PAID_OFF`  
                      ↘ `DITOLAK` (terminal)  
                      ↘ Revisi → kembali `DRAFT_INPUT`

**Otorisasi (ingat — v0.24):**  
- Window **kompak** (sejajar form input): Dropdown → **Minta Otorisasi** → password + **Setuju** langsung → Status + Keterangan.  
- Sisi assignee (login): **Setuju / Tolak / Revisi** + password login; detail data transaksi **wajib jelas** (pixel diperjelas kemudian).  
- Dropping / pelunasan: HAK saja (tanpa limit). Teller overlimit: HAK `OTOR_TELLER` + limit ≥ nominal. Reversal overlimit: HAK `OTOR_REVERSAL` + limit ≥ nominal.  
- Race: assignee menang. Tutup window setelah Setuju/Tolak → form ikut tutup; setelah Revisi → form tetap.  
- Detail → blueprint **§5.6 + §12.6 + §12.8**.

**Jadwal, teller, EOD (ingat — v0.27):**  
- JT = hari anniversary Tanggal Mulai + **clamp / pukul mundur ke akhir bulan**. Detail → **§12.7 C**.  
- Teller **4A:** lookup rekening → nominal + TUNAI/TRANSFER + keterangan + tanggal **sistem** → **saldo titipan**.  
- **Reversal 4A:** list `POSTED` tanggal sistem hari ini milik login; reverse penuh + alasan wajib.  
- **Pelunasan 4A:** Master mode+penalty; selalu otor; Setuju → `PAID_OFF` langsung + **muntahkan PPKA**; mode 3: `n = max(0, tgl−jto−1)`, `N = jto_berikut−jto`; setelah lunas setoran/reversal gagal “Kredit sudah lunas”.  
- Auto debet = **langkah di dalam EOD**; urutan P/B/D dari **master kolek** (global); thresh+mode denda = **snapshot** Setuju.  
- **PPKA** = langkah EOD setelah KOL; satu kontrak gagal (COA / taksasi KOL3–5) → **seluruh EOD gagal**. Detail → **§5.11 / §13.6**.  
- Field: **`hari_tunggak`**, **`hari_tunggak_libur`**; status backend `BEFOREDUE|DUE|OVERDUE` (+ `PARTIAL|PAID`).  
- Mode JTO + master hari libur → **§12.11**. KOL1–5 MECE → **§12.12**.  
- Tanggal sistem: gagal EOD → tanggal tetap; multi-close OK. **UI** 1-klik beruntun = note sesi EOD.  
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
| — | Blueprint + keputusan **v0.27** | ✅ | PPKA terkunci; Master Teller/Kredit + COA; pelunasan `n`/`N`; pixel UI & sisa titipan = note |
| **1** | Foundation | ❌ | Monorepo, login, SA, menu + HAK (+pelunasan) + Limit + **Penomoran**, master, Dashboard |
| **2** | Nasabah | ❌ | CRUD nasabah saja (**tanpa** agunan) |
| **3** | Kredit + Otorisasi + Agunan | ❌ | Window otor + Setuju → kontrak + rekening + jadwal + snapshot + **PPKA awal**; Tolak=`DITOLAK` |
| **4A** | Teller + overlimit + reversal + pelunasan | ❌ | Lookup rekening + Setoran + Reversal + **Pelunasan Dipercepat** (+ muntahkan PPKA) + saldo titipan |
| **4B** | Auto debet + tunggak + kolek + PPKA (EOD) | ❌ | Auto Debet + JTO + Hari Libur + Kolek + **PPKA** + engine EOD |
| **5** | Collection | ❌ | Layar JTO / Kolek / PTP |
| **6** | Accounting (Pembukuan) | ❌ | Master COA + Master Teller/Kredit (**+ PPKA 3 leaf**) + jurnal **AUTO** → GL; neraca A=K+M; sumber dana drop menyusul |
| **Kemudian** | Validasi + multi-cabang + **UI EOD** beruntun | ⏸ | Hard-wajib; cabang; slip print; UI multi-close |
| **Terakhir** | Audit / Laporan / KPI | ⏸ | Isi slot yang Segera hadir |

**Aturan:** satu phase selesai + smoke lulus → baru lanjut. Jangan campur phase. **Jangan code sebelum diminta.**

---

## Checklist cepat Phase 1 (nanti, saat coding)

- [ ] Monorepo Spring Boot + React (Ant Design) + PostgreSQL (Compose)
- [ ] Login mockup (session cookie); tanpa SSO / tanpa selector bahasa
- [ ] Seed Security Administrator (semua menu + semua HAK; tidak bisa nonaktif/hapus)
- [ ] User + checklist **menu** (termasuk `TELLER_*` / `SETTING_PENOMORAN` / `MASTER_COA` / `MASTER_TELLER` / `MASTER_KREDIT`) + **HAK OTORISASI** + **Limit User**
- [ ] **Penomoran:** seed kode tengah `KRD` + prefix `01` (**digit saja**); kunci setelah nomor pertama
- [ ] Seed satu pusat + produk / parameter / bank-kas (+ layar Pelunasan Dipercepat di Parameter)
- [ ] Shell mockup + **Dashboard notebook kosong** (tanpa KPI; hook popup otor)
- [ ] Menu sesuai blueprint §7; slot Laporan/dll = Segera hadir
- [ ] UI Bahasa Indonesia
- [ ] Smoke: SA aman; user tanpa menu X tidak bisa buka X; cabut hak diblok jika ada otor nyangkut

---

## Sidebar (ringkas — detail §7 blueprint)

```
Dashboard | Setting (User | Aktifkan Menu | Limit User | Penomoran) | Master
  (Pusat | Produk | Parameter←Auto Debet + JTO + Hari Libur + Kolek + Pelunasan Dipercepat
   | Bank & Kas | Chart of Account | Master Teller | Master Kredit)
| Teller (Setoran | Reversal | Pelunasan Dipercepat) | Proses Pinjam
  (Nasabah, Kredit, Dropping, Otorisasi←Inbox/Outbox, Agunan, Jadwal)
| Pembukuan | Collection (JTO | Kolek | PTP) | Laporan* | Notifikasi* | Bantuan* | Log*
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
| Teller **TUNAI/TRANSFER** → **saldo titipan** (4A) | Bayar langsung ke jadwal tanpa saldo |
| Master Teller/Kredit mapping + jurnal AUTO | Sumber dana drop multi-COA; `AUTO_DEBIT` mapping penuh (menyusul) |
| **Reversal** setoran tanggal sistem hari ini | Reverse lewat tanggal / partial |
| **Pelunasan dipercepat** (rumus v0.24) + muntahkan PPKA | Reversal pelunasan; refund sisa titipan (NOTE); pixel UI menyusul |
| Auto debet = langkah EOD; thresh/mode snapshot; urutan dari **kolek** | Auto debet manual; jam EOD terjadwal; urutan snapshot Setuju (usang) |
| Hari libur + mode JTO + hari tunggak | — |
| Kolek 1–5 MECE + PPKA% + **flow PPKA v0.27** | — |
| Tanggal sistem + EOD manual multi-close | UI EOD 1-klik beruntun (note) |
| Agunan — **1 kredit : banyak agunan** (boleh nanti; wajib Σ taksasi saat KOL ≥ 3 EOD) | GPS; N:N; agunan wajib sebelum drop |
| Collection JTO/Kolek/PTP, pembukuan COA/jurnal/GL | **Fitur** Laporan, dashboard angka, PDF; Audit Trail akhir |
| Master COA (5 root, 5 level, leaf only) + Master Teller/Kredit + **PPKA 3 leaf** | Seed COA leaf default; soft-nonaktif COA terpakai |
| Satu pusat; Dashboard + popup otor | Multi-cabang |
| Validasi field longgar dulu | Hard-wajib; slip print teller (nanti) |
| Slot menu Segera hadir | Fitur di balik slot itu |

---

## Keputusan kunci (ingat ini saja)

1. **Dropping** = nasabah + kredit + window pilih tukang otor (HAK, tanpa limit) + gate COA PPKA.  
2. **HAK OTORISASI** ≠ menu ≠ **Limit User**.  
3. Window otor: Minta Otorisasi **dan/atau** otor langsung (password); di assignee: Setuju/Tolak/**Revisi**.  
4. **Nasabah–kredit** = **1 nasabah : banyak kredit**.  
5. **Agunan** = wajib pilih **satu** kredit; **1 kredit : banyak agunan**; boleh nanti; **Σ taksasi** untuk PPKA KOL 3–5.  
6. **No. kontrak** `XXXX/{KODE}/YYYY` — `{KODE}` dari Penomoran; saat **Setuju** saja.  
6a. **Rekening kredit** `{PREFIX}{YYYYY}` — `{PREFIX}` **digit saja** (seed `01`); 1:1 kontrak; saat **Setuju**.  
6b. **Penomoran** terkunci setelah nomor pertama terpakai.  
7. **Setuju** = `ACTIVE` + jadwal + nomor + **snapshot thresh/mode denda** + KOL=1 + **PPKA awal**. **Tolak** = `DITOLAK`. **Revisi** = draft + keterangan.  
7a. **JT jadwal** = anniversary + clamp akhir bulan.  
7b. **Teller 4A** = setoran/reversal → **saldo titipan**; tanggal **sistem**.  
7c. **EOD 4B** = auto debet (urutan **KOL**) → tunggak/pour/denda → update KOL → **PPKA** → snapshot → D+1.  
7d. **Urutan P/B/D** = master kolek global (bukan snapshot Auto Debet).  
7e. **`hari_tunggak` / `hari_tunggak_libur`**; 2 mode JTO; hari libur 3 lapisan.  
7f. **Pelunasan dipercepat** = Master global mode+penalty; selalu otor; Setuju → `PAID_OFF` + muntahkan PPKA; mode 3 `n=max(0,tgl−jto−1)`, `N=jto_berikut−jto`; §12.8 F / §13.5.  
7g. **COA** = Master → Chart of Account; root ASET…BEBAN terkunci; 5 level; hanya leaf.  
7h. **Master Teller** = per user; setoran + pelunasan Dr/Cr; reversal = mirror; gate **“COA Belum diatur”**.  
7i. **Master Kredit** = global; jenis biaya dinamis + Dr/Cr + **PPKA 3 leaf** (aset / beban / pemulihan).  
7j. **PPKA** = target vs saldo tercatat; KOL1–2 baki×%; KOL3–5 (baki−ΣT×80%)×% atau 0; jurnal hanya delta ≠ 0; EOD gagal global jika COA/taksasi gagal.  
7k. **Jurnal** = otomatis dari mapping + nominal. Neraca EOD `A=K+M`.  
8. **Monorepo** + session cookie + Ant Design + **MotoKredit**.  
9. **Tanpa GPS**; foto upload biasa.  
10. Detail → `BLUEPRINT-SISTEM-KREDIT.md` **v0.27**.

---

## Salah arah / versi lama (jangan diikuti)

| ❌ Salah / usang | ✅ Yang benar (v0.27) |
|------------------|----------------------|
| Antrian otor = semua pemegang menu Otorisasi | Hanya **assignee** / otor langsung di meja |
| Hak otor = punya menu Otorisasi | Hak = **HAK OTORISASI** (SA), terpisah dari menu |
| Otor hanya Setuju/Tolak | Ada **Revisi**; keterangan Tolak/Revisi wajib |
| Tolak → draft kredit yang sama | Tolak → `DITOLAK` terminal; buat draft **baru** |
| Agunan wajib sebelum drop | Agunan **boleh nanti** (wajib Σ taksasi saat EOD KOL ≥ 3) |
| 1 agunan : banyak kredit (N:N) | **1 kredit : banyak agunan** |
| Foto agunan + GPS wajib | Upload biasa; **tanpa GPS** |
| Multi-cabang MVP | **Satu pusat** |
| JWT / microservice berlebih | Session cookie; monorepo |
| Home = dashboard KPI | Home = **notebook kosong** |
| Alokasi bayar di teller ke jadwal | Teller → **saldo titipan**; potong di **auto debet EOD** (kecuali pelunasan = potong langsung) |
| Urutan P/B/D di Auto Debet + snapshot Setuju | Urutan dari **master kolek** (global langsung) |
| Nama field `hari_telat` / status `FUTURE` | `hari_tunggak` (+ libur); `BEFOREDUE` |
| Bucket DPD bebas tanpa master | **KOL 1–5** MECE di master |
| Hari libur ditunda total | Aturan libur **terkunci** Phase 4B; UI EOD beruntun menyusul |
| Denda timpa `× hari` | Denda **akumulasi** (+ pour `n×` delta) |
| Pelunasan dipercepat ditunda / OPEN `n` | **Rumus v0.24 terkunci** (`n`/`N`); coding belum |
| Label “fee” pelunasan | Label UI **penalty** |
| `n = tgl − jto` (=11 pada 15→26) | `n = tgl − jto − 1` (**10**) |
| Master Teller global / satu COA semua user | **Per user** — pilih user dulu |
| Reversal punya mapping COA sendiri | **Mirror** setoran asal |
| Jurnal diisi manual teller | **Auto** dari Master + nominal |
| Biaya kredit hardcode 3 jenis saja | **Dinamis** di Master Kredit |
| PPKA flow “sesi berikutnya” / % saja | **v0.27 terkunci** — §5.11 / §13.6 |
| PPKA jurnal tiap hari walau delta 0 | Jurnal **hanya jika** `|delta| > 0` |
| PPKA KOL3 = baki × % penuh | **(baki − ΣT×80%) × %** atau muntahkan jika haircut ≥ baki |
| Mapping PPKA sebagai jenis biaya dinamis | **3 leaf fix** di Master Kredit (Opsi A) |

---

## Urutan kerja agent (saat coding diminta)

```
Phase 1    Foundation
Phase 2    Nasabah
Phase 3    Kredit + Otorisasi + Agunan
Phase 4A   Teller + overlimit + reversal + pelunasan
Phase 4B   Auto debet + tunggak + kolek + PPKA (EOD)
Phase 5    Collection
Phase 6    Accounting
Kemudian   Validasi + multi-cabang + UI EOD
Terakhir   Audit / Laporan / KPI
```

**Sekarang:** dokumen **v0.27** (PPKA terkunci). **Jangan code** sampai diminta.

---

## Riwayat singkat overview

| Tanggal | Catatan |
|---------|---------|
| 2026-09-17 … 2026-09-24 | Lihat commit/history blueprint v0.1–v0.21 |
| 2026-09-24 | **Sync v0.21:** denda akumulasi + snapshot angsuran post-EOD |
| 2026-09-25 | **Sync v0.22:** JTO + hari libur + hari tunggak + kolek |
| 2026-09-25 | **Sync v0.23:** pelunasan dipercepat arah/note + HAK/menu |
| 2026-09-25 | **Sync v0.24:** kunci `n=10` formula + `N`=JTO→JTO berikutnya |
| 2026-09-25 | **Sync v0.25:** COA Chart of Account (5 root, 5 level, leaf only, UI tree) |
| 2026-09-25 | **Sync v0.26:** Master Teller (per user) + Master Kredit (global biaya); auto jurnal; gate COA |
| 2026-09-25 | **Sync v0.27:** PPKA pencadangan (flow + rumus + mapping 3 leaf); EOD langkah (4); pelunasan muntahkan segera |
