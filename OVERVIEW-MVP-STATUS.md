# Overview MVP — Big Picture & Status

> **Fungsi dokumen ini:** peta besar + status progress. **Tanpa** katalog field / rumus detail.  
> **Detail teknis / menu / field:** `BLUEPRINT-SISTEM-KREDIT.md` (**v0.13**) — **satu file**, tersegmentasi (jangan pecah menu ke MD baru).  
> **Cara pakai:** centang phase yang sudah selesai; perbaiki baris “salah arah” jika agent/chat lama menyimpang.  
> **Update terakhir:** 23 September 2026 (sync v0.13 — clamp JT + alokasi pokok→bunga→denda)

---

## Posisi sekarang

| Item | Status |
|------|--------|
| Blueprint detail **v0.13** | ✅ Dikunci (dokumen) — clamp JT + catatan alokasi bayar |
| PDF blueprint | ⚠️ Masih versi lama — regenerate hanya jika diminta |
| Coding / scaffold | ❌ **Belum mulai** (sengaja — dokumen dulu) |
| **Phase aktif berikutnya** | **Phase 1 — Foundation** (setelah diminta code) |

---

## Brand & stack (ingat singkat)

| Item | Keputusan v0.13 |
|------|-----------------|
| Brand UI | **MotoKredit** |
| Monorepo | Spring Boot (**Maven**) + React (**Vite** + **Ant Design**) + PostgreSQL |
| Auth | **Session cookie** |
| Login / shell | Ikuti **mockup**; Dashboard = **notebook kosong** (+ popup otor di Phase 3) |
| Seed SA (dev) | `admin` / `Admin@123` |
| Menu | Mapping mockup → modul di blueprint **§7** |
| Hak otorisasi | **Terpisah dari menu** — checklist SA per jenis (`DROPPING_KREDIT` dulu) |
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
  pilih 1 otor  **1 kredit : banyak agunan**
  Setuju/Tolak  foto tanpa GPS
       │
       ▼
  ⑤ AKTIF (Setuju) + NO. KONTRAK + JADWAL FLAT
     (JT = hari anniversary + clamp akhir bulan)
     atau DITOLAK (Tolak) → buat kredit draft baru
       │
       ▼
  ⑥ BAYAR / ALOKASI / REVERSAL (Teller)
     alokasi: pokok → bunga → denda → baris berikutnya
       │
       ├──► ⑦ COLLECTION (JTO / DPD / PTP)
       └──► ⑧ PEMBUKUAN (event → jurnal → GL)
```

**Syarat dropping:** nasabah + data kredit + **pilih 1 tukang otor**. **Bukan** syarat: agunan.

**Status kredit:**  
`DRAFT_INPUT` → `MENUNGGU_OTORISASI_DROPPING` → `ACTIVE` → `PAID_OFF`  
                      ↘ `DITOLAK` (terminal)

**Otorisasi (ingat):**  
- Kandidat tukang otor = **HAK OTORISASI** (SA), bukan menu.  
- Menu Otorisasi = **Inbox** (assignee) + **Outbox** (pengaju).  
- Popup Dashboard realtime; multi-pending = list → buka satu-satu.  
- Selama menunggu: boleh edit data & ganti otor. Setelah Setuju/Tolak: kunci.  
- Tolak → kredit baru (nasabah lama OK). Detail → blueprint **§5.6 + §12.6**.

**Jadwal & bayar (ingat):**  
- JT = hari anniversary Tanggal Mulai + **clamp / pukul mundur ke akhir bulan** (bukan pukul maju). Contoh: 31 Jan → 28 Feb → 31 Mar → 30 Apr. Detail → **§12.7 C**.  
- Alokasi (catatan Phase 4): **pokok → bunga → denda**; sisa ke baris berikutnya.

**Relasi (terkunci):**
- **1 nasabah : banyak kredit**
- **1 kredit : banyak agunan** (setiap agunan milik tepat satu kredit; bukan N:N)

---

## Progress per phase

Tandai: ✅ selesai · 🔄 sedang · ❌ belum · ⏸ ditunda

| Phase | Nama | Status | Inti (satu kalimat) |
|-------|------|--------|---------------------|
| — | Blueprint + keputusan **v0.13** | ✅ | Clamp JT + alokasi pokok→bunga→denda (dokumen) |
| **1** | Foundation | ❌ | Monorepo, login, SA, menu + **HAK OTORISASI**, master, Dashboard |
| **2** | Nasabah | ❌ | CRUD nasabah saja (**tanpa** agunan) |
| **3** | Kredit + Otorisasi + Agunan | ❌ | Kredit+drop+assignee/popup/Inbox; Tolak=`DITOLAK`; agunan bukan gate |
| **4** | Jadwal & Payment (Teller) | ❌ | Jadwal, bayar, alokasi, reversal, denda |
| **5** | Collection | ❌ | Layar JTO / DPD / PTP |
| **6** | Accounting (Pembukuan) | ❌ | Event → jurnal → GL (tanpa PDF) |
| **Kemudian** | Validasi field + multi-cabang | ⏸ | Hard-wajib; cabang tambahan |
| **Terakhir** | Audit / Laporan / KPI | ⏸ | Isi slot yang Segera hadir |

**Aturan:** satu phase selesai + smoke lulus → baru lanjut. Jangan campur phase. **Jangan code sebelum diminta.**

---

## Checklist cepat Phase 1 (nanti, saat coding)

- [ ] Monorepo Spring Boot + React (Ant Design) + PostgreSQL (Compose)
- [ ] Login mockup (session cookie); tanpa SSO / tanpa selector bahasa
- [ ] Seed Security Administrator (semua menu + semua HAK OTORISASI; tidak bisa nonaktif/hapus)
- [ ] User + checklist **menu** + checklist **HAK OTORISASI** (bukan RBAC)
- [ ] Seed satu pusat + produk / parameter / bank-kas
- [ ] Shell mockup + **Dashboard notebook kosong** (tanpa KPI; hook popup otor Phase 3)
- [ ] Menu sesuai blueprint §7; slot Laporan/dll = Segera hadir
- [ ] UI Bahasa Indonesia
- [ ] Smoke: SA aman; user tanpa menu X tidak bisa buka X; cabut hak diblok jika ada otor nyangkut (uji penuh Phase 3)

---

## Sidebar (ringkas — detail §7 blueprint)

```
Dashboard | Setting | Master | Teller | Proses Pinjam
  (Nasabah, Kredit, Dropping, Otorisasi←Inbox/Outbox, Agunan, Jadwal)
| Pembukuan | Collection | Laporan* | Notifikasi* | Bantuan* | Log*
```
\* = Segera hadir  
Setting / User: checklist menu **dan** HAK OTORISASI.

---

## Yang masuk MVP vs tidak (ringkas)

| Masuk MVP | Tidak / ditunda |
|-----------|-----------------|
| Nasabah Perorangan | Analisa kredit, Badan Usaha |
| Kredit flat + otorisasi dropping (**assignee + HAK**) | RBAC, maker–checker ketat / larangan self-authorize |
| Jadwal flat — JT clamp akhir bulan | Pukul maju ke bulan berikutnya jika hari tidak ada |
| Alokasi bayar **pokok → bunga → denda** | Arah lama denda → bunga → pokok |
| Agunan — **1 kredit : banyak agunan** (boleh nanti) | GPS; N:N multi-link agunan; agunan wajib sebelum drop |
| Jadwal flat, bayar (Teller), collection | **Fitur** Laporan, dashboard angka, PDF |
| Pembukuan COA/jurnal/GL | Audit Trail modul (paling akhir) |
| Satu pusat; Dashboard + popup otor | Multi-cabang |
| Validasi field longgar dulu | Hard-wajib field (nanti) |
| Slot menu Segera hadir | Fitur di balik slot itu |

---

## Keputusan kunci (ingat ini saja)

1. **Dropping** = nasabah + kredit + **pilih 1 tukang otor**.  
2. **HAK OTORISASI** ≠ menu (menu = lihat Inbox/Outbox).  
3. **Nasabah–kredit** = **1 nasabah : banyak kredit**.  
4. **Agunan** = wajib pilih **satu** kredit; **1 kredit : banyak agunan**; boleh nanti.  
5. **No. kontrak** `XXXX/KRD/YYYY` global per tahun — saat **Setuju** saja.  
6. **Setuju** = `ACTIVE` + jadwal. **Tolak** = `DITOLAK` (kunci; kredit draft baru).  
6a. **JT jadwal** = anniversary + clamp akhir bulan. **Alokasi** = pokok → bunga → denda.  
7. **Monorepo** + session cookie + Ant Design + **MotoKredit**.  
8. **Tanpa GPS**; foto upload biasa.  
9. **Jangan hard-wajibkan field** sampai fase validasi.  
10. Detail → `BLUEPRINT-SISTEM-KREDIT.md` **v0.13**.

---

## Salah arah / versi lama (jangan diikuti)

| ❌ Salah / usang | ✅ Yang benar (v0.13) |
|------------------|----------------------|
| Antrian otor = semua pemegang menu Otorisasi | Hanya **assignee** yang memutus; menu = Inbox/Outbox |
| Hak otor = punya menu Otorisasi | Hak = **HAK OTORISASI** (SA), terpisah dari menu |
| Tolak → kembali `DRAFT_INPUT` + ajukan ulang | Tolak → **`DITOLAK`** terminal; **buat kredit baru** |
| JT “pukul maju” jika hari tidak ada | **Clamp / pukul mundur** ke **akhir bulan** (§12.7 C) |
| Alokasi denda → bunga → pokok | **Pokok → bunga → denda** (lalu baris berikutnya) |
| Agunan wajib sebelum dropping | Dropping tanpa wajib agunan |
| N:N / tambah link agunan ke banyak kredit | **1 kredit : banyak agunan** |
| “1 nasabah = 1 kredit saja” | **1 nasabah : banyak kredit** |
| Phase 2 = Nasabah & Agunan bersama | Phase 2 = **Nasabah saja**; agunan di Phase 3 |
| Langsung ke menu operasional / KPI home | Landing **Dashboard** (+ popup otor Phase 3) |
| JWT / auth rumit | Session cookie |
| Hard-validasi semua field sekarang | Validasi longgar dulu |
| State `DROPPED` / `DISBURSED` | Langsung `ACTIVE` (Setuju) |
| Payment/GL di Phase 3 | Phase 4–6 |
| Bangun fitur Laporan / KPI sekarang | Slot Segera hadir; fitur ditunda |
| MD menu terpisah wajib | **Satu** blueprint tersegmentasi |
| PDF / chat / scaffold prematur sebagai sumber | Sumber = `.md` **v0.13** |
| Coding sudah jalan | Coding **belum** mulai |

---

## Modul vs phase (big picture)

```
Phase 1   Setting + Master + shell Dashboard + HAK OTORISASI (Foundation)
Phase 2   Proses Pinjam → Nasabah
Phase 3   Proses Pinjam → Kredit + Dropping + Otorisasi (assignee/popup/Inbox) + Agunan
Phase 4   Teller (Payment) + kelola Jadwal
Phase 5   Collection
Phase 6   Pembukuan
nanti     Validasi keras, multi-cabang
akhir     Isi Laporan / Log / KPI
```

---

## Catatan update

| Tanggal | Catatan |
|---------|---------|
| 2026-09-22 | File dibuat (v0.10). Coding belum. |
| 2026-09-22 | **Sync v0.11:** IA mockup, kardinalitas, Phase 2=Nasabah, stack session/AntD, Segera hadir, coding tetap belum. |
| 2026-09-23 | **Sync v0.12:** otorisasi = 1 assignee + HAK OTORISASI ≠ menu; popup/Inbox/Outbox; Tolak=`DITOLAK`+kredit baru; Setuju=`ACTIVE`; edit/ganti otor selama menunggu. Coding tetap belum. |
| 2026-09-23 | **Sync v0.13:** JT jadwal = anniversary + clamp akhir bulan; alokasi bayar catatan = pokok→bunga→denda. Coding tetap belum. |

*(Tambah baris di sini setiap phase selesai atau keputusan berubah.)*
