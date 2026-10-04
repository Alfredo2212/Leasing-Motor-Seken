# Overview MVP — Big Picture & Status

> **Fungsi dokumen ini:** peta besar + status progress. **Tanpa** katalog field / rumus detail.  
> **Detail teknis / menu / field:** `BLUEPRINT-SISTEM-KREDIT.md` (**v0.28**) — **satu file**, tersegmentasi (jangan pecah menu ke MD baru).  
> **Cara pakai:** minta **satu Section** per sesi coding; isi Section = beberapa **Phase**; centang phase selesai + smoke lulus sebelum lanjut.  
> **Update terakhir:** 3 Oktober 2026 (Master **wilayah nasional offline** Option A ✅ — Flyway V70 + smoke-2.1.4)

---

## Posisi sekarang

| Item | Status |
|------|--------|
| Blueprint detail **v0.28** | ✅ Dikunci — amortisasi biaya kredit (Pair 1/2, trigger JTO); PPKA v0.27; Master Teller/Kredit; COA v0.25 |
| PDF blueprint | ✅ Sync **v0.28** (26 Sep 2026) — full dump dari MD |
| Coding / scaffold | ✅ Module 1–5; Module **6.1–6.3** ✅; smoke runtime skip (no Docker) |
| **Aktif berikutnya** | Sumber dana dropping / `AUTO_DEBIT` mapping (note) / Module U |
| **Cara minta code** | Satu **Section** per permintaan (berisi beberapa Phase); implementasi **per Phase** + smoke |
| **Sesi dokumen berikutnya** | Sumber dana dropping / piutang hybrid / `AUTO_DEBIT` mapping |

---

## NOTE PENTING — Aturan implementasi (wajib dibaca sebelum generate prompt)

### Hierarki kerja

```
MODULE  →  domain besar (Foundation, Nasabah, …)
  └── SECTION  →  unit permintaan coding (satu sesi / satu prompt batch)
        └── PHASE  →  slice coding terkecil; 1 phase = 1 smoke; jangan campur
```

| Level | Siapa minta | Isi | Selesai bila |
|-------|-------------|-----|--------------|
| **Module** | jarang (peta) | banyak Section | semua Section ✅ |
| **Section** | **user minta per Section** | beberapa Phase berurutan | semua Phase di dalamnya ✅ + smoke Section |
| **Phase** | agent kerjakan **satu per satu** | domain + DB + UI skeleton minimal | smoke Phase lulus |

**Aturan keras:**
1. **Jangan campur** Module / Section / Phase. Satu Phase selesai + smoke → baru Phase berikutnya.
2. **Jangan code** sebelum user minta (biasanya: “kerjakan Section X.Y”).
3. Prompt per Section harus menyebut: daftar Phase di dalamnya, smoke tiap Phase, **UI = skeleton saja**, DB benar.
4. Terlalu banyak sekaligus = mudah hancur. Lebih baik Phase kecil + smoke.

### UI = kerangka uji saja (JANGAN campur polish)

| ✅ Boleh sekarang `[domain]` | ❌ Jangan sekarang (nanti `[UI polish]`) |
|------------------------------|------------------------------------------|
| Form input + submit + list/table polos | Pixel-perfect, mockup detail, animasi |
| Ant Design **default** (Form, Table, Button, Modal) | Layout branding, CSS custom, polish |
| Pesan sukses/error singkat (Bahasa Indonesia) | Empty state fancy, dashboard cantik |
| Cukup untuk smoke / manual test flow | “Hajar UI”, redesign, ikut mockup penuh |

- Label **`[domain]`** = kerja sekarang (API + DB + UI skeleton).  
- Label **`[UI polish]`** = **module/section terpisah nanti** — jangan campur ke Phase domain.  
- Shell/login boleh wireframe agar bisa login & buka menu; **bukan** pixel mockup.

### Smoke test (wajib tiap Phase)

Setiap Phase harus punya **smoke checklist singkat** (3–8 poin) yang bisa dijalankan manual atau script ringan:
- App/API hidup; endpoint kunci 200/4xx yang benar
- Data tersimpan / terbaca dari PostgreSQL
- Hak akses: yang tidak berhak = diblok
- UI skeleton: bisa input + submit + lihat hasil

**Section selesai** hanya jika semua Phase di dalamnya smoke lulus.

### Database — baik dan benar sejak awal

- Schema lewat **migrasi** (Flyway/Liquibase) — jangan andalkan `ddl-auto=update` untuk “produksi lokal”.
- Naming konsisten (`snake_case` kolom; PK/FK jelas; index untuk lookup sering).
- Seed terpisah & idempotent (dev SA, pusat, root COA, penomoran, parameter).
- Relasi sesuai blueprint: **1 nasabah : banyak kredit**; **1 kredit : banyak agunan**; **1 kredit : 1 rekening : 1 saldo titipan**.
- Constraint yang sudah dikunci di blueprint (status enum, unique nomor, dll.) ikut dari Phase yang relevan — jangan “nanti saja” kalau sudah tahu aturan.
- Detail field/rumus → blueprint **v0.28**, bukan ditebak di chat.

---

## Siapkan mesin lokal (sebelum Module 1)

**Bukan hanya PostgreSQL.** Install / siapkan ini dulu:

| # | Tool | Versi arah | Wajib? | Catatan |
|---|------|------------|--------|---------|
| 1 | **Git** | apa saja modern | ✅ | Repo sudah ada |
| 2 | **JDK (Java)** | **17** atau **21** (LTS) | ✅ | Spring Boot backend |
| 3 | **Maven** | 3.9+ | ✅ | Atau pakai Maven Wrapper (`mvnw`) setelah scaffold |
| 4 | **Node.js** | **20 LTS** (atau 22 LTS) | ✅ | Frontend Vite + React |
| 5 | **npm** / pnpm | ikut Node | ✅ | npm default OK |
| 6 | **Docker Desktop** | terbaru | ✅ **disarankan** | Jalankan PostgreSQL via Compose (paling rapi) |
| 7 | **PostgreSQL** | **16** (atau 15+) | ✅ | Via Docker Compose **atau** install native |
| 8 | IDE | IntelliJ / VS Code / Cursor | ✅ | Cursor sudah dipakai |
| 9 | **curl** / Postman / Insomnia | — | ⚪ opsional | Smoke API tanpa UI |
| 10 | DBeaver / pgAdmin | — | ⚪ opsional | Cek tabel & seed |

**Rekomendasi cepat (macOS):**
```bash
# Cek versi (setelah install)
java -version          # 17 atau 21
mvn -v                 # atau nanti ./mvnw
node -v                # v20+
npm -v
docker -v
docker compose version
```

- Kalau pakai **Docker Compose untuk Postgres saja** → app (Spring + Vite) jalan di host.  
- Jangan install Nginx/HTTPS dulu (arah deploy belakangan).  
- Port tipikal nanti: Postgres `5432`, API `8080`, Vite `5173` (boleh beda asal dicatat di README saat scaffold).

**Checklist siap code Module 1:**
- [ ] JDK 17/21 OK
- [ ] Node 20+ OK
- [ ] Docker Desktop jalan **atau** Postgres native listen di `5432`
- [ ] Git OK
- [ ] Sudah baca NOTE PENTING di atas

---

## Brand & stack (ingat singkat)

| Item | Keputusan v0.28 |
|------|-----------------|
| Brand UI | **MotoKredit** |
| Monorepo | Spring Boot (**Maven**) + React (**Vite** + **Ant Design** + **TypeScript**) + PostgreSQL |
| Auth | **Session cookie** |
| Login / shell | Ikuti **mockup** nanti `[UI polish]`; sekarang skeleton + Dashboard notebook kosong |
| Seed SA (dev) | `admin` / `Admin@123` |
| Menu | Mapping mockup → modul di blueprint **§7** |
| Hak otorisasi | Checklist SA: `DROPPING_KREDIT`, `OTOR_TELLER`, `OTOR_REVERSAL`, `OTOR_PELUNASAN_DIPERCEPAT` |
| Limit User | `limit_teller` + `limit_reversal` (SA juga diisi); dropping & **pelunasan tanpa** limit |
| Penomoran | Setting → Penomoran: `{KODE}` bebas + `{PREFIX}` **digit saja** (seed `01`; kunci setelah nomor pertama) |
| Teller menu | `TELLER_SETORAN` + `TELLER_REVERSAL` + `TELLER_PELUNASAN_DIPERCEPAT` (aktif **terpisah**) |
| Auto debet | **Master → Parameter → Pengaturan Auto Debet** (thresh + mode); jalan hanya di **EOD** |
| Kolek / JTO / Libur | Master Parameter: **Kolektibilitas** (band MECE + PPKA % + urutan potong + **mapping COA PPKA 3 leaf**), **Pengaturan JTO**, **Hari Libur** |
| Pelunasan | **Master Kredit → Pelunasan Dipercepat** — mode bunga + penalty % + COA penalty **per produk**; COA P/B/D dari Produk (pokok bayar = reverse drop) — live |
| COA | **Master → Chart of Account** (`MASTER_PEMBUKUAN`): 5 root terkunci; 5 level; hanya leaf postable; seed hanya root; flag **Amortisasi** di parent — §12.13 |
| Master Teller | **Per user** — Setoran TUNAI/TRANSFER + Penarikan TUNAI/TRANSFER + Pemindahbukuan + **Biaya Tunai/Non Tunai** (satu sisi di master); transfer/biaya non-tunai sisi bank = **induk L4**; Reversal setoran = mirror; gate **“COA Belum diatur”** |
| Master Kredit | **Global** jenis biaya + Pair 1/2; **Produk** punya COA P/B/D + subset biaya + pelunasan per produk |
| Amortisasi biaya | Mode dari **flag COA**; Pair 1 drop + Pair 2 per **JTO**; live Master; max 1 tingkat — §5.12 / §13.7 |
| PPKA | Mapping 3 leaf di **Kolektabilitas**; bentuk drop; EOD langkah (5); KOL1–2 baki×%; KOL3–5 (baki−ΣT×80%)×%; jurnal hanya delta ≠ 0 — §5.11 / §13.6 |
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
     + **jurnal Pair 1 biaya** (amor mulai JTO baris 1 / bulan depan)
     (JT = hari anniversary + clamp akhir bulan)
     atau DITOLAK (Tolak) → buat kredit draft baru
     atau Revisi → draft + Keterangan Otorisasi
       │
       ▼
  ⑥ TELLER — SETORAN (TUNAI/TRANSFER) → SALDO TITIPAN   ← Module 4A
     (± overlimit → window otor + limit teller)
       │
       ├──► ⑥a REVERSAL (submenu terpisah)     ← Module 4A
       │      list POSTED tanggal sistem hari ini milik login
       │      reverse penuh + alasan wajib
       │      ± overlimit → OTOR_REVERSAL
       │
       ├──► ⑥c PELUNASAN DIPERCEPAT (submenu)  ← Module 4A
       │      lookup norek → jadwal + hitung (mode Master + penalty)
       │      selalu otor OTOR_PELUNASAN_DIPERCEPAT
       │      Setuju → potong titipan + PAID_OFF + **muntahkan PPKA + sisa amor segera**
       │
       ▼
  ⑥b EOD (manual user) — AUTO DEBET + AMORTISASI BIAYA + TUNGGAK/DENDA + KOL + PPKA + SNAPSHOT  ← Module 4B
     (1) potong saldo titipan → OVERDUE → DUE; urutan = **KOL kontrak**; no BEFOREDUE
     (2) **amortisasi biaya** — jika D = tgl_jto baris; **bukan** lunas bayar; live Master
     (3) hari_tunggak / pour libur + accrue denda (n× delta)
     (4) update KOL = MAX hari_tunggak
     (5) **PPKA** — target vs saldo tercatat; jurnal hanya jika delta ≠ 0
     (6) snapshot tiap baris angsuran (preview backdate)
     (7) tanggal sistem D → D+1
       │
       ├──► ⑦ COLLECTION (JTO / Kolek) — pantau tunggak; **bayar = Teller** (bukan PTP)
       └──► ⑧ PEMBUKUAN (COA → Master Teller/Kredit → jurnal AUTO → GL; sumber dana drop menyusul)
```

**Syarat dropping:** nasabah + data kredit + window pilih tukang otor + **COA PPKA lengkap**. **Bukan** syarat: agunan (kecuali nanti EOD KOL ≥ 3 butuh Σ taksasi).

**Status kredit:**  
`DRAFT_INPUT` → `MENUNGGU_OTORISASI_DROPPING` → `ACTIVE` → `PAID_OFF`  
                    ↘ `DITOLAK` (terminal)  
                    ↘ Revisi → kembali `DRAFT_INPUT`

**Relasi (terkunci):**
- **1 nasabah : banyak kredit**
- **1 kredit : banyak agunan** (setiap agunan milik tepat satu kredit; bukan N:N)
- **1 kredit : 1 rekening kredit : 1 saldo titipan**

---

## Progress — Module → Section → Phase

Tandai: ✅ selesai · 🔄 sedang · ❌ belum · ⏸ ditunda  
Label: **`[domain]`** = kerja sekarang · **`[UI polish]`** = nanti, jangan campur

### Ringkas per Module

| Module | Nama | Status | Inti |
|--------|------|--------|------|
| — | Blueprint **v0.28** | ✅ | Keputusan terkunci |
| **1** | Foundation | ✅ | Auth + akses + penomoran + master seed + COA root |
| **2** | Nasabah | ✅ | CRUD Perorangan saja (**tanpa** agunan) + handoff lookup Module 3 |
| **3** | Kredit + Otorisasi + Agunan | ✅ | Draft → drop → otor → Setuju (kontrak/rekening/jadwal/PPKA/Pair 1) + agunan |
| **4A** | Teller | ✅ | Section **4A.1–4A.4** ✅ Setoran + overlimit + reversal + pelunasan dipercepat |
| **4B** | EOD | ✅ | Section **4B.1–4B.5** ✅ |
| **5** | Collection | ✅ | **5.1.1–5.1.2** ✅ JTO + Kolek; **PTP dibatalkan** (bayar via Teller) |
| **6** | Accounting | ❌ | COA penuh + Master Teller/Kredit + jurnal AUTO → GL |
| **U** | UI polish (global) | ⏸ | Hajar UI sesuai mockup — **setelah** domain stabil |
| **Kemudian** | Validasi + multi-cabang + UI EOD beruntun | ⏸ | — |
| **Terakhir** | Audit / Laporan / KPI | ⏸ | Slot Segera hadir |

---

### MODULE 1 — Foundation `[domain]` ✅

**Cara minta:** mis. *“Kerjakan Section 1.2”* → agent kerjakan Phase di dalamnya satu per satu + smoke.

#### Section 1.1 — Scaffold & Infra ✅
| Phase | Isi | Smoke (minimal) |
|-------|-----|-----------------|
| **1.1.1** ✅ | Monorepo `backend/` + `frontend/` + `docker-compose.yml` (Postgres) | Compose up → DB accept koneksi |
| **1.1.2** ✅ | Spring Boot skeleton + health; Vite+React+AntD+TS skeleton | `GET /actuator/health` (atau `/api/health`) OK; FE buka halaman kosong |
| **1.1.3** ✅ | Migrasi DB awal (Flyway/Liquibase) + koneksi app→Postgres | App start bersih; tabel migrasi ada |

#### Section 1.2 — Auth & Shell ✅
| Phase | Isi | Smoke |
|-------|-----|-------|
| **1.2.1** ✅ | Session cookie login/logout + seed SA `admin`/`Admin@123` | Login OK; logout; salah password ditolak — `scripts/smoke-1.2.1.sh` |
| **1.2.2** ✅ | Shell skeleton (sidebar menu stub) + Dashboard notebook kosong | Setelah login masuk shell; Dashboard kosong tanpa KPI — `scripts/smoke-1.2.2.sh` |

#### Section 1.3 — Akses (Menu / HAK / Limit) ✅
| Phase | Isi | Smoke |
|-------|-----|-------|
| **1.3.1** ✅ | User CRUD skeleton + **Aktifkan Menu** (termasuk `TELLER_*`, `SETTING_PENOMORAN`, `MASTER_COA`, `MASTER_TELLER`, `MASTER_KREDIT`) | User tanpa menu X tidak bisa buka X — `scripts/smoke-1.3.1.sh` |
| **1.3.2** ✅ | **HAK OTORISASI** + **Limit User** (`limit_teller`, `limit_reversal`; NULL=kosong) | SA punya semua HAK; field limit tersimpan — `scripts/smoke-1.3.2.sh` |
| **1.3.3** ✅ | Aturan SA aman (tidak nonaktif/hapus) + cabut hak diblok jika otor nyangkut (hook/stub siap) | SA tidak bisa dihapus; smoke menu/hak — `scripts/smoke-1.3.3.sh` / `scripts/smoke-1.3.sh` |

#### Section 1.4 — Setting & Master seed ✅
| Phase | Isi | Smoke |
|-------|-----|-------|
| **1.4.1** ✅ | **Penomoran** seed `KRD` + prefix `01` (digit); kunci setelah nomor pertama (flag/aturan) | Baca/ubah seed sebelum terkunci — `scripts/smoke-1.4.1.sh` |
| **1.4.2** ✅ | Master **Pusat** (1 seed) + **Produk** + **Bank & Kas** — CRUD skeleton | List/create/edit dasar OK — `scripts/smoke-1.4.2.sh` |
| **1.4.3** ✅ | Master **Parameter**: Auto Debet, JTO, Hari Libur, Kolek, Pelunasan Dipercepat — seed + form skeleton | Nilai seed terbaca; simpan ubah — `scripts/smoke-1.4.3.sh` |
| **1.4.4** ✅ | **COA** seed 5 root + menu **Master Teller / Master Kredit** stub awal; **Master Teller mapping** sudah live pull-forward di **4A.1.2** (penuh + jurnal = Module 6); PPKA live di 3.2 | Root COA ada; Master Teller/Kredit terbuka — `scripts/smoke-1.4.4.sh` / `scripts/smoke-1.4.sh` |

**Section 1.x selesai** → smoke Module 1: SA login → semua menu Setting/Master stub terbuka sesuai hak (`scripts/smoke-1.4.sh` bonus).

---

### MODULE 2 — Nasabah `[domain]` ✅

#### Section 2.1 — CRUD Perorangan ✅
| Phase | Isi | Smoke |
|-------|-----|-------|
| **2.1.1** ✅ | List + create wizard skeleton (field sesuai blueprint, validasi longgar); CIF auto `00001+`; NIK unik; upload lokal via `FILE_STORAGE_PATH_NASABAH`; wilayah cascade | Create nasabah → muncul di list — `scripts/smoke-2.1.1.sh` |
| **2.1.2** ✅ | Detail / edit / soft-nonaktif (tetap di DB & list) | Edit tersimpan; nonaktif tidak hilang — `scripts/smoke-2.1.2.sh` |
| **2.1.3** ✅ | **Handoff Module 3:** kontrak naming; `GET /api/debitur/lookup` (q + `aktifOnly`); GET detail boleh menu `KREDIT`; (wilayah sample V10 diganti master nasional di **2.1.4**) | Lookup hanya aktif; wilayah level=1 tidak kosong — `scripts/smoke-2.1.3.sh` |
| **2.1.4** ✅ | **Master wilayah nasional offline (Option A):** artifact `wilayah_master.csv.gz`; Flyway **V70** + `scripts/import-wilayah.sh`; kode Kemendagri bertitik; kode pos di kelurahan; cascade KTP+Domisili via `/api/wilayah` (tanpa wilayah.id) | Provinsi 38; cascade 4 level + kodePos — `scripts/smoke-2.1.4-wilayah.sh` |

**Kontrak Module 2 → 3 (terkunci — jangan dipecah):**

| Aturan | Nilai |
|--------|--------|
| Tabel / entity kanonik | `debitur` (`com.motokredit.debitur`) — **bukan** tabel `nasabah` paralel |
| Label UI / menu code | **Nasabah** / `NASABAH` |
| FK kredit (ikuti blueprint) | `debtor_id` → `debitur(id)` — **1 debitur : banyak kredit**; tabel kredit = `loan_contracts` |
| Anak debitur (internal) | `debitur_kontak_darurat.debitur_id` tetap (bukan FK kredit) |
| Pilih nasabah di form kredit | `GET /api/debitur/lookup?q=&aktifOnly=true` (default aktif saja); hak: `NASABAH` **atau** `KREDIT` |
| Detail ringkas | `GET /api/debitur/{id}` — hak sama (`NASABAH` \| `KREDIT`) |
| CRUD list/wizard | Tetap menu `NASABAH` saja; list menampilkan nonaktif juga |
| CIF | Sequence sendiri `debitur_cif_seq` (bukan Penomoran `KRD`/`01`) |
| Wilayah | Master nasional offline di Postgres (`wilayah`, **~91.599** baris, kode bertitik); load sekali per DB via Flyway **V70** atau `scripts/import-wilayah.sh`; runtime hanya `/api/wilayah` (bukan wilayah.id); cascade KTP+Domisili + autofill kode pos — `scripts/smoke-2.1.4-wilayah.sh`; sumber/atrtribusi: `data/wilayah/README.md` |
| Nonaktif | Soft flag `aktif=false`; **boleh** histori/link kredit lama; **jangan** pilih untuk draft kredit baru |
| Dropdown master di form kredit | Endpoint master tetap gate `MASTER_*`; SA punya semua menu — cukup untuk smoke; user operasional diberi menu master bila perlu |
| Produk smoke | Seed dummy `products` (kode `PRD-SMOKE`) — migrasi V11 |

---

### MODULE 3 — Kredit + Otorisasi + Agunan `[domain]` ✅

#### Section 3.1 — Kredit draft ✅ *(smoke runtime dilewati — no Docker)*
| Phase | Isi | Smoke |
|-------|-----|-------|
| **3.1.1** ✅ | CRUD kredit draft (API); wajib `debtor_id` + lookup; status `DRAFT_INPUT`; No. Ref Internal auto `REF/YYYY/XXXXX` | Script: `scripts/smoke-3.1.1.sh` — **skip runtime** (no Docker) |
| **3.1.2** ✅ | Biaya kredit: **stub aman** — simpan baris `nama` + `nominal` di draft (tanpa COA / Master Kredit penuh); live Master Kredit = Module 6 | Script: `scripts/smoke-3.1.2.sh` — **skip runtime** (no Docker) |
| **3.1.3** ✅ | Frontend skeleton: list + form draft (field minimal A) + pilih nasabah lookup + stub biaya | Route `/proses/kredit` |

#### Section 3.2 — Dropping + window otor ✅ *(smoke runtime dilewati — no Docker)*
| Phase | Isi | Smoke |
|-------|-----|-------|
| **3.2.1** ✅ | Dropping: pilih tukang otor (HAK, tanpa limit) + gate COA PPKA; tabel `master_kredit_ppka_coa` + leaf smoke; FE Master Kredit PPKA skeleton | Script: `scripts/smoke-3.2.1.sh` — **skip runtime** (no Docker) |
| **3.2.2** ✅ | Window otor: Minta Otorisasi / otor langsung + password; V15 `otorisasi_requests` + snapshots; cabut → draft; `PendingOtorisasiChecker` nyata; hook aktivasi 3.3 | Script: `scripts/smoke-3.2.2.sh` — **skip runtime** (no Docker) |
| **3.2.3** ✅ | Assignee Setuju/Tolak/Revisi + password; Inbox/Outbox; V16 `last_otor_keterangan`; FE `/proses/dropping` + `/proses/otorisasi` | Script: `scripts/smoke-3.2.3.sh` — **skip runtime** (no Docker) |

**Keputusan handoff Setuju (Section 3.2):** pola **A** — Setuju skeleton hanya password + putusan `DISETUJUI` + snapshot; lalu hook `DroppingAktivasiHook` (Section **3.3**) mengisi ACTIVE + nomor + rekening + jadwal + PPKA awal + Pair 1 stub.

#### Section 3.3 — Setuju → aktif ✅ *(smoke runtime dilewati — no Docker)*
| Phase | Isi | Smoke |
|-------|-----|-------|
| **3.3.1** ✅ | Setuju → `ACTIVE` + no. kontrak + rekening + jadwal flat (JT clamp) | Script: `scripts/smoke-3.3.sh` / `smoke-3.3.1.sh` — **skip runtime** (no Docker) |
| **3.3.2** ✅ | Snapshot thresh/mode denda + KOL=1 + **PPKA awal** + **jurnal Pair 1 stub** (bukan GL) | Script: `scripts/smoke-3.3.sh` / `smoke-3.3.2.sh` — **skip runtime** (no Docker) |

**Keputusan 3.3:** hook `DroppingAktivasiService` menggantikan stub; jurnal = tabel `activation_stub_journals` (opsi A); tanggal sistem sementara `LocalDate.now(Asia/Jakarta)`; seed PPKA% KOL1–5 = 1/5/15/50/100.

#### Section 3.4 — Agunan ✅ *(smoke runtime dilewati — no Docker)*
| Phase | Isi | Smoke |
|-------|-----|-------|
| **3.4.1** ✅ | Agunan wajib pilih 1 kredit; 1 kredit : banyak agunan; foto tanpa GPS; LTV di overview kredit; storage `FILE_STORAGE_PATH_AGUNAN` | Create agunan terikat kredit — `scripts/smoke-3.4.1.sh` — **skip runtime** (no Docker) |

**Keputusan 3.4.1:** tabel `agunan` + `agunan_foto` (V18); FK `loan_contract_id` wajib; lookup kredit semua status; overview kredit tampil daftar agunan + LTV (peringatan > 90%); edit/hapus agunan = phase berikutnya; path upload dipisah `FILE_STORAGE_PATH_NASABAH` / `FILE_STORAGE_PATH_AGUNAN`.

---

### MODULE 4A — Teller `[domain]` 🔄

#### Section 4A.1 — Setoran ✅ *(smoke runtime dilewati — no Docker)*
| Phase | Isi | Smoke |
|-------|-----|-------|
| **4A.1.1** ✅ | Lookup rekening ACTIVE → setoran TUNAI/TRANSFER → **saldo titipan**; tanggal sistem sementara `LocalDate.now(Asia/Jakarta)` | Script: `scripts/smoke-4A.1.1.sh` — **skip runtime** (no Docker) |
| **4A.1.2** ✅ | Gate Master Teller COA (“COA Belum diatur”) — **pull-forward minimal** (6 baris per user; jurnal AUTO GL = Module 6) | Script: `scripts/smoke-4A.1.2.sh` / `smoke-4A.1.sh` — **skip runtime** (no Docker) |

**Keputusan 4A.1:** V19 `teller_deposits` + `master_teller_coa_maps` + leaf smoke `110101`/`110201`/`210101`; overlimit **belum** (Section 4A.2); POST langsung → `POSTED`; snapshot `coa_debit_id`/`coa_credit_id` di deposit untuk jurnal Module 6; FE `/teller/setoran` + `/master/teller`.

#### Section 4A.2 — Overlimit ✅ *(smoke runtime dilewati — no Docker)*
| Phase | Isi | Smoke |
|-------|-----|-------|
| **4A.2.1** ✅ | Overlimit → window otor + `OTOR_TELLER` + limit ≥ nominal | Script: `scripts/smoke-4A.2.1.sh` — **skip runtime** (no Docker) |

**Keputusan 4A.2:** **Request-only** sampai Setuju — tidak buat baris `teller_deposits` saat MENUNGGU; payload di `otorisasi_requests.snapshot_ringkas`; Setuju (Inbox/MEJA) baru POSTED + naik `saldo_titipan` + isi `teller_deposits.otorisasi_request_id`. Banyak MENUNGGU boleh (tanpa unique baru). Filter kandidat `OTOR_TELLER`/`OTOR_REVERSAL` = HAK + limit ≥ nominal (limit NULL tidak muncul). Satu endpoint `POST /api/teller/setoran` (+ opsional `assigneeUserId`/`jalur`/`password`). Gate COA 4A.1.2 tetap dulu.

#### Section 4A.3 — Reversal ✅ *(smoke runtime dilewati — no Docker)*
| Phase | Isi | Smoke |
|-------|-----|-------|
| **4A.3.1** ✅ | List POSTED hari ini milik login; reverse penuh + alasan; mirror COA | Script: `scripts/smoke-4A.3.1.sh` — **skip runtime** (no Docker) |

**Keputusan 4A.3:** Tabel `teller_deposit_reversals` (V20) = bukti selalu (MENUNGGU_OTOR / POSTED / DITOLAK / REVISI). Unique partial: satu MENUNGGU + satu POSTED per deposit. Dalam limit → langsung REVERSED + saldo turun + mirror COA (Dr↔Cr dari snapshot setoran). Overlimit/limit kosong → window `OTOR_REVERSAL` (REMOTE/MEJA); Setuju baru efek saldo; Tolak/Revisi update status bukti, deposit tetap POSTED. FE `/teller/reversal`.

#### Section 4A.4 — Pelunasan dipercepat ✅ *(smoke runtime dilewati — no Docker)*
| Phase | Isi | Smoke |
|-------|-----|-------|
| **4A.4.1** ✅ | Hitung mode Master + penalty (`n`/`N` v0.24); selalu otor; bukti `teller_early_payoffs`; gate COA 4 pair | Script: `scripts/smoke-4A.4.sh` / `smoke-4A.4.1.sh` — **skip runtime** (no Docker) |
| **4A.4.2** ✅ | Setuju → potong titipan + `saldo_berjalan=0` + jadwal `PAID` + `PAID_OFF` + `saldo_ppka_tercatat=0` (+ sisa amor 4B.3) | Script: `scripts/smoke-4A.4.2.sh` — **skip runtime** (no Docker) |

**Keputusan 4A.4:** V21 `teller_early_payoffs` (bukti selalu MENUNGGU/POSTED/DITOLAK/REVISI). Preview hitung live Master Parameter (mode + penalty default; UI override %). Saldo titipan &lt; total → **tolak sebelum otor**. Selalu `OTOR_PELUNASAN_DIPERCEPAT` (tanpa limit; REMOTE/MEJA). Gate Master Teller 4 pasangan `PELUNASAN_*` → **“COA Belum diatur”**; snapshot COA di bukti saat POSTED (jurnal AUTO = Module 6). Setuju: potong titipan = total; **`saldo_berjalan → 0`**; semua baris belum PAID → `PAID`; kontrak → `PAID_OFF`; **PPKA domain-only** `saldo_ppka_tercatat → 0`; sisa amor diakui di 4B.3. FE `/teller/pelunasan`. Tanpa migrasi data lama PAID_OFF.                

---

### MODULE 4B — EOD `[domain]` 🔄

#### Section 4B.1 — Engine & tanggal sistem ✅ *(smoke runtime dilewati — no Docker)*
| Phase | Isi | Smoke |
|-------|-----|-------|
| **4B.1.1** ✅ | Tanggal sistem + trigger EOD manual (1 hari) | Script: `scripts/smoke-4B.1.sh` / `smoke-4B.1.1.sh` — **skip runtime** (no Docker) |

**Keputusan 4B.1:** V22 `system_business_date` (singleton, seed `(CURRENT_TIMESTAMP AT TIME ZONE 'Asia/Jakarta')::date`) + `eod_runs` (SUCCESS/FAILED; unique SUCCESS per tanggal ditutup). `SystemDateService` dipakai teller setoran/reversal/pelunasan + aktivasi drop + no. ref kredit. EOD = skeleton no-op langkah 1–6 saat 4B.1; sukses → D+1; `simulateFailure` (uji) → FAILED + tanggal tetap. Menu `PEMBUKUAN_EOD` → FE `/pembukuan/eod`. Multi-close beruntun UI **belum**. Auto debet = **4B.2**; amortisasi = **4B.3**; tunggak/PPKA = 4B.4–4B.5.

#### Section 4B.2 — Auto debet ✅ *(smoke runtime dilewati — no Docker)*
| Phase | Isi | Smoke |
|-------|-----|-------|
| **4B.2.1** ✅ | Potong titipan → OVERDUE→DUE; urutan dari **master kolek**; audit alokasi | Script: `scripts/smoke-4B.2.sh` / `smoke-4B.2.1.sh` — **skip runtime** (no Docker) |

**Keputusan 4B.2:** V23 `sisa_pokok`/`sisa_bunga` (awal = pokok/bunga) + tabel audit `auto_debet_allocations`. Promote `BEFOREDUE→DUE` jika `tgl_jto ≤ D` di awal langkah. Eligible: `OVERDUE` dulu (JTO paling awal, lalu `hari_tunggak` terbanyak) → `DUE`/`PARTIAL`; skip `BEFOREDUE` & `PAID`. Hanya kontrak `ACTIVE`; `saldo_titipan ≤ 0` → skip. Urutan P/B/D = master kolek by `kol_saat_ini`. Partial → `PARTIAL`; lunas komponen → `PAID`. Turunkan `saldo_berjalan` = potong pokok (aktivasi seed `saldo_berjalan = plafon`). **Jurnal GL `AUTO_DEBET_POKOK` / `AUTO_DEBET_BUNGA` / `AUTO_DEBET_DENDA` sudah live** di `AutoDebetService.run` (COA Master Produk; gate “COA Belum diatur”; 1 `postPair` per komponen; **tanpa backfill** alokasi lama). Mutasi nasabah tetap dari `auto_debet_allocations` (event jurnal `AUTO_DEBET_*` di-skip agar tidak dobel).

#### Section 4B.3 — Amortisasi biaya ✅ *(smoke runtime dilewati — no Docker)*
| Phase | Isi | Smoke |
|-------|-----|-------|
| **4B.3.1** ✅ | Pair 2 domain pada tanggal JTO; seed state saat aktivasi; pelunasan akui sisa; bukan lunas bayar | Script: `scripts/smoke-4B.3.sh` / `smoke-4B.3.1.sh` — **skip runtime** (no Docker) |

**Keputusan 4B.3:** V24 `loan_fee_amort_states` (`nominal_awal`, `tenor`, `jumlah_step_sudah`, `sisa_belum_diamor`, `baris_jto_terakhir_amor`) + audit `loan_fee_amort_steps` (`JTO_STEP` / `PENUTUP_STOP_AMOR` / `PENUTUP_PELUNASAN`). Seed saat aktivasi: **semua** `loan_contract_biaya` nominal &gt; 0 (skeleton sampai Module 6 filter flag COA + Pair 1/2). EOD langkah (2): jika `D = tgl_jto` baris k → `step_k` half-up `F/n`, step terakhir = sisa (§13.7). Trigger **bukan** lunas bayar. Live Master `isModeAmorLive` stub = selalu true (stop-amor penutup siap Module 6). Pelunasan Setuju → akui sisa. Gate titipan Pair 1 = **skip**. **Jurnal Pair 2 COA = Phase 6 (belum)**. Tunggak/PPKA/snapshot tetap SKIP sampai 4B.4–4B.5.

#### Section 4B.4 — Tunggak / denda / KOL ✅ *(smoke runtime dilewati — no Docker)*
| Phase | Isi | Smoke |
|-------|-----|-------|
| **4B.4.1** ✅ | `hari_tunggak` / libur + accrue denda + update KOL | Script: `scripts/smoke-4B.4.sh` / `smoke-4B.4.1.sh` — **skip runtime** (no Docker) |

**Keputusan 4B.4:** EOD langkah (3)+(4) di `TunggakDendaKolService`. Mode JTO global + `ParameterService.isLibur(D)`; thresh/mode denda dari **snapshot** `contract_balances`. Accrue akumulasi `denda += n × round_half_up(dasar × thresh/100)` (§13.2); stop generate sesuai 3 mode. Eligible: `tgl_jto ≤ D`, bukan `PAID`; `PAID`+wadah → skip pour + reset libur. Status: `hari_tunggak ≥ 1` → **OVERDUE** (termasuk bekas **PARTIAL**). KOL = band MECE dari `MAX(hari_tunggak)` baris belum PAID. **Tanpa tabel audit baru** — sumber kebenaran `installment_schedules` + `kol_saat_ini`. Auto debet tetap: tidak potong `BEFOREDUE`; OVERDUE prioritas JTO paling awal. **PPKA + snapshot = 4B.5 (SKIP)**.

#### Section 4B.5 — PPKA + snapshot ✅ *(smoke runtime dilewati — no Docker)*
| Phase | Isi | Smoke |
|-------|-----|-------|
| **4B.5.1** ✅ | PPKA target vs saldo; stub jurnal delta ≠ 0; snapshot baris; satu gagal → EOD gagal global + `eod_runs` FAILED | Script: `scripts/smoke-4B.5.sh` / `smoke-4B.5.1.sh` — **skip runtime** (no Docker) |

**Keputusan 4B.5:** EOD langkah (5)+(6). Gate 3 leaf PPKA → **“COA Belum diatur”**; KOL 3–5 tanpa Σ taksasi valid → **“Tidak dapat generate PPKA, harga taksasi kendaraan tidak ditemukan”**; satu gagal → rollback langkah 1–4 + tulis `eod_runs` FAILED (REQUIRES_NEW). `baki` = `saldo_berjalan`. Rumus §13.6; jurnal domain stub tabel **`eod_ppka_stub_journals`** (`PPKA_FORM`/`PPKA_ADJUST`) — **bukan GL** (Phase 6). Snapshot = V25 `installment_eod_snapshots` (semua baris kontrak ACTIVE; UI backdate menyusul). FE `/pembukuan/eod` copy updated.

---

### MODULE 5 — Collection `[domain]` ✅

#### Section 5.1 — Layar koleksi ✅
| Phase | Isi | Smoke |
|-------|-----|-------|
| **5.1.1** ✅ | List JTO — live `installment_schedules`; default ACTIVE + `tgl_jto ≤ D` + ≠ PAID; filter opsional range/min hari/KOL | Script: `scripts/smoke-5.1.1.sh` — **skip runtime** (no Docker) |
| **5.1.2** ✅ | List Kolek — **per kontrak** ACTIVE; KOL = `kol_saat_ini`; hari tunggak = MAX jadwal; filter KOL + min hari | Script: `scripts/smoke-5.1.2.sh` — **skip runtime** (no Docker) |
| **5.1.3** ❌ | ~~PTP skeleton~~ | **Dibatalkan** — tidak ada janji bayar; nasabah bayar langsung di **Teller** (setoran / pelunasan) |

**Keputusan 5.1.1:** Sumber = **live** jadwal (bukan snapshot EOD). Default tidak tampilkan BEFOREDUE jauh. Kolom UI: norek/kontrak, nama, no angs, tgl JTO, hari tunggak, sisa P/B, denda, KOL; label status waktu tidak wajib. FE `/collection/jto`.

**Keputusan 5.1.2:** Blueprint §5.9 — tampilan **per kontrak** (bukan per angsuran). Sumber KOL = `loan_contracts.kol_saat_ini` (diisi EOD dari MAX `hari_tunggak`). Agregat sisa P/B/denda dari baris ≠ PAID; `saldo_berjalan` dari `contract_balances`. Filter opsional: `kol`, `minHariTunggak`. FE `/collection/kolek`. Drill-down jadwal = menyusul.

**Keputusan 5.1.3 (batal):** **Tidak ada modul PTP.** Collection = pantau saja (JTO/Kolek). Penerimaan uang = **Teller** saja. Menu `COLLECTION_PTP` dicabut dari katalog assignable.

---

### MODULE 6 — Accounting `[domain]` ✅

#### Section 6.1 — COA penuh ✅
| Phase | Isi | Smoke |
|-------|-----|-------|
| **6.1.1** ✅ | Tree 5 level; hanya leaf L5; flag amor parent + cascade; CRUD anak; root terkunci; V27 remap smoke | Script: `scripts/smoke-6.1.1.sh` — **skip runtime** (no Docker) |

**Keputusan 6.1.1:** Opsi A — leaf smoke L2 (`110101`/`110201`/`210101`/`110901`/`410901`/`510901`) diganti pohon L5 (`111101`/`121101`/`211101`/`191101`/`411101`/`511101`) + remap Master Teller/PPKA/snapshot teller. `listLeaves` = `level=5` saja. Create berurutan + pola kode; amortisasi L2–L4 cascade ke keturunan. Hapus: root / `used_flag` / punya anak ditolak. FE `/master/coa` dua panel skeleton (Tree + detail). Pembukuan COA = redirect. Jurnal AUTO / Pair Master Kredit = **6.2+**.

#### Section 6.2 — Master Teller / Kredit ✅ *(smoke runtime dilewati — no Docker)*
| Phase | Isi | Smoke |
|-------|-----|-------|
| **6.2.1** ✅ | Aturan hapus COA: `CoaService.markUsed` dari Master Teller + PPKA; DELETE terpakai ditolak | Script: `scripts/smoke-6.2.1.sh` — **skip runtime** (no Docker) |
| **6.2.2** ✅ | Master Kredit jenis biaya Pair 1/2 + binding form kredit + gate drop; PPKA tetap; seed amor filter mode | Script: `scripts/smoke-6.2.2.sh` — **skip runtime** (no Docker) |

**Keputusan 6.2:** Mapping saja — **jurnal AUTO / GL = 6.3**. **6.2.1:** mark `used_flag` terpusat di `CoaService` (Teller + PPKA sudah mark-on-save). **6.2.2:** V28 `master_kredit_jenis_biaya` (nama + Pair 1/2 + `used_flag`); validasi 0/1/2 amor (§12.15); `loan_contract_biaya.master_kredit_jenis_biaya_id`; form kredit Select jenis; gate drop/Setuju Pair 1/2 + titipan jika Pair1 Dr = Cr SETORAN Master Teller; seed amortisasi hanya mode amor; `isModeAmorLive` baca Master. FE `/master/kredit` tabel jenis + PPKA. Stub Pair1 activation isi COA IDs (bukan GL).

#### Section 6.3 — Jurnal & GL ✅ *(smoke runtime dilewati — no Docker)*
| Phase | Isi | Smoke |
|-------|-----|-------|
| **6.3.1** ✅ | Jurnal AUTO dari mapping + nominal; GL; cek A=K+M di EOD | Script: `scripts/smoke-6.3.1.sh` — **skip runtime** (no Docker) |

**Keputusan 6.3.1:** `journal_entries` + `journal_lines` + `gl_balances` (V29). Engine `JurnalService.postPair` (Dr=Cr, markUsed). Wire: setoran / reversal / pelunasan 4 komponen + PPKA muntah / Pair1 drop / Pair2 amor EOD+pelunasan / PPKA EOD / **auto debet P/B/D** (`AUTO_DEBET_*`). **Tanpa** jurnal manual. Modal efektif = M+P−B. EOD gagal jika neraca tidak klop. FE `/pembukuan/jurnal` + `/pembukuan/gl` skeleton. Mapping sumber dana `LOAN_DISBURSED` tetap menyusul.

---

### MODULE U — UI polish `[UI polish]` ⏸

**Ditunda.** Kerjakan setelah Module domain yang relevan stabil.  
Isi nanti: pixel mockup login/shell, form rapi, window otor diperjelas, dll.  
**Jangan** selipkan ke Section `[domain]`.

---

## Cara generate prompt (template)

User nanti minta per **Section**, contoh:

> Kerjakan **Section 1.1 — Scaffold & Infra** sesuai overview.  
> Kerjakan **Phase demi Phase** (1.1.1 → 1.1.2 → 1.1.3).  
> Tiap Phase: domain + DB migrasi yang benar + **UI skeleton minimal** saja.  
> **Jangan** UI polish.  
> Setelah tiap Phase: jalankan / tuliskan hasil **smoke**.  
> Jangan loncat ke Section lain.

---

## Sidebar (ringkas — detail §7 blueprint)

```
Dashboard | Setting (User | Aktifkan Menu | Limit User | Penomoran) | Master
  (Pusat | Produk | Parameter←Auto Debet + JTO + Hari Libur + Kolek + Pelunasan Dipercepat
  | Bank & Kas | Chart of Account | Master Teller | Master Kredit)
| Teller (Setoran | Reversal | Pelunasan Dipercepat) | Proses Pinjam
  (Nasabah, Kredit, Dropping, Otorisasi←Inbox/Outbox, Agunan, Jadwal)
| Pembukuan (COA | EOD | Jurnal* | GL*) | Collection (JTO | Kolek) | Laporan* | Notifikasi* | Bantuan* | Log*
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
| Teller **TUNAI/TRANSFER** → **saldo titipan** | Bayar langsung ke jadwal tanpa saldo |
| Master Teller/Kredit mapping + jurnal AUTO | Sumber dana drop multi-COA; `AUTO_DEBIT` mapping penuh (menyusul) |
| **Reversal** setoran tanggal sistem hari ini | Reverse lewat tanggal / partial |
| **Pelunasan dipercepat** (rumus v0.24) + muntahkan PPKA + sisa amor | Reversal pelunasan; refund sisa titipan (NOTE); pixel UI menyusul |
| Auto debet = langkah EOD; thresh/mode snapshot; urutan dari **kolek** | Auto debet manual; jam EOD terjadwal |
| Hari libur + mode JTO + hari tunggak | — |
| Kolek 1–5 MECE + PPKA% + **flow PPKA v0.27** | — |
| **Amortisasi biaya kredit v0.28** (Pair 1/2, trigger JTO) | Amortisasi ikut lunas bayar; checkbox amor di Master Kredit |
| Tanggal sistem + EOD manual multi-close | UI EOD 1-klik beruntun (note) |
| Agunan — **1 kredit : banyak agunan** | GPS; N:N; agunan wajib sebelum drop |
| Collection JTO/Kolek + pembukuan COA/jurnal/GL | **PTP** (janji bayar); Fitur Laporan, dashboard angka, PDF; Audit Trail akhir |
| Master COA + Master Teller/Kredit + **PPKA 3 leaf di Kolektabilitas** | Seed COA leaf default; soft-nonaktif COA terpakai |
| Satu pusat; Dashboard + popup otor | Multi-cabang |
| Validasi field longgar dulu; **UI skeleton** dulu | Hard-wajib; slip print; **UI polish** (Module U) |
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
7c. **EOD 4B** = auto debet (urutan **KOL**) → **amortisasi biaya (JTO)** → tunggak/pour/denda → update KOL → **PPKA** → snapshot → D+1.  
7d. **Urutan P/B/D** = master kolek global (bukan snapshot Auto Debet).  
7e. **`hari_tunggak` / `hari_tunggak_libur`**; 2 mode JTO; hari libur 3 lapisan.  
7f. **Pelunasan dipercepat** = Master global mode+penalty; selalu otor; Setuju → `PAID_OFF` + muntahkan PPKA + **sisa amor**; mode 3 `n=max(0,tgl−jto−1)`, `N=jto_berikut−jto`; §12.8 F / §13.5.  
7g. **COA** = Master → Chart of Account; root ASET…BEBAN terkunci; 5 level; hanya leaf; flag amor di parent.  
7h. **Master Teller** = per user; setoran + pelunasan Dr/Cr; reversal = mirror; gate **“COA Belum diatur”**.  
7i. **Master Kredit** = global; jenis biaya dinamis + Pair 1/2 (amor dari COA).  
7j. **PPKA** = mapping 3 leaf di **Kolektabilitas**; target vs saldo tercatat; KOL1–2 baki×%; KOL3–5 (baki−ΣT×80%)×% atau 0; jurnal hanya delta ≠ 0; EOD gagal global jika COA/taksasi gagal.  
7k. **Amortisasi biaya** = Pair 1 drop + Pair 2 per JTO; **bukan** lunas bayar; live Master; half-up + sisa di step terakhir / penutup — §5.12 / §13.7.  
7l. **Jurnal** = otomatis dari mapping + nominal. Neraca EOD `A=K+M`.  
8. **Monorepo** + session cookie + Ant Design + **MotoKredit**.  
9. **Tanpa GPS**; foto upload biasa.  
10. Implementasi = **Module → Section → Phase**; UI skeleton dulu; polish = Module U.  
11. Detail → `BLUEPRINT-SISTEM-KREDIT.md` **v0.28**.

---

## Salah arah / versi lama (jangan diikuti)

| ❌ Salah / usang | ✅ Yang benar (v0.28 + pecahan coding) |
|------------------|----------------------------------------|
| Code semua Phase 1 sekaligus tanpa smoke | **Section → Phase** kecil + smoke tiap Phase |
| Campur UI polish ke Foundation/Nasabah | UI skeleton saja; polish = **Module U** |
| Schema asal `ddl-auto` tanpa migrasi | **Migrasi** + seed idempotent |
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
| Alokasi bayar di teller ke jadwal | Teller → **saldo titipan**; potong di **auto debet EOD** |
| Urutan P/B/D di Auto Debet + snapshot Setuju | Urutan dari **master kolek** (global langsung) |
| Nama field `hari_telat` / status `FUTURE` | `hari_tunggak` (+ libur); `BEFOREDUE` |
| Bucket DPD bebas tanpa master | **KOL 1–5** MECE di master |
| Denda timpa `× hari` | Denda **akumulasi** (+ pour `n×` delta) |
| Label “fee” pelunasan | Label UI **penalty** |
| `n = tgl − jto` | `n = tgl − jto − 1` |
| Master Teller global | **Per user** |
| Reversal punya mapping COA sendiri | **Mirror** setoran asal |
| Jurnal diisi manual teller | **Auto** dari Master + nominal |
| Checkbox amortisasi di Master Kredit | Mode amor = **flag COA** saja |
| Amortisasi ikut lunas bayar | Trigger = **tanggal JTO** di EOD |
| Snapshot COA biaya saat Setuju (untuk amor) | Mapping amortisasi **live** Master Kredit |

---

## Urutan kerja (saat coding diminta)

```
Module 1   Foundation          ← ✅ selesai
Module 2   Nasabah             ← ✅ Section 2.1 selesai
Module 3   Kredit + Otor + Agunan  ← ✅ Section 3.1–3.4 selesai
Module 4A  Teller                  ← ✅ selesai
Module 4B  EOD                     ← ✅ selesai (4B.1–4B.5)
Module 5   Collection              ← ✅ selesai (JTO + Kolek; **tanpa PTP**)
Module 6   Accounting              ← ✅ **6.1–6.3 selesai**; note: mapping `AUTO_DEBIT` P/B/D + sumber dana drop menyusul
Module U   UI polish           ← berikutnya domain-stable, jangan campur
Kemudian   Validasi + multi-cabang + UI EOD
Terakhir   Audit / Laporan / KPI
```

**Sekarang:** Module **6** Accounting ✅ (Jurnal AUTO + GL + neraca).  
**Langkah kamu:** note `AUTO_DEBIT` / sumber dana, atau **Module U** polish — atau sesi dokumen berikutnya.

---

## Riwayat singkat overview

| Tanggal | Catatan |
|---------|---------|
| 2026-10-05 | **Jurnal auto debet live:** `AUTO_DEBET_POKOK/BUNGA/DENDA` di `AutoDebetService` (COA Master Produk; gate COA; tanpa backfill); mutasi nasabah anti-dobel di `LaporanNasabahService`; note 4B.2/6.3.1 + smoke-4B.2 diperbarui (bukan lagi “Phase 6 skip”) |
| 2026-10-03 | **Phase 2.1.4 ✅ Master wilayah nasional offline (Option A):** ganti seed sample V10; artifact `wilayah_master.csv.gz` (cahyadsn/wilayah + wilayah_kodepos); Flyway **V70** + `scripts/import-wilayah.sh`; smoke `scripts/smoke-2.1.4-wilayah.sh`; runtime tanpa internet / tanpa wilayah.id |
| 2026-09-29 | **PPKA mapping 3 leaf** dipindah dari Master Kredit → **Kolektabilitas** (V37 `kolektibilitas_ppka_coa`; `GET/PUT /api/master/parameter/kolektibilitas/ppka`; FE KolektibilitasPage) |
| 2026-09-28 | **Section 6.3 ✅:** 6.3.1 V29 jurnal+GL; AUTO wire setoran/reversal/pelunasan/Pair1/Pair2/PPKA; EOD gate neraca; FE Jurnal/GL; smoke **runtime skip** |
| 2026-09-28 | **Section 6.2 ✅:** 6.2.1 `CoaService.markUsed` + smoke; 6.2.2 V28 jenis biaya Pair 1/2 + binding kredit + gate drop; FE Master Kredit; smoke **runtime skip** → lanjut **Section 6.3** |
| 2026-09-28 | **Phase 6.1.1 ✅:** V27 smoke L2→pohon L5; CRUD COA + amor cascade; leaves = level 5; FE dua panel skeleton; smoke-6.1.1 **runtime skip** → lanjut **Section 6.2** |
| 2026-09-28 | **Keputusan:** **PTP dibatalkan** — bayar hanya Teller; Module 5 = JTO+Kolek ✅; menu `COLLECTION_PTP` dicabut; lanjut **Module 6** |
| 2026-09-28 | **Patch 4A pelunasan:** Setuju → `contract_balances.saldo_berjalan=0` (tanpa migrasi data lama) |
| 2026-09-28 | **Phase 5.1.2 ✅:** API `GET /api/collection/kolek` per kontrak ACTIVE; KOL + MAX hari tunggak; filter kol/minHari; FE `/collection/kolek`; smoke-5.1.2 **runtime skip** |
| 2026-09-28 | **Phase 5.1.1 ✅:** API `GET /api/collection/jto` live jadwal; default ACTIVE + tgl_jto≤D + ≠PAID; filter range/min hari/KOL; FE `/collection/jto`; smoke-5.1.1 **runtime skip** → lanjut **5.1.2** |
| 2026-09-28 | **Section 4B.4 ✅:** `TunggakDendaKolService` — hari tunggak/libur/pour + accrue denda + OVERDUE (inkl. PARTIAL) + KOL MECE; tanpa tabel audit baru; PPKA/snapshot SKIP; smoke-4B.4 **runtime skip** → lanjut **Section 4B.5** |
| 2026-09-28 | **Section 4B.3 ✅:** V24 `loan_fee_amort_states` + `loan_fee_amort_steps`; seed aktivasi; EOD JTO step half-up; pelunasan akui sisa; jurnal Pair 2 **Phase 6**; live Master/Pair 1–2 = Module 6 stub; smoke-4B.3 **runtime skip** → lanjut **Section 4B.4** |
| 2026-09-28 | **Section 4B.2 ✅:** V23 `sisa_pokok`/`sisa_bunga` + `auto_debet_allocations`; promote DUE; OVERDUE→DUE urutan kolek; audit; `saldo_berjalan`↓=pokok; jurnal AUTO_DEBIT **Phase 6**; smoke-4B.2 **runtime skip** → lanjut **Section 4B.3** |
| 2026-09-28 | **Section 4B.1 ✅:** V22 `system_business_date` + `eod_runs`; `SystemDateService` refactor teller/aktivasi; EOD skeleton sukses→D+1 / simulateFailure→tetap; menu `PEMBUKUAN_EOD` + FE `/pembukuan/eod`; smoke-4B.1 **runtime skip** → lanjut **Section 4B.2** |
| 2026-09-28 | **Section 4A.4 ✅ (Module 4A selesai):** V21 `teller_early_payoffs`; hitung mode Master + penalty `n`/`N` v0.24; selalu `OTOR_PELUNASAN_DIPERCEPAT`; tolak jika saldo &lt; total sebelum otor; gate COA 4 pair pelunasan; Setuju → potong titipan + PAID + `PAID_OFF` + PPKA=0 (sisa amor skip); FE `/teller/pelunasan`; smoke-4A.4 **runtime skip** → lanjut **Module 4B** |
| 2026-09-28 | **Section 4A.3 ✅:** V20 `teller_deposit_reversals`; list eligible POSTED hari ini; reverse penuh + alasan; mirror COA; overlimit `OTOR_REVERSAL`; bukti selalu (sukses/tolak/revisi/menunggu); FE `/teller/reversal`; smoke-4A.3.1 **runtime skip** → lanjut **Section 4A.4** |
| 2026-09-28 | **Section 4A.2 ✅:** overlimit setoran + `OTOR_TELLER`; kandidat filter limit; POST branched (langsung / REMOTE MENUNGGU / MEJA Setuju); Inbox putusan Setuju→POSTED+saldo; request-only (no draft deposit); FE window otor di `/teller/setoran`; smoke-4A.2.1 **runtime skip** → lanjut **Section 4A.3** |
| 2026-09-28 | **Section 4A.1 ✅:** V19 `teller_deposits` + `master_teller_coa_maps`; leaf smoke teller; lookup norek ACTIVE; POST setoran → saldo titipan; gate **COA Belum diatur**; FE `/teller/setoran` + Master Teller skeleton; overlimit defer 4A.2; smoke-4A.1 **runtime skip** → lanjut **Section 4A.2** |
| 2026-09-28 | **Section 3.4 ✅:** V18 `agunan` + `agunan_foto`; wajib `loan_contract_id`; lookup kredit semua status; LTV di overview kredit; FE `/proses/agunan`; path `FILE_STORAGE_PATH_NASABAH` / `FILE_STORAGE_PATH_AGUNAN`; smoke-3.4.1 **runtime skip** → lanjut **Module 4A** |
| 2026-09-28 | **Section 3.3 ✅:** Setuju → `ACTIVE` + nomor kontrak/rekening + jadwal flat (JT clamp) + snapshot thresh/mode + KOL=1 + PPKA awal + Pair 1 stub jurnal; V17; FE tanggal mulai + nomor di list; smoke-3.3 **runtime skip** → lanjut **Section 3.4** |
| 2026-09-28 | **Section 3.2 ✅:** 3.2.3 Inbox/Outbox + putusan Tolak→`DITOLAK` / Revisi→draft+`last_otor_keterangan` / Setuju→DISETUJUI defer 3.3; FE `/proses/dropping` + `/proses/otorisasi`; smoke-3.2.3 **runtime skip** → lanjut **Section 3.3** |
| 2026-09-28 | **Phase 3.2.2 ✅:** V15 `otorisasi_requests` + `otorisasi_snapshots`; Minta → `MENUNGGU_OTORISASI_DROPPING`; Setuju langsung (password login assignee) → `DISETUJUI` + snapshot, aktivasi defer 3.3; cabut → `DRAFT_INPUT`; `DbPendingOtorisasiChecker`; smoke-3.2.2 **runtime skip** → lanjut **3.2.3** |
| 2026-09-28 | **Phase 3.2.1 ✅:** V14 `master_kredit_ppka_coa` + leaf smoke; `GET/PUT /api/master/kredit/ppka`; `GET /api/otorisasi/kandidat?jenis=DROPPING_KREDIT`; `GET /api/kredit/{id}/dropping/preflight` gate **COA Belum diatur**; FE Master Kredit PPKA skeleton; smoke-3.2.1 **runtime skip** → lanjut **3.2.2** |
| 2026-09-28 | **Section 3.1 code ✅:** V12 `loan_contracts` + V13 biaya stub; API `/api/kredit`; FE `/proses/kredit`; No. Ref `REF/YYYY/XXXXX`; smoke scripts ada, **runtime skip (no Docker)** → lanjut **Section 3.2** |
| 2026-09-28 | **Prep Section 3.1:** FK kredit dikunci `debtor_id` (blueprint); seed produk `PRD-SMOKE` (V11); biaya draft = stub nama+nominal; dropdown master tetap `MASTER_*` (SA punya semua menu) |
| 2026-09-28 | **Phase 2.1.3** handoff Module 3: overview Module 2 ✅; kontrak naming; lookup `aktifOnly`; GET boleh `KREDIT`; seed wilayah sample; smoke-2.1.3 |
| 2026-09-28 | **Section 2.1 ✅** Phase 2.1.2 detail/edit/soft-nonaktif + smoke-2.1.2; Module 2 Nasabah selesai → **Module 3** |
| 2026-09-28 | **Phase 2.1.1** Debitur list+create wizard; CIF `00001+`; NIK unik+pesan CIF; wilayah cascade (seed belakangan); `FILE_STORAGE_PATH_NASABAH` (dulu `FILE_STORAGE_PATH`); smoke-2.1.1 |
| 2026-09-28 | **Section 1.4 ✅** (Penomoran + Pusat/Produk/BankKas + Parameter + COA 5 root + stub Teller/Kredit; smoke 1.4.x / 1.4.sh); posisi → **Module 2 Nasabah** |
| 2026-09-28 | **Phase 1.4.3 ✅** (Parameter Auto Debet/JTO/Libur/Kolek/Pelunasan + MECE + smoke-1.4.3); lanjut **1.4.4** |
| 2026-09-28 | **Phase 1.4.2 ✅** (Pusat seed 1 + Produk CRUD + BankKas BANK\|KAS + smoke-1.4.2); lanjut **1.4.3** |
| 2026-09-28 | **Phase 1.4.1 ✅** (Penomoran singleton seed KRD/01 + kunci edit + UI skeleton + smoke-1.4.1); lanjut **1.4.2** |
| 2026-09-28 | **Section 1.3 ✅** (menu-based access + HAK OTORISASI + Limit User + SA aman + smoke 1.3.x); aktif → **Section 1.4 Setting & Master seed** |
| 2026-09-28 | **Section 1.2 ✅** (session cookie + seed SA + shell/dashboard skeleton + smoke scripts); aktif → **Section 1.3 Akses** |
| 2026-09-28 | **Section 1.1 ✅** (scaffold monorepo + health + Flyway baseline); aktif → **Section 1.2 Auth & Shell** |
| 2026-09-17 … 2026-09-24 | Lihat commit/history blueprint v0.1–v0.21 |
| 2026-09-24 | **Sync v0.21:** denda akumulasi + snapshot angsuran post-EOD |
| 2026-09-25 | **Sync v0.22:** JTO + hari libur + hari tunggak + kolek |
| 2026-09-25 | **Sync v0.23:** pelunasan dipercepat arah/note + HAK/menu |
| 2026-09-25 | **Sync v0.24:** kunci `n=10` formula + `N`=JTO→JTO berikutnya |
| 2026-09-25 | **Sync v0.25:** COA Chart of Account (5 root, 5 level, leaf only, UI tree) |
| 2026-09-25 | **Sync v0.26:** Master Teller (per user) + Master Kredit (global biaya); auto jurnal; gate COA |
| 2026-09-25 | **Sync v0.27:** PPKA pencadangan (flow + rumus + mapping 3 leaf); EOD langkah (4 saat itu); pelunasan muntahkan segera |
| 2026-09-25 | **Sync v0.28:** Amortisasi biaya kredit (Pair 1/2, trigger JTO, live Master); EOD langkah amor=(2), PPKA=(5) |
| 2026-09-26 | **Pecahan coding:** Module → Section → Phase; UI skeleton vs Module U polish; smoke per Phase; DB migrasi; checklist siap mesin (JDK/Node/Docker/Postgres) |
