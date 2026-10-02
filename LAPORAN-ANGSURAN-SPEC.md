# Spek — Pelaporan / Laporan Angsuran

Dokumen lanjutan diskusi redesign. Status: **draft spek** (belum diimplementasi penuh).  
Tanggal diskusi: 2026-10-02 (lanjutan sesi Cursor).

---

## 1. Ringkasan arah

| Keputusan | Isi |
|-----------|-----|
| Bentuk UI | **Satu halaman** Laporan Angsuran — **tanpa tab JTO / Kolek** |
| Grain data | **1 baris = 1 angsuran** (bukan per kontrak) |
| Siapa masuk | Hanya angsuran yang sudah “masuk radar penagihan” (lihat §3) |
| Look & feel | Mirip tabel **Jadwal Angsuran**, tapi khusus yang sudah jatuh tempo / tunggak |
| Menu lama | `COLLECTION_JTO` / `COLLECTION_KOLEK` sudah digabung ke `LAPORAN_ANGSURAN` (V55); redirect `/collection/*` → `/pelaporan/angsuran` |

Alasan hapus tab terpisah: filter KOL + sort hari tunggak + status sudah cukup di dalam satu list; memisah JTO vs Kolek jadi redundant.

---

## 2. Kondisi sekarang (baseline kode)

Halaman saat ini: `frontend/src/pages/pelaporan/LaporanAngsuranPage.tsx`  
→ embed `CollectionJtoPage` + `CollectionKolekPage`.

| Tab | API | Grain | Default filter |
|-----|-----|-------|----------------|
| JTO | `GET /api/collection/jto` | Per baris `installment_schedules` | ACTIVE, `tgl_jto ≤ tanggal sistem`, status ≠ PAID |
| Kolek | `GET /api/collection/kolek` | Per kontrak | ACTIVE; agregat sisa P/B/denda; MAX hari tunggak; `kol_saat_ini` |

Sumber live: `installment_schedules` (bukan snapshot).  
Angka `hari_tunggak` / `denda` / `kol_saat_ini` diisi oleh EOD (`TunggakDendaKolService`).  
Snapshot historis sudah ada: `installment_eod_snapshots` (UI backdate belum).

---

## 3. Aturan inklusi baris (inti bisnis)

### Masuk laporan

- `DUE` — jatuh tempo, belum mulai / belum real tunggak
- `OVERDUE` — sudah tunggak (`hari_tunggak ≥ 1`)

### Tidak pernah masuk

- `BEFOREDUE` — belum jatuh tempo
- `PAID` — lunas

### Pending keputusan: `PARTIAL`

Di engine EOD, `PARTIAL` = sudah JT, ada bayar sebagian, **hari tunggak masih 0**.  
**Rekomendasi spek:** ikutkan `PARTIAL` (masih kewajiban belum lunas), dengan filter status.  
**Belum dikunci user** — konfirmasi sebelum implementasi.

Kontrak: default hanya `ACTIVE` (selaras perilaku JTO/Kolek sekarang).

---

## 4. Kolom tabel (usulan)

Mirip jadwal + identitas kontrak:

| Kolom | Sumber |
|-------|--------|
| No. Rekening | `loan_contracts.nomor_rekening_kredit` |
| No. Kontrak | `loan_contracts.nomor_kontrak` |
| Nama Debitur | `debitur.nama_lengkap` |
| No. Angsuran | `installment_schedules.no_angsuran` |
| Tgl JTO | `tgl_jatuh_tempo` |
| Status | `DUE` / `OVERDUE` / (`PARTIAL`) — label ID |
| Hari Tunggak | `hari_tunggak` (live / snapshot / proyeksi) |
| Pokok / Bunga / Total | nilai awal baris |
| Sisa Pokok / Sisa Bunga | sisa |
| Denda | `denda` |
| KOL | `kol_saat_ini` (live) atau `kol_saat_itu` (snapshot) |
| Saldo Berjalan (opsional) | `contract_balances.saldo_berjalan` |

---

## 5. Filter, sort, paging, export

### Filter (harus bisa “satu per satu”)

- **Tanggal laporan (as-of)** — default = tanggal sistem (§6)
- **KOL** — 1 / 2 / 3 / 4 / 5 (single atau multi; KOL = band **kontrak**)
- **Min. hari tunggak**
- **Status** — DUE / OVERDUE / (PARTIAL)
- **Rentang tgl JTO**
- **Cari** norek / no kontrak / nama (opsional fase 1)

Default buka: **semua** baris eligible (termasuk KOL 1 yang DUE hari itu), as-of = tanggal sistem.

### Sort

Minimal:

- Hari tunggak DESC (**usulan default**)
- KOL DESC
- Tgl JTO ASC
- No rekening + no angsuran

**Pending:** default sort final — hari tunggak DESC vs tgl JTO ASC.

### Paging UI

- Default **10** baris
- Opsi **25** / **100**
- Label: `Menampilkan 1–10 dari N · as-of DD/MM/YYYY`

### Export PDF & Excel

- Mengekspor **semua** baris yang lolos filter + as-of
- **Bukan** hanya halaman pagination aktif
- **Pending:** Excel+PDF sekaligus di fase 1, atau Excel dulu

### Ringkasan atas (opsional)

Total sisa P/B/denda, count per KOL — **pending** perlu/tidak di fase 1.

---

## 6. Tanggal as-of (live / backdate / future)

Kontrol tunggal: **Tanggal laporan (as-of)**.

### A) As-of = tanggal sistem → LIVE

Baca `installment_schedules` (+ join kontrak/debitur/balance).  
Ini sumber kebenaran operasional hari ini.

### B) As-of > tanggal sistem → FUTURE (proyeksi)

Simulasi **read-only**, asumsi **tidak ada pembayaran** antara D dan as-of:

1. Ambil state live saat ini
2. Untuk baris belum `PAID` dengan `tgl_jto ≤ asOf`:
   - proyek `hari_tunggak` / wadah libur pakai **mode JTO + kalender libur yang sama** (`TunggakDendaKolService` rules)
   - proyek `denda` pakai **mode denda + thresh kontrak** (akumulasi, bukan timpa)
   - refresh status → DUE / OVERDUE / PARTIAL
3. Proyek KOL dari MAX hari tunggak terbuka pada kontrak
4. Filter ulang: hanya status eligible di as-of

**Wajib badge UI:**  
`Proyeksi — asumsi tidak ada pembayaran hingga tanggal X`

Tidak menulis DB.

### C) As-of < tanggal sistem → BACKDATE

| Opsi | Cara | Catatan |
|------|------|---------|
| **C1 — Snapshot EOD (disarankan)** | Baca `installment_eod_snapshots` untuk `business_date = T` | Angka historis nyata setelah EOD T; field sudah include status, sisa, denda, hari tunggak, `kol_saat_itu` |
| C2 — Replay transaksi | Reconstruct dari pembayaran + aturan EOD | Berat, rawan selisih |
| C3 — Live “disaring” ke masa lalu | Potong JT setelah T dari live | **Salah** untuk sisa/denda/hari tunggak |

**Keputusan spek usulan:** pakai **C1**.

Detail masih perlu dikunci:

1. Snapshot = state **akhir EOD tanggal T** — OK sebagai “posisi akhir hari T”?
2. Jika tidak ada EOD di tanggal T:
   - **A)** error: *“Tidak ada data EOD untuk tanggal ini.”*
   - **B)** fallback snapshot terakhir `≤ T` + label *“data per …”*

Kode terkait: `SnapshotAngsuranService`, entity `InstallmentEodSnapshot` — komentar: *“UI preview backdate = menyusul.”*

---

## 7. KOL di list per-angsuran

- KOL adalah atribut **kontrak**, ditampilkan di setiap baris angsuran
- Filter “KOL = 3” = semua angsuran eligible milik kontrak dengan `kol_saat_ini = 3` (bukan band teoritis per baris)
- Live → `loan_contracts.kol_saat_ini`
- Backdate snapshot → `installment_eod_snapshots.kol_saat_itu`

---

## 8. API (usulan implementasi nanti)

Ganti / perpanjang surface collection:

```
GET /api/laporan/angsuran
  ?asOf=YYYY-MM-DD
  &kol=1,2,3
  &minHariTunggak=
  &status=DUE,OVERDUE,PARTIAL
  &tglJtoFrom=&tglJtoTo=
  &q=
  &sort=hariTunggak,desc
  &page=0&size=10

GET /api/laporan/angsuran/export.xlsx   (filter sama, tanpa page)
GET /api/laporan/angsuran/export.pdf
```

Permission: `LAPORAN_ANGSURAN`.

Mode response header / field:

- `mode`: `LIVE` | `SNAPSHOT` | `PROJECTION`
- `asOf`, `tanggalSistem`
- `totalElements`, `content[]`

Opsional: deprecate `GET /api/collection/jto` dan `/kolek` setelah UI baru live.

---

## 9. UI (usulan)

1. Hapus Tabs JTO/Kolek di `LaporanAngsuranPage`
2. Satu filter bar + DatePicker as-of + Table + paging
3. Tombol **Export Excel** / **Export PDF**
4. Alert mode (live / snapshot / proyeksi)
5. (Fase lanjut) klik baris → drill-down jadwal kontrak / link pembayaran

---

## 10. Checklist keputusan sebelum coding

- [ ] `PARTIAL` ikut atau tidak?
- [ ] Backdate C1 dikunci? Tanpa snapshot → error saja atau fallback ≤ T?
- [ ] Default sort: hari tunggak DESC atau tgl JTO ASC?
- [ ] Export fase 1: Excel saja / Excel+PDF?
- [ ] Ringkasan KPI atas tabel: ya / tidak?
- [ ] Future projection: OK jika beda tipis vs “EOD dijalankan tiap hari” selama aturan sama?

---

## 11. Out of scope (sengaja)

- Aksi collection (PTP, assignment collector) — menu PTP sudah di-drop (V26)
- Rewrite DB / seed — terpisah; lihat `DATABASE-BACKUP-RESTORE.md`
- Mengubah rumus EOD tunggak/denda/KOL — laporan hanya **baca** / **proyeksi read-only**

---

## 12. File terkait

| Area | Path |
|------|------|
| Halaman sekarang | `frontend/src/pages/pelaporan/LaporanAngsuranPage.tsx` |
| JTO UI | `frontend/src/pages/CollectionJtoPage.tsx` |
| Kolek UI | `frontend/src/pages/CollectionKolekPage.tsx` |
| API client | `frontend/src/api/collection.ts` |
| Backend JTO | `backend/.../collection/service/CollectionJtoService.java` |
| Backend Kolek | `backend/.../collection/service/CollectionKolekService.java` |
| EOD tunggak/denda/KOL | `backend/.../eod/service/TunggakDendaKolService.java` |
| Snapshot | `backend/.../eod/service/SnapshotAngsuranService.java` |
| Entity snapshot | `backend/.../eod/domain/InstallmentEodSnapshot.java` |
| Menu merge | `backend/.../db/migration/V55__pelaporan_and_eod_menus.sql` |
| Jadwal UI (referensi kolom) | `frontend/src/components/JadwalNotebookPreview.tsx` |
