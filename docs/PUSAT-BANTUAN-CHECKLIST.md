# Pusat Bantuan — Checklist Dokumentasi

Tracking draft panduan Resource Center. Satu baris = satu guide (satu halaman menu UI).

## Cara kerja

1. Kerjakan **satu nomor** per sesi (urutan dari atas).
2. Draft isi dari kode (boleh singkat, harus mudah dibaca).
3. Review bersama → revisi jika perlu.
4. Ubah status jadi **`finish`** hanya setelah disetujui.
5. Lanjut nomor berikutnya. Jangan skip.

### Status

| Status | Arti |
|--------|------|
| `todo` | Belum dikerjakan |
| `draft` | Draft sudah dibuat, menunggu review |
| `revisi` | Perlu diperbaiki setelah kritik |
| `finish` | Disetujui, selesai |

### Aturan konten (disepakati)

- Bahasa: **100% Indonesia** (UI + isi panduan).
- Satu guide = satu halaman menu; di dalamnya section per tab / input / pengaturan (pola A).
- Tanpa gambar; teks saja.
- Jangan mengarang fitur/route/aturan yang tidak ada di kode → tandai `needs-review` di dalam guide bila ragu.
- Export PDF: **per guide** saja.
- Letterhead PDF: nama perusahaan dari branding; fallback global **`Xentrix`**; bila kosong khusus konteks bantuan boleh **`Xentrix - Pusat Bantuan`**.
- Menu **Bantuan** selalu terlihat untuk user login (tidak tergantung grant menu).
- Isi katalog yang tampil ke user: **hanya modul yang menunya dia punya** (plus Dashboard & Bantuan).
- Resource Center butuh login.
- Tidak ada walkthrough / onboarding paksa / chatbot.

### File isi guide (nanti)

Setelah skeleton Resource Center ada, isi panduan hidup di katalog kode (mis. `frontend/src/bantuan/catalog/`).  
Checklist ini tetap sumber kebenaran progress **54 steps**.

---

## Progress

- Total: **54**
- Finish: **0**
- Draft / revisi: **54**
- Todo: **0**

---

## Checklist (urutan UI)

### Umum

| # | Status | Guide | Route | Menu code | Catatan |
|---|--------|-------|-------|-----------|---------|
| 1 | `draft` | Dashboard | `/` | *(semua login)* | Ringkasan beranda, navigasi awal |
| 54 | `draft` | Cara pakai Pusat Bantuan | `/bantuan` | *(selalu ada)* | Meta-guide; kerjakan terakhir |

### Setting

| # | Status | Guide | Route | Menu code | Catatan |
|---|--------|-------|-------|-----------|---------|
| 2 | `draft` | Pengaturan Sistem | `/setting/sistem` | `SETTING_SISTEM` | Branding, identitas, kop surat, dll. |
| 3 | `draft` | Pengguna & Akses | `/setting/users` | `SETTING_USER` | User, role/akses dasar |
| 4 | `draft` | Aktifkan Menu | `/setting/menu` | `SETTING_MENU` | Di sidebar muncul bersama grant user-setting |
| 5 | `draft` | Hak Otorisasi | `/setting/hak` | `SETTING_HAK` | |
| 6 | `draft` | Limit Transaksi | `/setting/limit` | `SETTING_LIMIT_USER` | |
| 7 | `draft` | Keamanan | `/setting/keamanan` | *(UI via SETTING_USER)* | Idle session, dll. |
| 8 | `draft` | Penomoran | `/setting/penomoran` | `SETTING_PENOMORAN` | PHASE 18.3: note multi-cabang + factory wipe |
| 8b | `draft` | Lisensi | `/setting/lisensi` | `SETTING_LISENSI` | PHASE 18.3 |
| 9 | `draft` | Kolom Laporan | `/setting/kolom-laporan` | `SETTING_KOLOM_LAPORAN` | |

### Master

| # | Status | Guide | Route | Menu code | Catatan |
|---|--------|-------|-------|-----------|---------|
| 10 | `draft` | Master Operasional | `/master/operasional` | `MASTER_OPERASIONAL` | PHASE 18.3: Cabang + Kehadiran + Hari Libur |
| 11 | `draft` | Master Pembukuan | `/master/pembukuan` | `MASTER_PEMBUKUAN` | PHASE 18.3: RAK + Persediaan mapping |
| 12 | `draft` | Master Transaksi | `/master/transaksi` | `MASTER_TRANSAKSI` | Titipan, kas, non-tunai, mapping, dll. |
| 13 | `draft` | Master Kredit | `/master/kredit` | `MASTER_KREDIT` | Produk, parameter kredit, dll. |
| 13b | `draft` | Parameter Scoring | `/master/scoring` | `MASTER_SCORING` | Bobot 5C, ambang, jenis agunan, Rekap 5C, default; tanpa lisensi EDGE |
| 13c | `draft` | Pengaturan Surat PK | `/master/kredit/surat-pk` | `MASTER_KREDIT` | Mapping sumber data; hanya tampil saat modul add-on `SURAT_PK` aktif |

### Transaksi

| # | Status | Guide | Route | Menu code | Catatan |
|---|--------|-------|-------|-----------|---------|
| 14 | `draft` | Transaksi Setoran | `/transaksi/setoran` | `TRANSAKSI_SETORAN` | |
| 15 | `draft` | Transaksi Penarikan | `/transaksi/penarikan` | `TRANSAKSI_PENARIKAN` | |
| 16 | `draft` | Transaksi Pemindahbukuan | `/transaksi/pemindahbukuan` | `TRANSAKSI_PEMINDAHBUKUAN` | |
| 17 | `draft` | Transaksi Pendapatan | `/transaksi/pendapatan` | `TRANSAKSI_PENDAPATAN` | |
| 18 | `draft` | Transaksi Biaya | `/transaksi/biaya` | `TRANSAKSI_BIAYA` | |
| 19 | `draft` | Transaksi Kas Kasanah | `/transaksi/kas-kasanah` | `TRANSAKSI_KAS_KASANAH` | |
| 20 | `draft` | Transaksi Ledger Lokal | `/transaksi/ledger-lokal` | `TRANSAKSI_LEDGER_LOKAL` | |
| 21 | `draft` | Reversal Transaksi | `/transaksi/reversal` | `TRANSAKSI_REVERSAL` | |

### Admin Kredit

| # | Status | Guide | Route | Menu code | Catatan |
|---|--------|-------|-------|-----------|---------|
| 22 | `draft` | Nasabah | `/proses/nasabah` | `NASABAH` | |
| 23 | `draft` | Kredit | `/proses/kredit` | `KREDIT` | |
| 24 | `draft` | Dropping | `/proses/dropping` | `DROPPING` | |
| 25 | `draft` | Agunan | `/proses/agunan` | `AGUNAN` | |
| 26 | `draft` | Jadwal Angsuran | `/proses/jadwal` | `JADWAL` | |
| 27 | `draft` | Pelunasan Dipercepat | `/proses/pelunasan` | `TRANSAKSI_PELUNASAN_DIPERCEPAT` | |
| 28 | `wiped` | Manual Debet Angsuran | `/proses/manual-debet` | `MANUAL_DEBET_ANGSURAN` | PHASE 18.1 wipe — histori `MANUAL_DEBET` tetap dilabel di laporan |

### Pengajuan Kredit

| # | Status | Guide | Route | Menu code | Catatan |
|---|--------|-------|-------|-----------|---------|
| 28b | `draft` | Scoring | `/pengajuan/scoring` | `PENGAJUAN_SCORING` | Wizard 5C 9 langkah, Draft/Final, cetak 3 PDF; tanpa lisensi EDGE |
| 28c | `draft` | Surat PK | `/pengajuan/surat-pk` | `PENGAJUAN_SURAT_PK` | Isi, simpan, unduh Excel; hanya tampil saat modul add-on `SURAT_PK` aktif |

### Otorisasi

| # | Status | Guide | Route | Menu code | Catatan |
|---|--------|-------|-------|-----------|---------|
| 29 | `draft` | Otorisasi Pending | `/otorisasi/pending` | `OTORISASI_PENDING` | |
| 30 | `draft` | Inbox Otorisasi | `/otorisasi/inbox` | `OTORISASI_INBOX` | |
| 31 | `draft` | Outbox Otorisasi | `/otorisasi/outbox` | `OTORISASI_OUTBOX` | |

### Pembukuan

| # | Status | Guide | Route | Menu code | Catatan |
|---|--------|-------|-------|-----------|---------|
| 32 | `draft` | Rincian ABA | `/pembukuan/rincian-aba` | `PEMBUKUAN_RINCIAN_ABA` | |
| 33 | `draft` | Inventaris | `/pembukuan/inventaris` | `PEMBUKUAN_INVENTARIS` | |
| 34 | `draft` | BDD | `/pembukuan/bdd` | `PEMBUKUAN_BDD` | |
| 34b | `draft` | Persediaan | `/pembukuan/persediaan` | `PEMBUKUAN_PERSEDIAAN` | PHASE 18.3 |

### Pelaporan

| # | Status | Guide | Route | Menu code | Catatan |
|---|--------|-------|-------|-----------|---------|
| 35 | `draft` | Laporan Jurnal | `/pelaporan/jurnal` | `LAPORAN_JURNAL` | |
| 36 | `draft` | Laporan Buku Besar | `/pelaporan/buku-besar` | `LAPORAN_BUKU_BESAR` | |
| 37 | `draft` | Laporan Angsuran | `/pelaporan/angsuran` | `LAPORAN_ANGSURAN` | |
| 38 | `draft` | Laporan Nominatif Kredit | `/pelaporan/nominatif-kredit` | `LAPORAN_NOMINATIF_KREDIT` | |
| 39 | `draft` | Laporan Nasabah | `/pelaporan/nasabah` | `LAPORAN_NASABAH` | |
| 40 | `draft` | Laporan Agunan | `/pelaporan/agunan` | `LAPORAN_AGUNAN` | |
| 41 | `draft` | Laporan Transaksi | `/pelaporan/transaksi` | `LAPORAN_TRANSAKSI` | |
| 42 | `draft` | Laporan Neraca | `/pelaporan/neraca` | `LAPORAN_NERACA` | |
| 43 | `draft` | Laporan Laba Rugi | `/pelaporan/laba-rugi` | `LAPORAN_LABA_RUGI` | |
| 44 | `draft` | Laporan Inventaris | `/pelaporan/inventaris` | `LAPORAN_INVENTARIS` | |
| 45 | `draft` | Laporan BDD | `/pelaporan/bdd` | `LAPORAN_BDD` | |
| 45b | `draft` | Laporan Persediaan | `/pelaporan/persediaan` | `LAPORAN_PERSEDIAAN` | PHASE 18.3 |

### Audit

| # | Status | Guide | Route | Menu code | Catatan |
|---|--------|-------|-------|-----------|---------|
| 46 | `draft` | Log Interface | `/audit/interface` | `AUDIT_LOG_INTERFACE` | |
| 47 | `draft` | Log Database | `/audit/database` | `AUDIT_LOG_DATABASE` | |
| 48 | `draft` | Log Backend | `/audit/backend` | `AUDIT_LOG_BACKEND` | |

### Operasional harian

| # | Status | Guide | Route | Menu code | Catatan |
|---|--------|-------|-------|-----------|---------|
| 49 | `draft` | End of Day / Start of Day | `/eod` | `EOD` | Label UI berubah sesuai status hari; auto-backup SQL sebelum SOD/EOD (UNLOCKED) |

### Backup & Restore

| # | Status | Guide | Route | Menu code | Catatan |
|---|--------|-------|-------|-----------|---------|
| 50 | `draft` | Backup Database | `/backup/database` | `BACKUP_DATABASE` | Manual dump SQL + daftar/unduh auto; trial terkunci |
| 51 | `draft` | Restore Database | `/backup/restore-database` | `BACKUP_RESTORE_DATABASE` | Unggah .sql; centang + ketik RESTORE; logout paksa |
| 52 | `draft` | Backup Uploads | `/backup/uploads` | `BACKUP_UPLOADS` | Zip nasabah/agunan/avatar/company; hanya manual |
| 53 | `draft` | Restore Uploads | `/backup/restore-uploads` | `BACKUP_RESTORE_UPLOADS` | Unggah zip; DB tidak diubah; sesi tetap |

---

## Urutan pengerjaan (ringkas)

```
1 → 2 → 3 → 4 → 5 → 6 → 7 → 8 → 9
→ 10 → 11 → 12 → 13
→ 14 → 15 → 16 → 17 → 18 → 19 → 20 → 21
→ 22 → 23 → 24 → 25 → 26 → 27 → 28
→ 29 → 30 → 31
→ 32 → 33 → 34
→ 35 → 36 → 37 → 38 → 39 → 40 → 41 → 42 → 43 → 44 → 45
→ 46 → 47 → 48
→ 49
→ 50 → 51 → 52 → 53
→ 54
```

**Sekarang aktif:** `#1–#54` semua draft (menunggu review); Todo 0 — tidak ada nomor berikutnya

---

## Log review (isi saat ada keputusan)

| Tanggal | # | Keputusan |
|---------|---|-----------|
| 2026-11-09 | — | Checklist dibuat; mulai dari #1 Dashboard setelah bahas format guide |
| 2026-11-09 | 1 | Skeleton Pusat Bantuan + draft guide Dashboard untuk smoke test UI |
| 2026-11-09 | 2–5 | Phase 1 draft Setting: pengaturan-sistem, pengguna-akses, aktifkan-menu, hak-otorisasi; tanpa section “tidak mengatur…” |
| 2026-11-09 | 6–9 | Phase 2 draft Setting: limit-transaksi, keamanan, penomoran, kolom-laporan |
| 2026-11-09 | 10–13 | Phase 3 draft Master: master-operasional, master-pembukuan, master-transaksi, master-kredit |
| 2026-11-09 | 14–17 | Phase 4 draft Transaksi: transaksi-setoran, transaksi-penarikan, transaksi-pemindahbukuan, transaksi-pendapatan |
| 2026-11-09 | 18–21 | Phase 5 draft Transaksi lanjutan: transaksi-biaya, transaksi-kas-kasanah, transaksi-ledger-lokal, transaksi-reversal |
| 2026-11-09 | 22–25 | Phase 6 draft Admin Kredit awal: nasabah, kredit, dropping, agunan |
| 2026-11-09 | 26–29 | Phase 7 draft: jadwal, pelunasan, manual-debet, otorisasi-pending |
| 2026-11-09 | 30–33 | Phase 8 draft: otorisasi-inbox, otorisasi-outbox, rincian-aba, inventaris |
| 2026-11-09 | 34–37 | Phase 9 draft: bdd, laporan-jurnal, laporan-buku-besar, laporan-angsuran |
| 2026-11-09 | 38–41 | Phase 10 draft: laporan-nominatif-kredit, laporan-nasabah, laporan-agunan, laporan-transaksi |
| 2026-11-09 | 42–45 | Phase 11 draft: laporan-neraca, laporan-laba-rugi, laporan-inventaris, laporan-bdd |
| 2026-11-09 | 46–49 | Phase 12 draft: log-interface, log-database, log-backend, eod; #50 ditunda |
| 2026-11-09 | 50 | Phase 13 draft: cara-pakai-pusat-bantuan (meta-guide terakhir); Todo 0 |
| 2026-11-10 | 50–53 | Draft guide Backup Database / Restore Database / Backup Uploads / Restore Uploads; meta-guide digeser ke #54 |
| 2026-12-28 | 13b, 28b | Draft guide Parameter Scoring dan Scoring (order katalog 60 dan 59) |
| 2026-12-30 | 13c, 28c | Draft guide Pengaturan Surat PK dan Surat PK (order katalog 62 dan 61), disembunyikan saat modul add-on mati |
