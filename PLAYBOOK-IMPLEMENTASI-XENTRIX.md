# Playbook Implementasi Xentrix

> **Status:** v1.5 — **sumber kebenaran eksekusi coding** (urutan, conflict resolution, DoD per phase)  
> **Tanggal:** 21 November 2026  
> **Bahasa:** Indonesia (selaras blueprint)  
> **Domain SoT (tetap berlaku):**  
> - `BLUEPRINT-CORE-XENTRIX.md` (v0.49)  
> - `BLUEPRINT-EDGE-XENTRIX.md` (v0.19)  
> - `BLUEPRINT-CABANG-XENTRIX.md` (v0.23)  
> - `BLUEPRINT-HQ-XENTRIX.md` (v0.3)  
> - `BLUEPRINT-PERSEDIAAN-XENTRIX.md` (v0.1)  
> **Cara pakai:** 1 phase = 1 agent tab baru. Copy blok `PHASE …` saja. Setelah DoD lulus → **cek balik** companion MD yang disebut di phase itu. Jangan loncat phase tanpa prasyarat.  
> **Jumlah phase copy-paste:** lihat **§0.9 Indeks phase** (**86** blok `PHASE x.y`).

---

## Section 0 — Aturan operasi (wajib dibaca sekali)

### 0.1 Hierarki kebenaran

| Lapisan | File | Peran |
| --- | --- | --- |
| Domain | Lima `BLUEPRINT-*-XENTRIX.md` | Apa yang benar secara bisnis |
| Eksekusi | **Dokumen ini** | Urutan coding, conflict resolution, DoD, migrasi |
| Runtime | Kode + Flyway di repo | Kebenaran faktual hari ini |

Jika blueprint saling bentrok → **lihat §0.2**. Jika playbook bentrok dengan blueprint terkunci baru → **update playbook**, jangan diam-diam mengubah domain.

### 0.2 Conflict resolution (canonical)

| Topik | Canonical (ikuti) | Deprecated / jangan ikut |
| --- | --- | --- |
| Master mapping teller/transaksi | **`MASTER_TRANSAKSI`** (Cabang §2 no.24 + runtime) | Teks CORE §12.14 **`MASTER_TELLER`** |
| Hak overlimit transaksi | **`OTOR_TRANSAKSI`** (+ limit jenis) | CORE **`OTOR_TELLER`** |
| Laporan keuangan / operasional | Menu & pixel **hidup** (Cabang §17–§19; EDGE laporan) | CORE §7 “Segera hadir” untuk menu yang sudah ada di runtime |
| Collection permukaan | `/pelaporan/angsuran` (Cabang §19.9) | CORE Phase 5 dual Collection lama jika sudah redirect |
| Hak Persediaan | **`OTOR_PERSEDIAAN`** (Persediaan §0) — **wajib** masuk daftar Cabang §14 saat coding §14 | Tidak ada di daftar lama CORE |
| ML Persediaan | TERBATAS kunci **`PERSEDIAAN`** (Cabang §17.3; Persediaan §6 pointer status) | Jangan anggap kunci ML masih “belum di Cabang” |
| Urutan makro coding | **EDGE → Cabang → HQ**; Persediaan **boleh paralel** EDGE | CORE §8 “multi-cabang Kemudian / Laporan Terakhir” sebagai antrian coding sekarang |
| Versi header CORE | **v0.49** (header = body pointer terkini) | Jangan coding berdasarkan nomor header usang |

### 0.3 Aturan Flyway / database (penting — Skyway)

1. Migrasi terakhir di monorepo ini saat playbook ditulis = **V105**.  
2. **Semua** perubahan schema berikutnya = file **baru** `V106__….sql`, lalu `V107__….sql`, dst.  
3. **Dilarang** mengedit / menimpa `V1`–`V105` (dan migrasi Skyway yang sudah jalan di DB produksi/lab).  
4. Satu phase boleh 0–N migrasi baru; catat nomor di DoD.  
5. Data backfill (mis. `home_branch=001`, sisip kode cabang di nomor) = migrasi **terpisah** atau skrip sekali jalan yang disebut di phase — bukan “ubah di tempat” tanpa jejak.  
6. Jangan bump `app.version` / `VERSION` **hanya** karena spek/playbook; bump hanya saat rilis artefak (lihat proses patch HQ/releases).

### 0.4 Aturan agent tab

1. Copy **satu** blok `PHASE x.y` ke tab baru.  
2. Baca **Sources** dulu; jangan improvisasi open items (§ parking lot).  
3. Selesai coding → jalankan **DoD / smoke**.  
4. **Wajib cek balik** companion MD (daftar di akhir phase).  
5. Jika bentrok spek / ambiguitas → **Stop & tanya** (jangan tebak).  
6. UI, popup, warning, pesan validasi = **Bahasa Indonesia**.  
7. Jangan kerjakan Out of scope phase lain “sekalian”.  
8. Persediaan (Section 9) boleh jalan **paralel** dengan Section 2–8 EDGE, selama tidak menyentuh file yang sedang diubah phase EDGE aktif (koordinasi manusia).

### 0.5 Template mental tiap phase

```text
PHASE x.y — <judul>
Sources: …
Prasyarat: …
In scope: …
Out of scope: …
Migrasi DB: none | V1xx__… (NEW only)
Langkah: …
DoD / smoke: …
Stop & tanya jika: …
Cek balik MD: …
```

### 0.6 Parking lot — jangan diisi agent tanpa keputusan manusia

| Item | Sumber |
| --- | --- |
| Format string token exact `CORE-`/`EDGE-`/`BRANCH-` + migrasi token v2 tanpa `kind` | HQ §8 · EDGE §99 |
| Multi-Edge per company | Cabang §10 · EDGE |
| Vendor VPS / domain / port lab | EDGE §6.7 |
| Pesan UI exact string BRANCH/RAK/nonaktif (selain yang sudah di Gate A / §18) | Cabang §10 |
| Tool UI perbaikan tag jurnal kosong | Cabang §10 |
| Pixel opsional Jadwal/Pelunasan filter cabang | Cabang §19.11 → phase **15.16** (skip default) |
| Folder exact HQ (`hq/` vs tipis) | HQ §8 |
| `menu_code` exact beberapa master EDGE yang “menyusul” | EDGE §99 — **tetapkan di phase terkait**, jangan bentrok nama |

### 0.7 Matriks paralelisme

| Boleh paralel | Gate keras (tunggu) |
| --- | --- |
| Section 9 Persediaan ‖ Section 2–8 EDGE | Section 10 Cabang **setelah** EDGE fondasi user/push minimal (P2.x) + smoke EDGE relevan |
| Hygiene MD ‖ apa saja (dokumen only) | Section 16 harden EDGE×Cabang setelah Cabang §7–§8 fields hidup |
| — | Section 17 HQ setelah redeem BRANCH + Master Cabang + verifier `kind` |
| Lab EDGE §6 (ops) setelah coding modul | Jangan coding Cabang §13 sebelum model tag jurnal + RAK ada |

### 0.8 Urutan makro (ringkas)

```text
Section 1  Hygiene dokumen
Section 2  EDGE fondasi (lisensi gate, topologi, user push, login+wajah)
Section 3  EDGE Absensi + Kehadiran CORE (single-point dulu)
Section 4  EDGE BAP
Section 5  EDGE Foto Agunan / Model AI
Section 6  EDGE Denah
Section 7  EDGE Collector
Section 8  EDGE Otorisasi Web + email
Section 9  Persediaan (paralel OK) — CORE + pola Cabang single-office
Section 10 Cabang fondasi (BRANCH + Master Cabang + home_branch)
Section 11 Penomoran + migrasi nomor/data
Section 12 RAK + tag jurnal + Gate EOD A/B/C
Section 13 Resolve jurnal per menu §13.1–§13.12
Section 14 Hak/Limit §14 (+ OTOR_PERSEDIAAN)
Section 15 CIF + Master Laporan + filter 000 + pixel §19 (+ Persediaan)
Section 16 Harden EDGE × Cabang (§2.14 / Denah Origin / Collector §19.12)
Section 17 HQ (lisensi + package zip)
Section 18 Closeout CORE (Manual Debet wipe / EOD 1b) + audit coverage
Section 19 Lab ops EDGE §6 (opsional setelah coding)
```

### 0.9 Indeks phase (cepat cari / copy)

| Section | Phase |
| --- | --- |
| 1 Hygiene | 1.1 · 1.2 |
| 2 EDGE fondasi | **2.0** · 2.1 · 2.2 · 2.3 · 2.4 · 2.5 · **2.6** |
| 3 Absensi | 3.1 · 3.2 · 3.3 · 3.4 |
| 4 BAP | 4.1 · 4.2 · 4.3 |
| 5 Foto AI | 5.1 · 5.2 |
| 6 Denah | **6.0** · 6.1 · 6.2 · 6.3 |
| 7 Collector | 7.1 · 7.2 · 7.3 · 7.4 · 7.5 · 7.6 |
| 8 Otor Edge | 8.1 · 8.2 |
| 9 Persediaan ‖ | 9.1 · 9.2 · 9.3 · 9.4 · 9.5 |
| 10 Cabang fondasi | 10.1 · 10.2 · 10.3 |
| 11 Penomoran | 11.1 · 11.2 |
| 12 RAK/tag/EOD gate | 12.1 · 12.2 · 12.3 · **12.4** |
| 13 Resolve §13 | 13.1 … 13.12 |
| 14 Hak/Limit | 14.1 · 14.2 |
| 15 ML + pixel | 15.1 … 15.15 · **15.16** (opsional) |
| 16 Harden EDGE×Cabang | 16.1 · 16.2 · 16.3 |
| 17 HQ | 17.1 · 17.2 · 17.3 |
| 18 Closeout | 18.1 · 18.2 · 18.3 |
| 19 Lab ops | 19.1 · 19.2 · 19.3 |

**Job sync yang wajib punya implementasi** (jangan ada yang orphan):

| Job | Arah | Phase |
| --- | --- | --- |
| Push User | Core→Edge | 2.4 |
| Push Kehadiran | Core→Edge | 3.1 / 16.1 |
| Import Absensi | Core←Edge | 3.3 |
| Tarik BAP | Core←Edge | 4.2 |
| Cek Ulang Model AI Foto Agunan | internal Core | 5.2 |
| Push Denah Lokasi | Core→Edge | 6.3 |
| Push Pool Collector | Core→Edge | 7.2 |
| Tarik Feedback Collector | Core←Edge | 7.3 |
| Push Snapshot Angsuran | Core→Edge | 7.5 |
| Push Snapshot Pantau | Core→Edge | 7.6 |
| Queue Otorisasi Web (async terpisah) | dual | 8.1 |

---

## Section 1 — Hygiene dokumen (tanpa fitur besar)

### PHASE 1.1 — Rapikan pointer & versi dokumen

```text
PHASE 1.1 — Hygiene pointer blueprint & README
Sources: BLUEPRINT-CORE-XENTRIX.md header/§9; BLUEPRINT-PERSEDIAAN-XENTRIX.md §6; README.md; playbook ini
Prasyarat: tidak ada
In scope:
  - Samakan header CORE (v0.48 vs body v0.49) agar satu nomor jelas
  - Hapus/ubah kalimat Persediaan §6 “Tambah PERSEDIAAN ke Cabang…” (sudah ada di Cabang §17.3)
  - Pastikan README + companion links lima blueprint ↔ playbook (sebagian sudah di v1.1 playbook — verifikasi saja)
Out of scope: coding fitur; bump app.version
Migrasi DB: none
Langkah:
  1. Edit MD di atas saja
  2. Grep sisa teks “Master Teller” di companion Cabang/Playbook — biarkan catatan “usang”; jangan mass-rewrite CORE katalog §12.14 di phase ini kecuali catatan pointer singkat di CORE §0/§12.14 header “usang → MASTER_TRANSAKSI”
DoD / smoke:
  - README menyebut 5 blueprint + playbook
  - Persediaan tidak lagi menyuruh sync §17.3
  - Header CORE tidak kontradiktif nomor versi
Stop & tanya jika: ingin rewrite besar CORE IA “Segera hadir” (itu Section 18 / sesi spek terpisah)
Cek balik MD: CORE header; Persediaan §6; Cabang companion; README
```

### PHASE 1.2 — Catatan conflict di CORE (pointer saja)

```text
PHASE 1.2 — Pointer conflict CORE → Cabang/runtime
Sources: CORE §0 no.11/12/14/50g; Cabang §2 no.24; Cabang §14; Playbook §0.2
Prasyarat: 1.1
In scope:
  - Tambah catatan ringkas di CORE (dekat §0 atau §12.14) bahwa runtime/Cabang memakai MASTER_TRANSAKSI + OTOR_TRANSAKSI; teks Master Teller/OTOR_TELLER historis
  - Pointer Collection → permukaan Laporan Angsuran bila relevan
Out of scope: rewrite seluruh §7/§8 CORE; coding
Migrasi DB: none
DoD: agent baru yang baca CORE melihat pointer “ikuti Cabang/runtime untuk nama hak/master”
Cek balik MD: CORE §0/§12.14; Cabang §2/§14
```

---

## Section 2 — EDGE fondasi

### PHASE 2.0 — Registry menu_code & hak EDGE (seed nama)

```text
PHASE 2.0 — Kunci nama menu_code / setting_code EDGE di kode
Sources: EDGE §99; §0.0 D; §0.2; §1.10; §2.7; §2.10; §3.3; §4.3; §4.6; §5
Prasyarat: tidak ada (boleh paling awal Section 2)
In scope:
  - Tetapkan & seed konstanta (jangan bentrok nama existing). Minimal:
    PENGAJUAN_BAP, PENGAJUAN_DENAH,
    MASTER_PENGAJUAN_KR, MASTER_LAINNYA,
    MASTER_OPERASIONAL_KEHADIRAN (atau setara),
    LAPORAN_KEHADIRAN, LAPORAN_COLLECTOR,
    SETTING_EDGE_URL_API, SETTING_MODEL_AI_FOTO_AGUNAN, SETTING_SMTP (bila belum),
    EDGE_ABSENSI, EDGE_BAP, EDGE_COLLECTOR, EDGE_OTORISASI,
    flag Akses Edge user
  - Dokumentasikan tabel nama di PR / komentar MenuCodes
  - Belum wajib UI penuh — yang penting satu sumber nama untuk phase berikutnya
Out of scope: gate lisensi penuh (2.1); push user
Migrasi DB: V10x NEW seed menu rows bila perlu (≥V106)
DoD: grep konstanta menemukan satu definisi per code; tidak ada string hardcoded beda-beda
Stop & tanya jika: bentrok dengan menu_code runtime existing
Cek balik MD: EDGE §99; §0.0 D
```

### PHASE 2.1 — Lisensi EDGE gate di CORE

```text
PHASE 2.1 — Lisensi EDGE: tab, redeem, hide+tolak API
Sources: EDGE §0.0 A–E; CORE §0 no.56; HQ §2 (arah claim kind saja, jangan bangun HQ)
Prasyarat: CORE UNLOCKED path existing hidup
In scope:
  - Pengaturan → Lisensi tab CORE|EDGE|BRANCH (EDGE/BRANCH disabled sampai CORE UNLOCKED)
  - Redeem EDGE-… terikat MID; tanpa trial
  - Persistensi entitlement EDGE (license_state atau tabel modul — putuskan konsisten, dokumentasikan di PR)
  - Gate: tanpa EDGE → hide menu terkait + tolak API + matikan job push/pull
  - Daftar hide: EDGE §0.0 D (BAP, Denah, Master Pengajuan Kr, Master Lainnya Collector + Otorisasi Email Edge, Kehadiran+Laporan Kehadiran, Menu Edge/Akses Edge, Jadwal job Edge, URL/API key/Model AI). Checklist/Scoring TIDAK di-gate
Out of scope: issue token HQ; Cabang BRANCH redeem penuh (boleh stub tab); Absensi/BAP UI penuh
Migrasi DB: V106__… (NEW) bila perlu kolom entitlement EDGE
Langkah:
  1. Extensi verifier baca kind=EDGE
  2. UI tab + pesan ID
  3. Helper isEdgeLicensed() dipakai menu shell + API filter
DoD / smoke:
  - Tanpa EDGE: child Edge hilang; API Edge → ditolak (pesan Indonesia)
  - Setelah redeem EDGE: setting URL/API key boleh diisi; menu muncul sesuai grant nanti
Stop & tanya jika: format string token exact belum diputus (parking lot) — pakai claim signed kind dulu
Cek balik MD: EDGE §0.0; CORE §0 no.56
```

### PHASE 2.2 — Setting koneksi Edge + worker serial

```text
PHASE 2.2 — URL Edge, API key, Jadwal Otomatisasi, worker serial
Sources: EDGE §0.1; §0.2 B (antrian); §1.7 (pola pull)
Prasyarat: 2.1
In scope:
  - Setting di CORE: base URL Edge, API key pull/push
  - Kerangka job sync: SATU worker serial untuk Push User / BAP / Absensi / Denah / Collector (kecuali otor = antrian terpisah nanti §8)
  - UI Jadwal Otomatisasi: interval default 5 menit + “Tarik/Jalankan sekarang” (stub job OK jika belum ada payload)
  - 1 CORE ↔ 1 URL Edge
Out of scope: Cloudflare/VPS provisioning; isi bisnis BAP
Migrasi DB: V10x NEW untuk settings/jobs bila belum ada
DoD:
  - Simpan URL+key; tanpa lisensi EDGE job tidak jalan
  - Manual run muncul di UI (meski no-op)
Cek balik MD: EDGE §0.1 D; §0.2 B
```

### PHASE 2.3 — Scaffold app EDGE (shell deploy)

```text
PHASE 2.3 — Scaffold Xentrix EDGE (BE+FE zona Edge)
Sources: EDGE §0 no.4–12; §0.1 B; §99 (SPA deploy)
Prasyarat: 2.2 (URL kontrak jelas)
In scope:
  - Struktur monorepo zona Edge (folder jelas, mis. edge/ atau sesuai keputusan singkat di PR — Stop & tanya bila ragu nama folder)
  - Auth session cookie TERPISAH dari CORE
  - Health + endpoint autentikasi API key untuk CORE pull/push
  - Shell UI minimal + branding Xentrix EDGE
Out of scope: face-api penuh; modul bisnis
Migrasi DB: DB Edge terpisah + migrasi Edge sendiri (jangan campur V106 CORE kecuali setting di CORE)
DoD: Edge boot; CORE bisa hit health dengan API key; tanpa key ditolak
Cek balik MD: EDGE §0.1; §99
```

### PHASE 2.4 — User Edge: flag, Menu Core|Menu Edge, push

```text
PHASE 2.4 — User Edge push + Menu Edge grants
Sources: EDGE §0.2 A–B; §4.4; §0 no.29–32, 31a
Prasyarat: 2.3
In scope:
  - Pengaturan user CORE: toggle Akses Edge (default ON); tab Menu Core | Menu Edge
  - Menu Edge codes (seed, default OFF): EDGE_ABSENSI, EDGE_BAP, EDGE_COLLECTOR, EDGE_OTORISASI (+ reserved untuk nanti)
  - Push user Core→Edge: username, password hash sama, Akses Edge, edge_menu_codes, home_branch meta (boleh null/001 dulu)
  - Trigger push: jadwal + manual + event (ganti/reset password, toggle Akses, ubah menu Edge, aktif/nonaktif)
  - Kill-switch: Akses OFF → Edge tolak login segera setelah push
Out of scope: face enroll; Cabang multi home hardening
Migrasi DB: V10x NEW users flags + edge_menu; tabel mirror di Edge
DoD:
  - User tanpa grant EDGE_BAP tidak lihat tab BAP
  - Reset password di CORE → setelah push login Edge pakai hash baru
  - Kill-switch menolak login (pesan ID)
Cek balik MD: EDGE §0.2; §4.4
```

### PHASE 2.5 — Login Edge + gate verifikasi wajah

```text
PHASE 2.5 — Login cache permanen + gate wajah
Sources: EDGE §0.2 C–F; §0 no.33–36; §2.2 (shell + Face ID)
Prasyarat: 2.4
In scope:
  - Login sekali per browser; cache sampai logout/clear/kill-switch
  - Shell: tab default/home = **Absensi**; tab lain (BAP/Collector/Otorisasi, …) **tampil tapi disabled** sampai face sesi OK
  - Tiap buka app: verifikasi wajah sukses sekali → unlock semua tab yang di-grant
  - Stack MVP face-api.js self-host di VPS Edge; threshold longgar; enroll jika belum; gagal = coba lagi (tanpa lock sementara)
  - Re-enroll hanya reset SA di CORE (bukan self-service) + push flag
  - Lewat 00:00 WIB → wajib verifikasi ulang jika sesi UI masih terbuka
Out of scope: absen masuk/pulang GPS (Section 3)
Migrasi DB: penyimpanan embedding di Edge
DoD:
  - Tanpa wajah sukses → tab non-Absensi disabled; absen aksi juga terkunci sampai face OK
  - Grant hanya EDGE_ABSENSI → tab Collector/BAP/Otor tidak muncul
  - Reset wajah dari CORE memungkinkan enroll ulang
Stop & tanya jika: kebijakan kamera HTTP lab vs HTTPS — lihat EDGE §6; untuk dev dokumentasikan workaround
Cek balik MD: EDGE §0.2 D–F; §2.2
```

### PHASE 2.6 — Pengaturan SMTP + kunci Google di CORE (fondasi)

```text
PHASE 2.6 — SMTP teknis + Google API key (Pengaturan)
Sources: EDGE §5.6 (SMTP); §3.5 (Google Routes+Static); §0.0 D (hide tanpa EDGE untuk Model AI/URL — Google key ikut Denah)
Prasyarat: 2.1 (gate); 2.0 (nama setting)
In scope:
  - Pengaturan field SMTP (host/port/user/pass/from) untuk email otor — boleh dipakai Core juga
  - Pengaturan Google API key khusus Core outbound (Routes + Maps Static) — JANGAN expose ke Edge
  - Simpan aman (jangan log secret); UI pesan ID
Out of scope: kirim email otor penuh (8.2); Generate Map (6.3)
Migrasi DB: V10x NEW settings encrypted/plain sesuai pola existing secrets
DoD: simpan+baca ulang key; tanpa lisensi EDGE bagian terkait Denah/Model AI tetap ter-hide sesuai §0.0 D
Cek balik MD: EDGE §3.5; §5.6
```

---

## Section 3 — EDGE Absensi & Kehadiran CORE

### PHASE 3.1 — Master Operasional → Kehadiran (single-point)

```text
PHASE 3.1 — Master Kehadiran CORE (MVP 1 titik)
Sources: EDGE §2.7; §0 no.41; Cabang §7 (baca, implementasikan single dulu; multi di Section 16)
Prasyarat: 2.1 (gate EDGE); 2.4
In scope:
  - Menu Master → Master Operasional → Kehadiran (hide tanpa lisensi EDGE)
  - Field: jam default 08:00–17:00, lat/lng, radius default 100 m
  - Single kode_cabang=001 dulu OK
  - Push titik ke Edge (job Push Kehadiran)
Out of scope: multi-cabang titik; laporan penuh
Migrasi DB: V10x NEW tabel kehadiran points
DoD: simpan titik; Edge terima push koordinat; tanpa koordinat absen akan ditolak nanti
Cek balik MD: EDGE §2.7; Cabang §7 (arah)
```

### PHASE 3.2 — Absen masuk/pulang Edge + GPS

```text
PHASE 3.2 — Absensi Edge masuk/pulang + cek lokasi
Sources: EDGE §2.1–§2.6; §0 no.37–40
Prasyarat: 2.5; 3.1
In scope:
  - Setelah gate wajah: Absen masuk (sekali/tanggal WIB, tidak replace) lalu Pulang (boleh berkali; replace `pulang_at`)
  - GPS hanya saat masuk/pulang (bukan BAP); wajib dalam radius; **Leaflet** (OSM/tile gratis) — multi titik aktif + posisi user + highlight match
  - Timestamp = jam **server Edge** (WIB); setelah sukses baca ulang dari DB → UI
  - Staging minimal: 1 baris/`core_user_id`+`tanggal`; `masuk_at`/`pulang_at`; `kode_cabang_masuk`/`pulang` (001 dulu); meta sync SUBMITTED|IMPORTED|IMPORT_FAILED; lat/lng audit
  - Wajib `session_face_ok` + lokasi OK baru catat; GPS mati/izin ditolak/luar radius → tolak pesan ID
  - State UI: Belum masuk | Sudah masuk belum pulang | Sudah pulang
Out of scope: overlap multi-titik nearest penuh (Section 16 / §2.14) — 1 titik = OK
Migrasi DB: staging tables Edge + wajah embedding
DoD:
  - Di luar radius → ditolak (pesan ID)
  - Masuk kedua kali hari yang sama ditolak; pulang replace OK
  - BAP/tab lain tidak memicu cek lokasi
Cek balik MD: EDGE §2.3–§2.5
```

### PHASE 3.3 — Import Absensi Core + kalender dashboard

```text
PHASE 3.3 — Import Absensi + kalender warna + appeal
Sources: EDGE §2.6; §2.8–§2.9; §0 no.42–44
Prasyarat: 3.2
In scope:
  - Job Import Absensi Core←Edge (default 5 menit + manual)
  - Kalender dashboard: user hanya milik sendiri; HH:mm-HH:mm; warna hanya hari kerja lewat (skip hari ini); libur tanpa warna
  - Hijau/Merah/Kuning; appeal double-click sel merah milik sendiri (teks; tidak ubah jam)
Out of scope: Laporan Kehadiran Excel penuh (phase berikutnya)
DoD: setelah absen+import, kalender user terisi; appeal tersimpan
Cek balik MD: EDGE §2.8–§2.9
```

### PHASE 3.4 — Laporan Kehadiran CORE (tanpa filter cabang dulu)

```text
PHASE 3.4 — Pelaporan → Laporan Kehadiran
Sources: EDGE §2.10; Cabang §19.10 (baca; filter cabang belakangan Section 15/16)
Prasyarat: 3.3
In scope:
  - Menu Pelaporan → Laporan Kehadiran (gate EDGE)
  - Row-by-row; filter mode hari kerja (+ opsi kalender); Excel sesuai filter
  - Kolom keterangan OK / appeal / BERMASALAH
Out of scope: pixel Cabang §19.10 (Cabang kolom/filter 000)
Migrasi DB: menu_code KEHADIRAN / LAPORAN_KEHADIRAN sesuai EDGE §99 — tetapkan & catat
DoD: export Excel jalan; non-Edge-license hide
Cek balik MD: EDGE §2.10
```

---

## Section 4 — EDGE BAP

### PHASE 4.1 — Form BAP Edge + foto batch

```text
PHASE 4.1 — BAP Edge: form, foto, submit online-only
Sources: EDGE §1.1–§1.6; §0 no.13–17
Prasyarat: 2.5; grant EDGE_BAP
In scope:
  - Form field §1.5; Nama Debitur wajib; lain boleh kosong
  - Multi-upload foto; normalize JPEG ≤250KB/file; HEIC tolak/konversi sesuai spek
  - Online-only; tidak ada DRAFT; setelah post tidak edit di Edge
  - List milik sendiri di Edge
  - Timestamp = jam server Edge (WIB target)
Out of scope: pull Core; Laporan BAP; EDGE §1.8 (OCR, native camera, GPS wajib, link kredit/agunan, edit setelah submit, push-back Core→Edge)
Migrasi DB: staging BAP + files di Edge
DoD: submit sukses; edit ditolak; foto oversize ditolak dengan pesan ID
Cek balik MD: EDGE §1.3–§1.6
```

### PHASE 4.2 — Pull BAP Core←Edge

```text
PHASE 4.2 — Sync pull BAP + retry + checksum hapus
Sources: EDGE §1.7; §0 no.18–23
Prasyarat: 4.1; 2.2
In scope:
  - Core pull outbound HTTPS; API key; FIFO by submitted_at
  - Worker serial; auto-retry gagal maks 2× lalu IMPORT_FAILED sampai Tarik sekarang
  - Gagal satu file = gagal seluruh batch; retry ulang semua file
  - Checksum match → hapus file di Edge sesuai spek
  - Status di Core terlihat untuk SA/ops
Out of scope: PDF Laporan BAP
DoD: Tarik sekarang memasukkan BAP+foto ke Core; gagal batch utuh teruji
Cek balik MD: EDGE §1.7
```

### PHASE 4.3 — Laporan BAP + Master Pengajuan Kr

```text
PHASE 4.3 — CORE Laporan BAP & Master Pengajuan Kr
Sources: EDGE §1.10; §0 no.24,27,28
Prasyarat: 4.2
In scope:
  - Menu Pengajuan Kredit → BAP: tab Laporan BAP | Foto Agunan (shell; foto detail Section 5)
  - Laporan BAP teks §1.5 tanpa Taksasi Bank; create/edit; tanpa delete → nonaktif (cascade Foto Agunan)
  - PDF + nomor XXXX/BAP/YYYY saat cetak pertama (counter global, reset per tahun)
  - Master → Master Pengajuan Kr: setting cetak (grup mapping MECE + kota + Disetujui); BUKAN setting Collector
Out of scope: Model AI training (Section 5); Collector master
Migrasi DB: V10x NEW bap tables + menu + master settings
DoD: cetak PDF nomor terbit sekali; nonaktif cascade; tanpa EDGE hide
Cek balik MD: EDGE §1.10
```

---

## Section 5 — Foto Agunan & Model AI

### PHASE 5.1 — Tab Foto Agunan kelola + PDF grid

```text
PHASE 5.1 — Foto Agunan CORE (kelola foto + PDF)
Sources: EDGE §1.11 B+D (kelola/status/PDF); §0 no.25–26 arah
Prasyarat: 4.3
In scope:
  - Tab Foto Agunan: list per paket BAP (ID sama Laporan BAP); filter/pagination pola §1.10.C (default 20; sembunyikan nonaktif)
  - Ada model aktif → folder hasil klasifikasi; belum ada model → folder datar **Mentah**
  - State: `MENTAH` · upaya cek ulang 0…3 · `FINAL` (sukses / ≥3 tetap Mentah / **hard override** apa pun → FINAL segera seluruh batch)
  - Hard override: pindah gambar ke folder lain → tidak diubah AI lagi
  - CRUD foto file (tambah/hapus/pindah) di tab ini — beda dari nonaktif **paket**
  - PDF Foto Agunan terpisah dari PDF Laporan BAP: judul `FOTO AGUNAN DEB A/N {nama}`; grid **3 kolom**; folder allowed dari setting Model AI; Mentah = flat tanpa heading; **tidak** terbitkan nomor BAP / **tidak** kunci nonaktif
  - Nonaktif ikut pasangan Laporan BAP
Out of scope: training job (5.2); mass reclassify history
DoD: foto dari pull tampil; override → FINAL; PDF grid 3 kolom; nonaktif hide
Cek balik MD: EDGE §1.11 B+D
```

### PHASE 5.2 — Model AI train + cek ulang terjadwal

```text
PHASE 5.2 — Pengaturan Model AI + job cek ulang
Sources: EDGE §1.11 A+C+E; §0 no.25–26
Prasyarat: 5.1
Engine (terkunci): **PyTorch CPU** di image runtime backend Core (`scripts/offline/Dockerfile.backend-runtime`: Python + wheel CPU, dibangun di mesin penyiapan lalu dimuat offline di PC buyer). Skrip di `backend/src/main/resources/model-ai/`. Java memanggil proses lokal (pola pg_dump), satu mesin dengan Core. Bukan TensorFlow, bukan di dalam JVM, bukan di Edge, bukan di Xentrix HQ. Model baru ditulis ke file sementara lalu mengganti model lama hanya jika proses keluar kode 0.
In scope:
  - Pengaturan → Model AI Foto Agunan (gate EDGE; menu `SETTING_MODEL_AI_FOTO_AGUNAN`, terpisah dari PENGAJUAN_BAP)
  - Folder label bebas (Tambah); data latih per folder; ubah folder tanpa Train → model lama tetap; Train sukses → model baru mengganti
  - Folder mana ikut Cetak PDF (boleh exclude Docs); centang ini berlaku saat cetak, tanpa Train
  - PDF saat ada model aktif: hanya folder yang ikut cetak, dengan heading. Tanpa model, atau semua foto masih Mentah: grid datar tanpa heading
  - Split train/test **80/20** hardcoded di skrip. Minimal 2 folder dan 5 gambar per folder yang ikut latih; jika tidak, Train ditolak (pesan ID)
  - Ambang klasifikasi **0,55**: di bawah itu foto tetap di Mentah (upaya cek ulang naik). Di atas atau sama, foto pindah ke folder model
  - Tombol Train: 3 sumber (folder Model AI ± Foto Agunan). Jika melibatkan Foto Agunan → minta **Z = lookback hari kerja** (≠ **Y** cek ulang); buang folder Mentah dan hard-override; cap 500 gambar terbaru/folder; hari kerja via Master Hari Libur
  - Training **hanya** CLOSED (setelah EOD, sebelum SOD); blok OPEN/EOD busy; pesan: *Training Model AI hanya boleh setelah EOD dan sebelum SOD (hari CLOSED).*
  - Selama train: pull/batch baru **biarkan Mentah** (jangan klasifikasi); catat train_start/finish; setelah selesai antre backlog [start..finish] model baru, satu per satu
  - Job train + backlog + pull + cek ulang = **worker serial yang sama** (`EdgeSyncWorker`)
  - Job Cek Ulang: interval X default **10** menit; jendela **Y=3** hari kerja; hanya Mentah belum FINAL; max **3** upaya → FINAL; **bukan** reclassify yang sudah FINAL / model lama
Out of scope: mass reclassify seluruh history; GPU; layanan Python terpisah di mesin lain
DoD: train ditolak jika hari OPEN; Z≠Y; override tidak ikut latih; cek ulang max 3; backlog post-train terklasifikasi
Cek balik MD: EDGE §1.11 A+C+E
```

---

## Section 6 — Denah Lokasi

### PHASE 6.0 — Prasyarat key Google + gate menu Denah

```text
PHASE 6.0 — Smoke prasyarat Denah
Sources: EDGE §3.5; §0.0 D; phase 2.6
Prasyarat: 2.1; 2.6
In scope:
  - Pastikan tanpa Lisensi EDGE menu Denah hide + API tolak
  - Pastikan key Google tersimpan (dari 2.6); Generate Map nanti gagal graceful jika key kosong (pesan ID)
Out of scope: CRUD Denah
DoD: checklist prasyarat hijau sebelum 6.1
Cek balik MD: EDGE §0.0 D; §3.5
```

### PHASE 6.1 — Delta Nasabah lat/lng + foto lokasi

```text
PHASE 6.1 — Master Nasabah: koordinat + foto lokasi
Sources: EDGE §3.2; §0 no.46
Prasyarat: none ketat (boleh sebelum Denah menu); disarankan setelah 2.1 bila menu terkait
In scope:
  - Field: KTP (`ktp_lat/lng`+foto), Domisili (`dom_*`), Kantor (`kantor_*`) — opsional
  - Lat/lng desimal; **jangan** simpan `0,0` sebagai kosong → pakai **null**
  - Foto lokasi hard max **250 KB**/file (JPEG/PNG) di Core
  - Edit teks/lat/lng/foto **hanya di Nasabah**; alamat ortu/lain tidak di master (hanya tambahan Denah)
Out of scope: Generate Map
Migrasi DB: V10x NEW kolom/tabel foto lokasi
DoD: upload >250KB ditolak; `0,0` tidak tersimpan sebagai koordinat valid; null OK
Cek balik MD: EDGE §3.2
```

### PHASE 6.2 — Menu Denah + model data + alamat tambahan

```text
PHASE 6.2 — Pengajuan Kredit → Denah Lokasi (CRUD utilitas)
Sources: EDGE §3.1; §3.3–§3.4; §0 no.47–51
Prasyarat: 6.1; 2.1
In scope:
  - Menu `PENGAJUAN_DENAH` `/pengajuan/denah` (gate EDGE); list **per nasabah**; masuk detail = double-click; tidak ada UI Denah di Edge
  - Slot tetap show-only: DOMISILI · TEMPAT TINGGAL (KTP) · TEMPAT KERJA + flag `aktif` (default ON) + status map
  - Nonaktif di Denah **tidak** ubah data Nasabah
  - Alamat tambahan: label teks bebas; lat/lng wajib untuk Generate; foto ≤250KB; aktif default ON; soft-nonaktif (bukan hapus keras); jumlah tak terbatas
  - Artefak: 1 PNG/titik setelah Generate; flag/`map_generated_at`; opsi buang map; lat/lng berubah → auto-clear map
Out of scope: Google Routes call; push Edge
Migrasi DB: V10x NEW denah tables
DoD: nonaktif tidak ikut daftar aktif/PDF/push; teks Nasabah tidak berubah dari Denah; clear map saat koordinat berubah
Cek balik MD: EDGE §3.3–§3.4
```

### PHASE 6.3 — Generate Map + Print PDF + push Edge

```text
PHASE 6.3 — Origin A, Google Routes/Static, PDF, push Edge
Sources: EDGE §3.5–§3.7; §0 no.52–56; Cabang §8 (Origin nearest — implementasikan single Origin dulu dari Kehadiran 001)
Prasyarat: 6.2; 3.1 (titik Kehadiran); key Google di Pengaturan
In scope:
  - Origin A = titik Kehadiran (single dulu); tanpa koordinat → Generate Map ditolak (pesan ID Kehadiran)
  - Core outbound: Routes API `computeRoutes` DRIVE + Maps Static PNG (A hijau, B merah, path biru; ~640×400; zoom ~16); fallback garis lurus bila Routes gagal
  - Bukan Maps JS / Places / Geocoding / Street View untuk cetak
  - Generate Map: skip yang sudah punya map; opsi buang map; lat/lng berubah → auto-clear; tanpa lat/lng skip batch
  - Print PDF: urutan DOMISILI→TEMPAT TINGGAL→TEMPAT KERJA→tambahan; hanya aktif +(foto atau map); vertikal foto atas + map bawah; kop branding; judul DENAH LOKASI DEB A/N …
  - Push Edge: label+lat/lng+foto compress ≤25KB; TANPA PNG Google; nonaktif skip; interval usul 5 menit + manual
Out of scope: nearest multi-cabang (Section 16)
DoD: PDF halaman hanya titik aktif ber-foto-atau-map; Edge terima push tanpa PNG; Generate tanpa Origin ditolak
Cek balik MD: EDGE §3.5–§3.7; Cabang §8 (arah)
```

---

## Section 7 — EDGE Collector

### PHASE 7.1 — Master Lainnya tab Collector (pool)

```text
PHASE 7.1 — Master Lainnya → Collector pool + Pantau settings
Sources: EDGE §4.3; §4.8; §0 no.57–58,63,66
Prasyarat: 2.1; 2.4
In scope:
  - Master → Master Lainnya (`MASTER_LAINNYA`): tab **Collector** + tab **Otorisasi Email** (email di 8.2); BUKAN di Master Pengajuan Kr
  - **Blok A Pool:** hari tunggak ≥ X + checkbox KOL L/DPK/KL/D/M (≥1); unit = CIF (≥1 norek lolos); default X=1, KOL DPK·KL·D·M (tanpa L); efek → Push Pool
  - **Blok B Cek Setoran:** ON/OFF; X+KOL tersendiri; Edge: lolos B **dan** `saldo_titipan > 0`; default ON; X/KOL default sama pool
  - **Blok C Cek NPL:** ON/OFF; `X_min ≤ hari_tunggak ≤ X_min+W` inklusif; **tanpa** KOL; default ON; X_min=**80**; W=**10**
  - Simpan → push terkait segera + jadwal; filter B/C hanya Pantau (bukan pool cari)
Out of scope: Edge UI Collector
Migrasi DB: V10x NEW settings
DoD: ubah filter tersimpan; gate EDGE hide; default angka sesuai spek
Cek balik MD: EDGE §4.3; §4.8
```

### PHASE 7.2 — Push pool Collector + UI pilih CIF + feedback

```text
PHASE 7.2 — Edge Collector Slice 1: pool + feedback
Sources: EDGE §4.5; §0 no.59–61; §4.4
Prasyarat: 7.1; 2.5; grant EDGE_COLLECTOR
In scope:
  - Job Push Pool Core→Edge (meta ringkas)
  - Unit kerja per CIF; label Nama - NOREK…; cari nama/potongan norek
  - Feedback: Telepon|Kunjungan|SP; keterangan wajib max 500; tanggal auto; foto opsional 1×≤100KB
  - Online-only; tidak edit setelah kirim; tanpa janji bayar
  - Setelah Core pull: Edge hapus synced, retain latest saja (+foto)
  - Tidak ada assignment per petugas
Out of scope: Laporan CORE; Gmap; Angsuran; Pantau
Migrasi DB: staging feedback Edge + tabel Core
DoD: dua user Collector lihat pool sama; SP tanpa nomor surat; keterangan kosong ditolak
Cek balik MD: EDGE §4.5
```

### PHASE 7.3 — Pull feedback + Laporan Collector CORE (tanpa filter cabang)

```text
PHASE 7.3 — Tarik feedback + Pelaporan → Laporan Collector
Sources: EDGE §4.6; Cabang §19.12 (filter cabang belakangan)
Prasyarat: 7.2
In scope:
  - Job Tarik Feedback Collector
  - Laporan: 1 row/CIF (≥1 feedback); count Telepon/Kunjungan/SP; double-click timeline desc
  - Excel list filter-aware; PDF list row-per-feedback; PDF detail semua feedback CIF
  - Immutable setelah pull
Out of scope: pixel cabang kontrak §19.12
DoD: export Excel/PDF; tanpa EDGE hide
Cek balik MD: EDGE §4.6
```

### PHASE 7.4 — Gmap di detail CIF Collector

```text
PHASE 7.4 — Collector Gmap (titik Denah)
Sources: EDGE §4.5 G; §0 no.64
Prasyarat: 7.2; 6.3 (push Denah)
In scope:
  - Tombol Gmap (+ icon pin jika ada)
  - Dropdown titik Denah aktif ber-lat/lng (+foto opsional)
  - Tap label → Google Maps pin; tap gambar → popup ~80% (tanpa zoom)
  - Tanpa lat/lng abaikan baris; empty → disabled + pesan ID
  - TANPA PNG Static / Google API di Edge
DoD: titik tanpa koordinat tidak muncul; foto ≤25KB dari push tampil
Cek balik MD: EDGE §4.5 G
```

### PHASE 7.5 — Angsuran snapshot di Edge

```text
PHASE 7.5 — Collector Angsuran (snapshot JTO)
Sources: EDGE §4.7; §0 no.65
Prasyarat: 7.2
In scope:
  - Job Push Snapshot Angsuran untuk norek pool
  - Tombol Angsuran: header Nama/HP/Alamat (DOMISILI fallback KTP) → section per norek pool + tabel kolom sama tab JTO Laporan Angsuran Core
  - Read-only; tanpa export Edge MVP
DoD: norek di luar filter pool tidak tampil; data = snapshot bukan live query Edge→Core
Cek balik MD: EDGE §4.7
```

### PHASE 7.6 — Pantau Cek NPL / Cek Setoran

```text
PHASE 7.6 — Pantau Edge (Slice 3)
Sources: EDGE §4.8; §0 no.63
Prasyarat: 7.1; 7.2
In scope:
  - Icon Pantau AlertOutlined tanpa badge
  - Radio Cek NPL | Cek Setoran (satu aktif; default NPL jika keduanya ON)
  - Kedua OFF → Pantau hilang
  - Snapshot push; grain per norek; list bersama semua Collector
DoD: toggle master memunculkan/menghilangkan Pantau; snapshot bukan live
Cek balik MD: EDGE §4.8
```

---

## Section 8 — Otorisasi Web Edge

### PHASE 8.1 — Queue otor async + UI antrian Edge

```text
PHASE 8.1 — Otorisasi Web Edge: dual jalur + queue terpisah
Sources: EDGE §5.1–§5.5; §0 no.67; Playbook §0.2 (naming hak)
Prasyarat: 2.5; grant EDGE_OTORISASI; otorisasi CORE existing
In scope:
  - Semua jenis otor Core aktif boleh lewat Edge; HAK+limit sama (canonical: `DROPPING_KREDIT`, `OTOR_TRANSAKSI`, `OTOR_REVERSAL`, `OTOR_PELUNASAN_DIPERCEPAT`, `PENGKINIAN_DATA`, `OTOR_PERSEDIAAN`, … — **bukan** teks usang `OTOR_TELLER` di EDGE §5 bila masih tertulis)
  - Edge = antrian **pending** assignee saja (bukan history); tab selalu tampil jika grant (kosong jika tidak ada antrian)
  - Queue otor ASYNC TERPISAH dari worker serial Jadwal — **tidak** ada job “Tarik sekarang otor” di Jadwal Otomatisasi
  - Loop ~10 dtk hanya saat pending belum final/cancel **dan** jalur Edge aktif; mati saat final/Cabut
  - Alur: push pending → Edge; putus Core → hapus pending Edge + konfirmasi; putus Edge → Core terapkan + meta “via Edge”; race **Core-wins**
  - Deep link email → wajib gate wajah dulu baru tab Otorisasi
  - UI: list pending; popup satu-per-satu; Setuju/Tolak/Revisi + password; keterangan opsional Setuju / wajib Tolak&Revisi; loading sampai Core konfirmasi
  - Cabut Permintaan: **hanya pengaju di Core** (tidak di Edge)
Out of scope: email SMTP flags (phase 8.2)
DoD: otor Edge menuntaskan request Core; Core-wins teruji; sync BAP tidak memblokir queue otor; tanpa Cabut di Edge
Cek balik MD: EDGE §5.1–§5.5; Playbook §0.2
```

### PHASE 8.2 — Otorisasi Email + SMTP

```text
PHASE 8.2 — Master Otorisasi Email + deep link email
Sources: EDGE §5.6; §0 no.68
Prasyarat: 8.1
In scope:
  - Master Lainnya → Otorisasi Email: master ON/OFF + 4 child (request/status × Core/Edge)
  - Tanpa Menu Edge otor → email Edge auto off
  - SMTP teknis di Pengaturan
  - Email deep link hormati gate wajah
Out of scope: provider email eksternal berbayar wajib
DoD: matikan master → tidak kirim; child Edge off saat tanpa grant
Cek balik MD: EDGE §5.6
```

---

## Section 9 — Persediaan (paralel dengan EDGE)

> Boleh dikerjakan paralel Section 2–8. Patokan: Inventaris track + spek Persediaan. Single-office `001` dulu; tag cabang/ML penuh di Section 14–15.

### PHASE 9.1 — Menu, hak, Master COA Persediaan

```text
PHASE 9.1 — Skeleton Persediaan: menu + OTOR_PERSEDIAAN + Master induk
Sources: BLUEPRINT-PERSEDIAAN-XENTRIX.md §0, §2, §9; CORE §0 no.36a
Prasyarat: pola Inventaris runtime ada (acuan)
In scope:
  - MenuCodes: PEMBUKUAN_PERSEDIAAN (/pembukuan/persediaan), LAPORAN_PERSEDIAAN (/pelaporan/persediaan)
  - HakOtorisasiCodes: OTOR_PERSEDIAAN (label: Otorisasi Persediaan)
  - Master Pembukuan → Persediaan: induk L2–L4 Kendaraan & Lainnya
  - Gate “COA Belum diatur” bila induk belum set
  - AppShell + catalog bantuan opsional
Out of scope: CRUD transaksi; convert; laporan data
Migrasi DB: V10x NEW menu + hak seed (NEW file only, ≥V106)
DoD: menu tampil bagi user ber-grant; tanpa induk → blok create nanti dengan pesan ID
Cek balik MD: Persediaan §0–§2; CORE §0 no.36a
```

### PHASE 9.2 — Entity + create Kendaraan/Lainnya + jurnal Pair Dr/Cr

```text
PHASE 9.2 — Create Persediaan langsung + jurnal
Sources: Persediaan §3–§4; §0 no.5–9
Prasyarat: 9.1
In scope:
  - Tab Kendaraan | Lainnya
  - Create TANPA otor; jurnal Dr/Cr = harga; COA dikunci setelah create
  - Field Kendaraan ≈ katalog Agunan (tanpa loanContractId/nilaiTaksasi)
  - Lainnya: nama, qty (catat saja), ket, harga total
  - status AKTIF; kode_cabang = home pengaju (001/null-safe sampai Cabang)
Out of scope: pengkinian; convert
Migrasi DB: V10x NEW tabel persediaan (+ lines/foto bila perlu)
DoD: create langsung posting jurnal seimbang; COA tidak bisa diganti di edit form (belum ada edit)
Cek balik MD: Persediaan §3.1–§3.2; §4
```

### PHASE 9.3 — Pengkinian + otor OTOR_PERSEDIAAN + Δ harga

```text
PHASE 9.3 — Pengkinian Persediaan (snapshot otor + Δ harga)
Sources: Persediaan §3.2; §5; §0 no.7,10
Prasyarat: 9.2; pola otorisasi pengkinian Agunan/Inventaris
In scope:
  - Edit field/foto/harga → wajib OTOR_PERSEDIAAN; live tidak berubah sampai Setuju
  - COA tidak dipilih ulang
  - Jika harga berubah: jurnal penyesuaian Δ ke leaf create yang sama (tentukan arah Dr/Cr naik/turun konsisten Inventaris/accounting — Stop & tanya jika ragu)
Out of scope: convert
DoD: Tolak/Revisi perilaku benar; Δ harga terbaca di GL leaf sama
Cek balik MD: Persediaan §3.2; §5
```

### PHASE 9.4 — Convert Kendaraan → Agunan (one-way)

```text
PHASE 9.4 — Convert Persediaan Kendaraan → Agunan
Sources: Persediaan §3.2 convert; §0 no.11–14; §7
Prasyarat: 9.3; Agunan create API ada
In scope:
  - Form convert: wajib kontrak + nilai taksasi + pilih COA Dr keluar
  - Otor OTOR_PERSEDIAAN; Setuju: Cr leaf Persediaan / Dr leaf form; buat Agunan copy field+foto+taksasi; status DIPINDAHKAN_AGUNAN keluar list aktif
  - Dilarang balik Agunan→Persediaan
  - Agunan setelahnya ikut PENGKINIAN_DATA biasa
Out of scope: multi-cabang tag rumit (ikuti home/kontrak spek §7)
DoD: stok hilang dari list aktif; Agunan terikat kontrak; jurnal keluar seimbang; convert ulang ditolak
Cek balik MD: Persediaan §0 no.11–12; §3.2; §7
```

### PHASE 9.5 — Laporan Persediaan + ML stub single-office

```text
PHASE 9.5 — Laporan Persediaan (001) + kunci ML PERSEDIAAN
Sources: Persediaan §6; Cabang §17.3 (kunci sudah ada)
Prasyarat: 9.2
In scope:
  - Halaman LAPORAN_PERSEDIAAN list/filter dasar + export pola Inventaris sejauh relevan
  - Pastikan Master Laporan mengenal kunci TERBATAS PERSEDIAAN (stub SA centang — penuh di Section 15)
Out of scope: pixel §19 Persediaan lengkap (tambah di 15.x)
DoD: laporan menampilkan AKTIF; item DIPINDAHKAN_AGUNAN sesuai filter status
Cek balik MD: Persediaan §6; Cabang §17.3
```

---

## Section 10 — Cabang fondasi

> Mulai setelah EDGE fondasi user/push (minimal Section 2) + smoke modul EDGE yang dipakai Cabang (Kehadiran/Collector) idealnya sudah ada.

### PHASE 10.1 — Redeem BRANCH + slot Master Cabang

```text
PHASE 10.1 — Lisensi BRANCH murni redeem → +1 slot
Sources: Cabang §0–§1; HQ §2.4 (arah seat); CORE §0 no.36,56; Cabang §14/§17 side-effect
Prasyarat: CORE UNLOCKED; tab Lisensi ada (2.1)
In scope:
  - Tab BRANCH: input redeem saja (disabled sampai UNLOCKED)
  - Token kind=BRANCH + seat ≥2; sukses → slot Master Operasional→Cabang kode auto 002… NONAKTIF nama kosong
  - seat harus = next slot; nonaktif ≠ refund seat
  - 001 seed pusat tidak bisa nonaktif
  - **Side-effect redeem** (wire penuh setelah 14/15 hidup; stub TODO OK di phase ini): hak otor user biasa — `000` uncentang jika perlu + `00X` baru kosong; ML user biasa kosong untuk `00X`; **SA** auto-centang `00X` baru (+ `000` innate)
Out of scope: HQ generator UI; penomoran kontrak
Migrasi DB: V10x NEW master_cabang / organization_units cabang (+ license redeem log)
DoD:
  - Redeem seat=2 saat hanya 001 → slot 002 NONAKTIF
  - Redeem seat=2 lagi ditolak; seat=3 menunggu sampai 002 ada
  - Pesan ID jelas; catat TODO side-effect hak/ML bila 14/15 belum siap
Cek balik MD: Cabang §0–§1; HQ §2.4; §14; §17
```

### PHASE 10.2 — Master Cabang UI nama/aktif/nonaktif

```text
PHASE 10.2 — Master Operasional → Cabang (CRUD aturan)
Sources: Cabang §1 no.11–19d
Prasyarat: 10.1
In scope:
  - List kode/nama/status; isi nama; aktif hanya jika ber-nama
  - Rename boleh sampai belum ada jurnal bertag kode itu; lalu kunci nama
  - Nonaktif (≠001): tolak jurnal baru; absensi titik itu ditolak (hook nanti); existing read-only/laporan OK
  - Aktifkan lagi boleh jika ber-nama
Out of scope: RAK gate (Section 12)
DoD: aktif tanpa nama ditolak; rename setelah jurnal dikunci (uji setelah ada tag — atau unit test rule)
Cek balik MD: Cabang §1
```

### PHASE 10.3 — users.home_branch + login gate

```text
PHASE 10.3 — home_branch user + migrasi 001 + reassign SA
Sources: Cabang §6; §9.2
Prasyarat: 10.2
In scope:
  - Kolom home_branch wajib; backfill semua user → 001 (migrasi NEW)
  - UI create/edit user: pilih home; SA boleh reassign
  - Login ditolak jika home menunjuk cabang NONAKTIF (pesan ID: pindahkan home / aktifkan cabang)
  - Push user Edge sertakan home_branch meta
Out of scope: hak per cabang (§14)
Migrasi DB: V10x NEW column + backfill 001
DoD: user home 002 nonaktif tidak bisa login; setelah reassign ke 001 OK
Cek balik MD: Cabang §6
```

---

## Section 11 — Penomoran & migrasi nomor

### PHASE 11.1 — Format penomoran + preview {KODE_CABANG}

```text
PHASE 11.1 — Penomoran kontrak/rekening dengan kode cabang
Sources: Cabang §5; CORE §0 no.22–22b
Prasyarat: 10.3
In scope:
  - Kontrak: XXXX/{KODE}/{KODE_CABANG}/YYYY saat Setuju; KODE_CABANG dari cabang kontrak (home pengaju)
  - Rekening: {KODE_CABANG}{PREFIX}{YYYYY}; PREFIX boleh kosong; seq global lintas cabang
  - UI Setting Penomoran: preview slot {KODE_CABANG}; kunci edit KODE/PREFIX setelah terpakai
Out of scope: backfill nomor lama (11.2)
Migrasi DB: mungkin longgarkan constraint prefix digit-only (NEW)
DoD: kontrak baru di 001 menghasilkan …/001/…; rekening diawali 001
Cek balik MD: Cabang §5; CORE §0 no.22
```

### PHASE 11.2 — Migrasi sistem nomor lama → sisip/set 001

```text
PHASE 11.2 — Backfill nomor existing ke pola 001
Sources: Cabang §5.3; §9.6; §10 (prosedur di luar spek — kerjakan di sini sebagai playbook)
Prasyarat: 11.1
In scope:
  - Skrip/migrasi NEW: nomor kontrak/rekening lama diarahkan ke bentuk dengan 001 tanpa tabrakan unik
  - Dokumentasikan langkah restore jika gagal
  - Jangan edit migrasi lama V1–V105
Out of scope: renumber ke cabang non-001
Migrasi DB: V10x NEW data migration (hati-hati unik)
DoD: semua kontrak/rekening existing parseable; Setuju baru tidak bentrok seq
Stop & tanya jika: bentrok unik parah di data produksi — butuh keputusan manual
Cek balik MD: Cabang §5.3; §10
```

---

## Section 12 — COA RAK + tag jurnal + Gate EOD

### PHASE 12.1 — Flag RAK + pasangan leaf + gate §3.1

```text
PHASE 12.1 — RAK di Master COA + gate wajib
Sources: Cabang §2–§3; §3.1
Prasyarat: 10.2
In scope:
  - Satu pohon COA; flag RAK aktiva 1xxxxx + passiva 2xxxxx per unit; MECE
  - Gate: cabang aktif wajib pasangan RAK lengkap sebelum trx/EOD yang butuh posting
  - Pesan ID gate
Out of scope: posting otomatis per menu (§13)
Migrasi DB: V10x NEW coa rak flags / mapping per cabang
DoD: cabang 002 aktif tanpa RAK → transaksi terblokir pesan jelas
Cek balik MD: Cabang §3.1
```

### PHASE 12.2 — Kolom kode_cabang di journal lines

```text
PHASE 12.2 — Tag kode_cabang di baris jurnal
Sources: Cabang §2 no.21; §13 prinsip; §13.12 Gate A
Prasyarat: 12.1
In scope:
  - Setiap journal line punya kode_cabang (nullable dulu diizinkan di trx — Gate A EOD yang menolak)
  - Engine `postPair` / `postMulti` (dan setara) **wajib mengisi** tag pada jalur posting baru; trx **tidak** gagal hanya karena null historis
  - Header created_by / authorized_by terpisah dari tag; EOD null → tampil SISTEM
  - Dimensi GL efektif `(coa_id, kode_cabang)`
  - Backfill jurnal lama → 001 (migrasi NEW) sedapatnya — **jangan** mass-seed sembarangan bila ambigu (tool fix = parking §0.6)
  - Kolom `loan_contracts.kode_cabang` disiapkan di sini atau 13.8 (wajib sebelum Dropping cabang)
Out of scope: eliminasi neraca UI (§15); tool UI perbaikan tag kosong
Migrasi DB: V10x NEW column journal (+ optional loan_contracts) + backfill hati-hati
DoD: posting baru bertag; histori boleh null sampai Gate A; GL bisa di-slice
Cek balik MD: Cabang §2; §13 prinsip; §13.12 A
```

### PHASE 12.3 — EOD Gate A/B/C + closeout tags

```text
PHASE 12.3 — EOD Gate A/B/C + tag langkah EOD
Sources: Cabang §13.12; §13.11; §4; CORE §0 no.43a
Prasyarat: 12.2
In scope:
  - Gate A: tolak EOD jika ada journal line tag null (pesan sudah dikunci spek)
  - Gate B: neraca per cabang seimbang
  - Gate C: konsolidasi + eliminasi RAK
  - Tag jurnal EOD (PPKA/amor/auto debet/closeout) per aturan §13.12
  - SOD pour per tag
  - created_by null → tampil SISTEM
Out of scope: rewrite seluruh rumus PPKA bisnis
DoD: tag kosong memblokir EOD; setelah isi tag EOD jalan; neraca cabang dicek
Cek balik MD: Cabang §13.11–§13.12; §4
```

### PHASE 12.4 — Engine tampilan RAK neraca (§4)

```text
PHASE 12.4 — Helper neraca RAK: no-minus, hide-own, eliminasi
Sources: Cabang §4; §4.1; §4.2; dipakai pixel §19.2
Prasyarat: 12.1; 12.2
In scope:
  - Implementasi aturan tampilan RAK untuk slice satu cabang: no-minus / hide own pair
  - Mode konsolidasi / 000: eliminasi RAK antar unit
  - Unit test / smoke angka dengan jurnal RAK sintetis
Out of scope: UI pixel penuh (15.5) — tapi API/service siap dipakai
DoD: kasus spek §4.1–§4.2 tertutup test; 15.5 hanya wiring UI
Cek balik MD: Cabang §4
```

---

## Section 13 — Resolve jurnal per menu (Cabang §13)

> Satu phase per menu. Sources detail = subseksi terkait. Prasyarat umum: 12.x + 10.3.

### PHASE 13.1 — Setoran TUNAI/TRANSFER

```text
PHASE 13.1 — Jurnal Setoran × cabang (§13.1)
Sources: Cabang §13.1 (baca TABEL penuh); Master Transaksi runtime
Prasyarat: 12.2; 12.1 gate RAK; 10.3
In scope:
  - Patokan home poster × cabang norek
  - Leaf: Titipan global; Kas Teller user; Non Tunai dipilih saat trx
  - Same-office: 2 baris tanpa RAK
  - Lintas: 4 baris; kantor kas/bank Cr RAK passiva home; kantor norek Dr RAK aktiva norek
  - Gate cabang nonaktif / RAK belum lengkap
  - Overlimit tetap OTOR_TRANSAKSI; kandidat §14 (bila 14 belum siap, catat TODO + smoke setelah 14)
Out of scope: Penarikan/PB
Migrasi DB: none kecuali kurang kolom
DoD smoke:
  1) User home 001 setor ke norek 001 → 2 lines tag 001
  2) User home 001 setor ke norek 002 → 4 lines + RAK sesuai konvensi
  3) Cabang 002 nonaktif → tolak pesan ID
Cek balik MD: Cabang §13.1 baris demi baris
```

### PHASE 13.2 — Penarikan TUNAI/TRANSFER

```text
PHASE 13.2 — Jurnal Penarikan × cabang (§13.2)
Sources: Cabang §13.2 (tabel penuh)
Prasyarat: 13.1
In scope: kebalikan Setoran (tukar peran kas↔titipan + Dr↔Cr RAK); same/lintas; gate sama
DoD smoke: kasus same + lintas; bandingkan mirror vs §13.2; PAID_OFF uang keluar boleh (lihat 13.11)
Cek balik MD: Cabang §13.2
```

### PHASE 13.3 — Pemindahbukuan titipan

```text
PHASE 13.3 — Jurnal Pemindahbukuan (§13.3)
Sources: Cabang §13.3; §3.2 contoh
Prasyarat: 12.2; 12.1
In scope:
  - Patokan HANYA cabang norek sumber × tujuan (home teller tidak menambah baris/tag)
  - Same: 2 baris; lintas: 4 + RAK (sumber Cr passiva; tujuan Dr aktiva)
DoD smoke: PB 001→001; PB 001→002; pastikan home user 003 tidak muncul sebagai tag ekstra
Cek balik MD: Cabang §13.3
```

### PHASE 13.4 — Pendapatan

```text
PHASE 13.4 — Jurnal Pendapatan (§13.4)
Sources: Cabang §13.4 (kedua rezim)
Prasyarat: 12.2; 12.1
In scope:
  - Rezim TUNAI/TRANSFER: sisi kas/bank = home poster; sisi P/L leaf+dropdown cabang
  - Rezim TITIPAN: kerangka seperti PB; lawan = Pendapatan + dropdown cabang
DoD smoke: satu trx tiap rezim same + satu lintas; tag benar
Cek balik MD: Cabang §13.4
```

### PHASE 13.5 — Biaya

```text
PHASE 13.5 — Jurnal Biaya (§13.5)
Sources: Cabang §13.5
Prasyarat: 13.4
In scope: mirror Pendapatan untuk biaya (Dr biaya); limit/otor OTOR_TRANSAKSI bila overlimit
DoD smoke: analog 13.4 untuk Biaya
Cek balik MD: Cabang §13.5
```

### PHASE 13.6 — Ledger Lokal

```text
PHASE 13.6 — Jurnal Ledger Lokal (§13.6)
Sources: Cabang §13.6
Prasyarat: 12.2; 12.1
In scope:
  - Multi Debet/Kredit; tiap baris pilih leaf + dropdown cabang (default home)
  - **Larang** pilih leaf Titipan Nasabah & leaf RAK secara manual
  - RAK **auto** net-per-cabang (bukan pairwise); urutan keluaran = blok Dr–Cr per cabang (konsolidasi) + **preview wajib** sebelum post
  - Tidak mengubah saldo titipan norek
  - Overlimit → OTOR_TRANSAKSI + limit LEDGER
  - Cap kartu ABA saat penempatan LL = home (selaras §19.7 / 15.10)
DoD smoke: 3 cabang dalam satu LL; net RAK per cabang; ΣDr=ΣCr; titipan norek tidak berubah; pilih Titipan/RAK manual ditolak
Cek balik MD: Cabang §13.6
```

### PHASE 13.7 — Reversal

```text
PHASE 13.7 — Reversal mirror tag+RAK (§13.7)
Sources: Cabang §13.7
Prasyarat: 13.1 (punya setoran lintas bertag)
In scope:
  - Mirror penuh jurnal asal (sisi, nominal, tag, RAK)
  - UI tetap input kode transaksi; cabang TIDAK dipilih ulang
  - Pengecualian: pelunasan dipercepat tidak bisa di-reversal
DoD smoke: reverse setoran lintas; GL kembali; coba reverse pelunasan → ditolak
Cek balik MD: Cabang §13.7
```

### PHASE 13.8 — Dropping Setuju

```text
PHASE 13.8 — Dropping Setuju tag cabang kontrak (§13.8)
Sources: Cabang §13.8; §5; §14
Prasyarat: 11.1; 12.1; 10.3; 12.2 (kolom siap)
In scope:
  - Persist `loan_contracts.kode_cabang` = home pengaju saat Setuju; histori → arah `001` (ikut migrasi 11.2 / kebijakan)
  - semua jurnal aktivasi (cair, biaya, PPKA Pair1) tag cabang itu; TANPA RAK
  - nomor kontrak/rekening pola §5 saat Setuju (bukan draft)
  - Gate COA produk/PPKA/Pair1/Titipan + RAK + cabang aktif
  - kandidat otor DROPPING_KREDIT di home pengaju
Migrasi DB: V10x NEW `loan_contracts.kode_cabang` + backfill 001 bila belum di 12.2
DoD smoke: pengaju home 002 → nomor …/002/…; rekening 002…; kontrak.kode_cabang=002; semua journal lines 002
Cek balik MD: Cabang §13.8
```

### PHASE 13.9 — Pelunasan dipercepat

```text
PHASE 13.9 — Pelunasan dipercepat tag kontrak (§13.9)
Sources: Cabang §13.9; CORE rumus pelunasan
Prasyarat: 13.8
In scope:
  - Channel TITIPAN; semua jurnal tag cabang kontrak; tanpa RAK
  - Otor OTOR_PELUNASAN_DIPERCEPAT di home pengaju; selalu wajib otor
  - Tidak bisa reverse
DoD smoke: pelunasan kontrak 002 → jurnal 002; reverse ditolak; titipan terpotong
Cek balik MD: Cabang §13.9
```

### PHASE 13.10 — Kas Kasanah

```text
PHASE 13.10 — Kas Kasanah same-home (§13.10)
Sources: Cabang §13.10
Prasyarat: 12.2
In scope:
  - Kedua sisi kas tag home teller; selalu without RAK
  - Saldo UI/gate = net leaf global (bukan per cabang)
  - Overlimit → OTOR_TRANSAKSI + limit KAS_KASANAH di home
DoD smoke: tidak ada baris RAK; tag = home; overlimit filter kandidat home
Cek balik MD: Cabang §13.10
```

### PHASE 13.11 — EOD closeout + PAID_OFF titipan policy

```text
PHASE 13.11 — Closeout lunas alami + policy PAID_OFF (§13.11)
Sources: Cabang §13.11; CORE §0 no.42h–43a,42i
Prasyarat: 12.3
In scope:
  - Pipeline: auto debet → **(1b) closeout** → amor…; semua baris PAID → PAID_OFF + saldo_berjalan=0 + PPKA muntah + Pair2; titipan boleh sisa
  - Jurnal closeout PPKA+Pair2 tag cabang kontrak; tanpa RAK
  - **Policy PAID_OFF (ubah runtime bila masih salah):** tolak **semua uang masuk** titipan (Setoran / PB tujuan / channel naik); **izinkan semua uang keluar** (Penarikan, PB sebagai sumber, dll.) — koreksi bila runtime lama menolak keluar
  - Pastikan Manual Debet tidak jadi jalur produksi (wipe di 18.1)
DoD: closeout tag cabang kontrak; setoran/PB masuk ke PAID_OFF ditolak; Penarikan/PB keluar dari PAID_OFF **boleh**
Cek balik MD: Cabang §13.11; CORE §0 no.42i/43a
```

### PHASE 13.12 — Inventaris/BDD/Persediaan tag home pengaju (pembukuan)

```text
PHASE 13.12 — Tag jurnal Inventaris/BDD/Persediaan
Sources: Cabang §2; §9.1; Persediaan §7; pola Inventaris
Prasyarat: 12.2; 9.2 bila Persediaan sudah ada
In scope:
  - Posting Inventaris/BDD/Persediaan bertag home pengaju
  - Mutasi hanya home = cabang record (+ menu)
Out of scope: pixel laporan (§15)
DoD: create di user home 002 → jurnal 002
Cek balik MD: Persediaan §7; Cabang §9.1
```

---

## Section 14 — Hak & Limit × cabang

### PHASE 14.1 — Model hak/limit per kode_cabang + UI 000

```text
PHASE 14.1 — Hak & Limit dimensi cabang
Sources: Cabang §14; §14.1–§14.3
Prasyarat: 10.3
In scope:
  - Semua jenis hak termasuk DROPPING_KREDIT, OTOR_TRANSAKSI, OTOR_REVERSAL, OTOR_PELUNASAN_DIPERCEPAT, PENGKINIAN_DATA, OTOR_PERSEDIAAN (+ semua limit jenis)
  - UI multi-centang; `000` paling atas; label angka saja; hide `000` jika hanya 1 cabang
  - Isi via `000` → **salin** ke semua `00X` aktif; bila angka/limit beda antar cabang → `000` tampil kosong
  - Persist per user × kode_cabang; migrasi existing → salin ke tiap `00X` (via pola `000`)
  - Wire side-effect redeem 10.1: slot baru → user biasa `00X` kosong; SA auto-centang
Out of scope: filter inbox (14.2)
Migrasi DB: V10x NEW tabel hak/limit per cabang + migrate dari model lama
DoD: user OTOR_TRANSAKSI hanya di 001 tidak muncul untuk pengaju home 002; salin dari 000 bekerja
Cek balik MD: Cabang §14; Persediaan §5 (OTOR_PERSEDIAAN)
```

### PHASE 14.2 — Runtime cek home pengaju + inbox tanpa filter cabang

```text
PHASE 14.2 — Kandidat otor = hak di home pengaju
Sources: Cabang §14.4; §13 otor notes
Prasyarat: 14.1
In scope:
  - Filter kandidat dropdown memakai home pengaju
  - Inbox otorisasi tanpa filter cabang (semua pending assignee)
DoD: lintas skenario pengaju 002 / otor 001 tidak lolos tanpa hak 002
Cek balik MD: Cabang §14.4
```

---

## Section 15 — CIF, Master Laporan, filter 000, pixel §19

### PHASE 15.1 — CIF company-wide §16

```text
PHASE 15.1 — Nasabah/CIF policy §16
Sources: Cabang §16; §17 (laporan nasabah BEBAS)
Prasyarat: 10.3
In scope:
  - list CIF semua user; tambah/edit bebas; KOL/identity rules §16
  - kredit-related mutasi = home
  - Pastikan Laporan Nasabah / list nasabah TIDAK mendapat kontrol filter Cabang (kelas BEBAS)
Out of scope: filter cabang di list nasabah
DoD: user cabang 002 lihat CIF dibuat 001; tidak ada dropdown Cabang di laporan nasabah
Cek balik MD: Cabang §16; §17
```

### PHASE 15.2 — Master Laporan scope TERBATAS/BEBAS

```text
PHASE 15.2 — Master → Master Laporan
Sources: Cabang §17
Prasyarat: 10.2; 14.1
In scope:
  - Menu `MASTER_LAPORAN` SA only; UI centang pola §14 (`000` + `00X`)
  - Persist scope per `00X`; `000` = semua + izinkan mode konsolidasi
  - **Migrasi default user:** auto-centang **HOME saja** (bukan semua cabang)
  - **SA:** `000` innate terkunci; redeem BRANCH → auto-centang `00X` baru (selaras 10.1)
  - Scope kosong → list/laporan TERBATAS kosong + pesan §18.2
  - TERBATAS keys: NERACA, LABA_RUGI, BUKU_BESAR, JURNAL, NOMINATIF_KREDIT, ANGSURAN, TRANSAKSI, INVENTARIS, BDD, AGUNAN, KEHADIRAN, PERSEDIAAN, LAPORAN_COLLECTOR (+ §17.3)
  - BEBAS: nasabah dll; shared scope resolver BE untuk list + laporan
  - Scope operasional Admin Kredit + Rincian ABA §17.5
Out of scope: pixel tiap layar
Migrasi DB: V10x NEW master laporan scope + backfill HOME
DoD: user tanpa centang Neraca 002 tidak bisa lihat 002; user baru hanya HOME; SA punya 000
Cek balik MD: Cabang §17.3–§17.5
```

### PHASE 15.3 — Kerangka filter UI §18

```text
PHASE 15.3 — Komponen filter Cabang 00X/000
Sources: Cabang §18; §19.0
Prasyarat: 15.2
In scope:
  - Shared control: label Cabang; opsi 000 (bila ML) lalu 001…; 000 paling atas; default home; selalu tampil
  - URL cabang=; Reset → home; tanpa gabungan parsial; pesan scope kosong
  - RAK eliminasi rules saat mode 000 bila laporan menampilkan RAK
Out of scope: wiring semua halaman (phase pixel)
DoD: Story/demo page atau 1 laporan memakai control benar
Cek balik MD: Cabang §18; §19.0
```

### PHASE 15.4 — Pixel §19.1 Jurnal

```text
PHASE 15.4 — Pixel Laporan Jurnal
Sources: Cabang §19.1
Prasyarat: 15.3; 12.2
In scope: urutan filter; Reset; URL; export meta/filename; dimensi tag jurnal
DoD: filename laporan-jurnal-…-001|000.…; meta Cabang
Cek balik MD: Cabang §19.1
```

### PHASE 15.5 — Pixel §19.2 Neraca (+ detail)

```text
PHASE 15.5 — Pixel Neraca
Sources: Cabang §19.2; §4
Prasyarat: 15.3; 12.3
In scope: console+detail; RAK hide-own/no-minus/eliminasi 000; URL navigasi bawa cabang
DoD: mode 000 eliminasi RAK; satu 00X hide-own
Cek balik MD: Cabang §19.2; §4
```

### PHASE 15.6 — Pixel §19.3 Laba Rugi (+ detail)

```text
PHASE 15.6 — Pixel Laba Rugi
Sources: Cabang §19.3
Prasyarat: 15.3
DoD: mirror pola Neraca untuk LR; filename benar
Cek balik MD: Cabang §19.3
```

### PHASE 15.7 — Pixel §19.4 Buku Besar

```text
PHASE 15.7 — Pixel Buku Besar
Sources: Cabang §19.4
Prasyarat: 15.3
DoD: filter Cabang+COA+range; URL coa=; export meta
Cek balik MD: Cabang §19.4
```

### PHASE 15.8 — Pixel §19.5 Inventaris

```text
PHASE 15.8 — Pixel Laporan Inventaris
Sources: Cabang §19.5
Prasyarat: 15.3
DoD: dimensi home pembuat; tab berwujud; mode 000 kolom Cabang
Cek balik MD: Cabang §19.5
```

### PHASE 15.9 — Pixel §19.6 BDD

```text
PHASE 15.9 — Pixel Laporan BDD
Sources: Cabang §19.6
Prasyarat: 15.3
DoD: analog Inventaris tanpa tab jenis
Cek balik MD: Cabang §19.6
```

### PHASE 15.10 — Pixel §19.7 Rincian ABA

```text
PHASE 15.10 — Pixel Rincian ABA
Sources: Cabang §19.7; §17.5
Prasyarat: 15.3
DoD: non-home view-only; mode 000 aksi per baris home-only; filename rincian-aba-…
Cek balik MD: Cabang §19.7
```

### PHASE 15.11 — Pixel §19.8 batch laporan

```text
PHASE 15.11 — Pixel Nominatif / Angsuran / Agunan / Transaksi
Sources: Cabang §19.8
Prasyarat: 15.3
In scope: keempat layar; dimensi sesuai tabel §19.8; detail by id; return query
DoD: tiap layar URL cabang= + export meta
Cek balik MD: Cabang §19.8
```

### PHASE 15.12 — Pixel §19.9 list operasional

```text
PHASE 15.12 — Pixel list Kredit / Dropping / Agunan / Collection redirect
Sources: Cabang §19.9
Prasyarat: 15.3; 14.2
In scope: filter + mutasi home-only; Collection → /pelaporan/angsuran
DoD: non-home tidak bisa ajukan/edit; Collection redirect OK
Cek balik MD: Cabang §19.9
```

### PHASE 15.13 — Pixel §19.10 Laporan Kehadiran + §19.12 Collector

```text
PHASE 15.13 — Pixel Cabang Kehadiran + Collector CORE
Sources: Cabang §19.10; §19.12; EDGE §2.10; §4.6
Prasyarat: 15.3; 3.4; 7.3
In scope:
  - Kehadiran: dimensi titik absen; ML KEHADIRAN
  - Collector: dimensi cabang kontrak; multi-kontrak row di tiap 00X; Edge tetap company-wide
DoD: filter 002 Kehadiran hanya titik 002; Collector 002 hanya CIF berkontrak 002+feedback
Cek balik MD: Cabang §19.10; §19.12
```

### PHASE 15.14 — Pixel Laporan Persediaan (pola Inventaris)

```text
PHASE 15.14 — Pixel Laporan Persediaan × cabang
Sources: Persediaan §6–§7; Cabang §19.0; §19.5 (analog); §17.3 PERSEDIAAN
Prasyarat: 15.3; 9.5
In scope:
  - Sisip filter Cabang; dimensi home pembuat; URL/export/filename {001|000}
  - Mutasi /pembukuan/persediaan home-only (selaras Inventaris)
DoD: mode 000 kolom Cabang; user tanpa ML tidak lihat cabang lain
Cek balik MD: Persediaan §6; Cabang §17.3; §19.0
```

### PHASE 15.15 — §15 residual Pengaturan/Master/Admin Kredit

```text
PHASE 15.15 — Inventaris §15 residual (cek & tutup gap)
Sources: Cabang §15; §9.11–§9.12
Prasyarat: 15.12
In scope:
  - Audit tiap item §15.1–§15.3: apakah perlu filter/tag/home — kerjakan yang Must tertinggal
  - Termasuk: Master Kredit mapping tag di posting; Master Transaksi leaf; Master Pembukuan Inv/BDD tag; prefs kolom laporan (Later OK)
  - Jangan kerjakan §15.4 ditunda kecuali diminta / 15.16
Out of scope: open multi-Edge
DoD: checklist §15 ditick di PR description
Cek balik MD: Cabang §15; §9
```

### PHASE 15.16 — Pixel opsional Jadwal / Pelunasan (§19.11)

```text
PHASE 15.16 — (Opsional) Filter Cabang di Jadwal & list Pelunasan
Sources: Cabang §19.11; pola §19.0
Prasyarat: 15.3; 15.12
In scope:
  - `/proses/jadwal` dan/atau `/proses/pelunasan`: sisip filter Cabang bila produk butuh
  - Ikuti §19.0 (URL cabang=, Reset home, detail by id)
Out of scope: wajib MVP — boleh skip jika tidak diminta manusia
DoD: bila dikerjakan, smoke URL+filter sama laporan lain
Cek balik MD: Cabang §19.11
Stop & tanya jika: tidak jelas apakah wajib — default **skip** sampai diminta
```

---

## Section 16 — Harden EDGE × Cabang

### PHASE 16.1 — Kehadiran multi-titik + Absensi §2.14

```text
PHASE 16.1 — Sync Kehadiran multi-cabang
Sources: EDGE §2.14; Cabang §7
Prasyarat: 3.x; 10.2; 10.3
In scope:
  - Master Kehadiran per cabang (jam+lat/lng+radius)
  - Push SEMUA titik aktif ke Edge
  - Absen any-office: match radius; overlap → nearest / tie-break kode lebih kecil
  - Jam kepatuhan = jam titik match; staging kode_cabang masuk/pulang
  - Skip titik cabang nonaktif
  - home_branch meta-only di Edge (bukan membatasi lokasi absen)
DoD: absen di titik 002 tercatat 002 meski home user 001; titik nonaktif ditolak
Cek balik MD: EDGE §2.14; Cabang §7
```

### PHASE 16.2 — Denah Origin nearest

```text
PHASE 16.2 — Denah Origin = Kehadiran terdekat
Sources: EDGE §3.5; Cabang §8
Prasyarat: 6.3; 16.1
In scope: Origin A = titik Kehadiran terdekat ke destination; tie-break kode kecil; skip nonaktif/tanpa koordinat
DoD: dua titik → pilih nearest; tanpa titik sama sekali → Generate ditolak
Cek balik MD: Cabang §8; EDGE §3.5
```

### PHASE 16.3 — Smoke E2E EDGE×Cabang

```text
PHASE 16.3 — Smoke terpadu EDGE × Cabang
Sources: EDGE §0.0 F; Cabang §11; §19.10; §19.12
Prasyarat: 16.1–16.2; 15.13
In scope: skrip/checklist manual:
  - Push user+kehadiran+denah+pool
  - Absen lintas kantor → laporan filter cabang
  - Collector Edge company-wide → laporan CORE terfilter kontrak
  - Otor Edge tetap jalan
Out of scope: HQ
DoD: checklist ditandatangani di PR/notes
Cek balik MD: Cabang §11; EDGE §2.14; §4.6
```

---

## Section 17 — Xentrix HQ

### PHASE 17.1 — Scaffold HQ + auth + master perusahaan

```text
PHASE 17.1 — HQ app skeleton + perusahaan + hq_users
Sources: HQ §0–§1; §5; §8
Prasyarat: Section 10 BRANCH redeem hidup di CORE
In scope:
  - Web app monorepo internal (folder hq/ default — Stop & tanya jika beda)
  - Auth terpisah total dari CORE buyer
  - Master perusahaan seadanya (nama + notes)
Out of scope: generate token
Migrasi DB: DB HQ sendiri atau schema terpisah
DoD: login HQ; CRUD perusahaan minimal
Cek balik MD: HQ §0–§1
```

### PHASE 17.2 — Issue lisensi CORE/EDGE/BRANCH + audit

```text
PHASE 17.2 — Generate token + riwayat + export
Sources: HQ §2–§4; §7; tools/license/issue-license.py (lapisi)
Prasyarat: 17.1; CORE verifier kind
In scope:
  - Claim kind/mid/nbf/exp/nonce + seat BRANCH
  - CORE/EDGE generate longgar; BRANCH ketat + dropdown merah/hijau §3
  - Jendela 1 jam; regenerate = baris baru
  - Private key HANYA di mesin HQ
  - Riwayat + export CSV/Excel
  - Tidak ada blacklist MVP
Out of scope: package zip
DoD: token BRANCH seat=2 redeem sukses di CORE lab; export filter jalan
Stop & tanya jika: format string prefix exact + migrasi v2
Cek balik MD: HQ §2–§4; §7; Cabang §0
```

### PHASE 17.3 — Package zip Delta/Full dari arsip

```text
PHASE 17.3 — HQ package requests dari arsip
Sources: HQ §6; releases/patches/NOTES-FOR-CURSOR.md; README patches; scripts/package-prod.sh
Prasyarat: 17.1; proses bump/arsip sudah dipahami
In scope:
  - UI Delta (pilih versi patch saja) + Full (pilih Y)
  - Init = Full + instruksi; loncat = Full bukan rantai delta
  - Jangan git-diff live per request; baca arsip permanen
  - Catat hq_package_requests; wajib pilih perusahaan
Out of scope: tombol bump otomatis penuh dari HQ (boleh checklist Cursor tetap)
DoD: unduh zip delta punya manifest+payload; full tidak timpa .env di instruksi
Cek balik MD: HQ §6; NOTES-FOR-CURSOR.md
```

---

## Section 18 — Closeout CORE + audit coverage

### PHASE 18.1 — Wipe Manual Debet + pastikan EOD 1b

```text
PHASE 18.1 — Manual Debet wipe + EOD closeout
Sources: CORE §0 no.42h,43a; Cabang §13.11; §13.12 (Gate A histori)
Prasyarat: 13.11 idealnya
In scope:
  - Hapus/nonaktifkan jalur Manual Debet dari menu & API produksi (atau hard-disable); histori `MANUAL_DEBET` tetap dilabel di laporan
  - Pastikan closeout alami EOD 1b hidup
  - Histori Manual Debet **harus bertag** `kode_cabang` agar lolos Gate A (backfill 001 bila perlu — migrasi NEW)
  - Jangan bump version hanya karena ini kecuali rilis
Migrasi DB: V10x NEW tag backfill histori Manual Debet bila null
DoD: menu Manual Debet tidak tersedia; lunas alami lewat EOD; EOD tidak gagal Gate A karena histori MD tanpa tag
Cek balik MD: CORE §0 no.42h–43a; Cabang §13.12
```

### PHASE 18.2 — Audit coverage playbook vs blueprint

```text
PHASE 18.2 — Audit silang coverage (dokumen)
Sources: Playbook Section 20 matriks; semua BLUEPRINT-*
Prasyarat: coding Sections 2–17 dianggap selesai atau hampir
In scope:
  - Centang matriks Section 20
  - Catat sisa open parking lot yang memang ditunda
  - Update riwayat playbook bila ada phase tambahan
Out of scope: fitur baru
DoD: tidak ada baris matriks “Must” tanpa phase/status
Cek balik MD: semua companion §0 / §99 / §10 open
```

### PHASE 18.3 — Bantuan catalog + factory wipe note (Later Must-ish)

```text
PHASE 18.3 — Bantuan & factory wipe amankan master cabang
Sources: Cabang §9.10; Persediaan §9 no.7
Prasyarat: fitur terkait sudah hidup
In scope:
  - Update bantuan: penomoran, RAK, kehadiran, lisensi, persediaan
  - Factory wipe: jangan hapus master cabang/RAK tak sengaja
DoD: guide muncul; wipe aman di smoke
Cek balik MD: Cabang §9.10
```

---

## Section 19 — Lab ops EDGE (opsional setelah coding)

### PHASE 19.1 — Lab 2-laptop checklist

```text
PHASE 19.1 — Lab Fase 1–2 (2 laptop LAN + HP)
Sources: EDGE §6.1–§6.4
Prasyarat: modul EDGE coded
In scope:
  - Fase 1: checklist §6.4 (Mac Core + Windows Edge, satu LAN, URL = IP-Windows bukan localhost, firewall, NTP WIB, Push User → login → wajah → 1 aksi → Tarik sekarang; otor poll ~10 dtk opsional)
  - Fase 2: HP satu Wi‑Fi buka UI Edge `http://IP-Windows:port` — kamera + GPS nyata (peringatan HTTP insecure origin)
Out of scope: VPS/Cloudflare (19.2); vendor final
DoD: catatan lab Fase 1+2 tersimpan (docs/ atau NOTES)
Artefak: docs/lab-edge/01-lab-2pc-checklist.md · smoke-19.1.sh
Cek balik MD: EDGE §6.3–§6.4
```

### PHASE 19.2 — VPS + Cloudflare arah

```text
PHASE 19.2 — Deploy Edge VPS + Cloudflare
Sources: EDGE §6.5–§6.7
Prasyarat: 19.1
In scope: arah deploy Edge ke VPS/PC-as-VPS; Cloudflare DNS/HTTPS/WAF/rate limit; NTP
Stop & tanya: vendor/domain/port → dijawab: vendor open (rekom DO); lab 2 PC dulu; domain/port open §6.7
DoD: dokumen arah CORE pull lewat URL Edge aman (API key); Core tetap tidak expose port publik
Artefak: docs/lab-edge/02-vps-cloudflare-arah.md · smoke-19.2.sh
Cek balik MD: EDGE §6.5; §0.1
```

### PHASE 19.3 — VPN multi-cabang Core (arah)

```text
PHASE 19.3 — Catatan VPN antar kantor Core
Sources: EDGE §6.6; Cabang multi-office
Prasyarat: Cabang hidup
In scope: dokumentasikan arah MikroTik (setting jaringan) + alternatif ZeroTier — bukan wajib coding app
DoD: runbook singkat ada
Artefak: docs/lab-edge/03-vpn-mikrotik-arah.md · smoke-19.3.sh
Cek balik MD: EDGE §6.6
```

---

## Section 20 — Matriks coverage (anti-tersisa)

Centang saat audit **PHASE 18.2** (2026-11-21); lab §6 dilengkapi dokumen **PHASE 19.1–19.3** (2026-11-21).  
Acuan audit tambahan: checklist EDGE §2–§6 + Cabang §9–§19 (sudah di-merge ke v1.2).  
Legenda **Status:** `[x]` coded/docs DoD · `parking` = §0.6 / companion open · `skip` = opsional default · `ditunda` = sengaja di luar playbook coding.

### 20.1 EDGE

| Spek | Phase | Status |
| --- | --- | --- |
| §99 / menu_code seed | 2.0 | [x] |
| §0.0 Lisensi/gate/hide | 2.1 | [x] |
| §0.1 Topologi/URL/worker | 2.2–2.3 | [x] |
| §0.2 User/push/login/wajah | 2.4–2.5 | [x] |
| SMTP + Google key settings | 2.6 | [x] |
| §1 BAP Edge+pull+Laporan+Master Pengajuan Kr | 4.1–4.3 | [x] |
| §1.11 Foto Agunan/Model AI | 5.1–5.2 | [x] |
| §2 Absensi+Kehadiran+Laporan | 3.1–3.4 | [x] |
| §2.14 multi-cabang sync | 16.1 | [x] |
| §3 Denah | 6.0–6.3; Origin harden 16.2 | [x] |
| §4 Collector pool/feedback/laporan/Gmap/Angsuran/Pantau | 7.1–7.6 | [x] |
| §4.6 filter cabang CORE | 15.13 | [x] |
| §5 Otorisasi Web+Email | 8.1–8.2 | [x] |
| §6 Lab | 19.1–19.3 | [x] docs `lab-edge/` · open §6.7 vendor/domain/port |
| §99 opens | parking §0.6 / tetapkan di phase terkait | parking |

### 20.2 Cabang

| Spek | Phase | Status |
| --- | --- | --- |
| §0–§1 BRANCH+Master Cabang | 10.1–10.2 | [x] |
| §6 home_branch | 10.3 | [x] |
| §5 penomoran+backfill | 11.1–11.2 | [x] |
| §2–§3 RAK | 12.1 | [x] |
| Tag jurnal | 12.2 | [x] |
| §13.12 Gate EOD | 12.3 | [x] |
| §4 tampilan RAK neraca | 12.4 (+ UI 15.5) | [x] |
| §13.1–§13.11 | 13.1–13.11 | [x] |
| Pembukuan tag Inv/BDD/Persediaan | 13.12 | [x] |
| §14 hak/limit | 14.1–14.2 | [x] |
| §16 CIF | 15.1 | [x] |
| §17 ML | 15.2 | [x] |
| §18 filter | 15.3 | [x] |
| §19.0–§19.12 | 15.4–15.13 | [x] |
| Persediaan pixel | 15.14 | [x] |
| §15 residual | 15.15 | [x] |
| §19.11 Jadwal/Pelunasan (opsional) | 15.16 | skip |
| §7–§8 × EDGE | 16.1–16.2 | [x] |
| §9 inventaris dampak | tersebar 10–16; audit 15.15+18.2 | [x] |
| §9.10 Bantuan + factory wipe cabang | 18.3 | [x] |
| §10 open | parking §0.6 | parking |

### 20.3 Persediaan

| Spek | Phase | Status |
| --- | --- | --- |
| Menu/hak/master | 9.1 | [x] |
| Create+jurnal | 9.2 | [x] |
| Pengkinian | 9.3 | [x] |
| Convert | 9.4 | [x] |
| Laporan+ML | 9.5; 15.14 | [x] |
| Multi-cabang arah | 13.12; 14.x; 15.14 | [x] |

### 20.4 HQ

| Spek | Phase | Status |
| --- | --- | --- |
| §0–§1 skeleton+perusahaan | 17.1 | [x] |
| §2–§4 lisensi | 17.2 | [x] |
| §6 package | 17.3 | [x] |
| §5 skema data (arah) | 17.1–17.2 | [x] |
| §7 dampak verifier CORE | 17.2 | [x] |
| §8 opens | parking / Stop & tanya | parking |

### 20.5 CORE closeout terkait companion

| Spek | Phase | Status |
| --- | --- | --- |
| Manual Debet wipe / EOD 1b / PAID_OFF | 13.11; 18.1 | [x] |
| Pointer naming Master Transaksi / OTOR_TRANSAKSI | 1.2 | [x] |
| Persediaan pointer §0 no.36a | 9.x | [x] |
| Lisensi tabs | 2.1; 10.1 | [x] |

### 20.6 Yang sengaja TIDAK masuk coding playbook ini

| Item | Alasan | Status |
| --- | --- | --- |
| Analisa kredit / badan usaha / GPS agunan CORE / RBAC | CORE ditunda | ditunda |
| Audit Trail modul penuh | CORE ditunda | ditunda |
| Native mobile | Ditunda | ditunda |
| Blacklist lisensi | HQ MVP tidak | ditunda |
| Multi-Edge | Open | parking |
| Rewrite seluruh IA CORE “Segera hadir” historis | Pointer saja; runtime sudah laporan | ditunda |

---

## Section 21 — Cara copy ke agent tab (contoh)

```text
Kamu agent implementasi Xentrix.
Ikuti PERSIS phase berikut dari PLAYBOOK-IMPLEMENTASI-XENTRIX.md.
Jangan kerjakan phase lain.
Conflict naming: MASTER_TRANSAKSI + OTOR_TRANSAKSI (Cabang/runtime menang).
Schema: HANYA Flyway NEW ≥ V106; jangan edit V1–V105.
UI/pesan: Bahasa Indonesia.
Setelah DoD: cek balik companion MD yang disebut phase.

<TEMPPEL BLOK PHASE x.y DI SINI>
```

---

## Riwayat playbook

| Ver | Tanggal | Catatan |
| --- | --- | --- |
| 1.0 | 2026-11-20 | Playbook awal: Section 0–21; phase halus EDGE→Persediaan paralel→Cabang→HQ; V106+; conflict table; matriks coverage |
| 1.1 | 2026-11-20 | Tambah 2.0 menu_code seed, 2.6 SMTP/Google, 6.0 prasyarat Denah, 12.4 engine RAK §4; indeks+job sync table; DoD §13 diperketat; coverage matrix update |
| 1.2 | 2026-11-20 | Gap-fill dari audit EDGE §2–§6 + Cabang §9–§19: shell face/Leaflet/staging; Nasabah null≠0,0; Denah artefak; Collector blok B/C default 80/10; otor Core-wins+OTOR_TRANSAKSI; redeem side-effect hak/ML; postPair tag; LL larang Titipan/RAK+preview; loan_contracts.kode_cabang; PAID_OFF uang keluar; ML default HOME; MD histori Gate A; phase 15.16 opsional |
| 1.3 | 2026-11-20 | Rapikan Foto AI §1.11 (folder/Z/Y/80-20/FINAL/PDF 3 kolom); BAP §1.8 out of scope; lab Fase 1–2 HP; indeks 86 phase; HQ §5/§7 di matriks |
| 1.4 | 2026-11-21 | PHASE 18.2: centang matriks §20 + status; parking lot tersisa dicatat di `scripts/notes/phase-18.2-coverage-audit.md`; Manual Debet wipe = 18.1 |
| 1.5 | 2026-11-21 | PHASE 19.1–19.3: lab ops EDGE §6 → `docs/lab-edge/` (checklist 2 PC + arah VPS/CF open + VPN MikroTik); smoke-19.*; matriks §6 Lab = [x] docs (open §6.7 tetap) |
