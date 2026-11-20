# Blueprint — Xentrix HQ

> **Status:** Domain **v0.2** — lisensi issue + master perusahaan + anti-double BRANCH seat (UI dropdown); coding **paling akhir** (setelah EDGE + Cabang)  
> **Tanggal:** 20 November 2026  
> **Apa ini:** Tool **internal PT Xentrix** untuk generate / lacak kode lisensi (bukan aplikasi buyer)  
> **Nama produk:** **Xentrix HQ**  
> **Companion:** `BLUEPRINT-CORE-XENTRIX.md` · `BLUEPRINT-EDGE-XENTRIX.md` · `BLUEPRINT-CABANG-XENTRIX.md`  
> **Runtime hari ini:** `tools/license/issue-license.py` (CLI unlock CORE-style saja) — digantikan / dilapis oleh HQ saat coding

---

## 0. Keputusan terkunci (ringkas)

| No | Topik | Keputusan |
| --- | --- | --- |
| 1 | Audiens | **Internal only** (laptop/jaringan vendor). Bukan di-host publik untuk customer |
| 2 | Bentuk produk | **Web app kecil** di **monorepo** (bukan CLI-only; CLI lama boleh tetap untuk lab) |
| 3 | Auth | Login **sederhana**, akun **terpisah total** dari user CORE buyer |
| 4 | Audit | Wajib **audit / riwayat issue**: siapa, kapan, jenis, perusahaan, MID, seat (BRANCH), token meta |
| 5 | Jenis yang di-issue | **CORE** · **EDGE** · **BRANCH** (prefix tampilan / claim `kind`) |
| 6 | Hubungan ke buyer | Buyer paste kode di **Xentrix CORE** (`Pengaturan → Lisensi`). HQ **tidak** push ke PC customer (MVP) |
| 7 | Blacklist / revoke | **Tidak** di MVP — fungsi = **generate** + **pencatatan** |
| 8 | Master pelanggan | **Seadanya**: nama perusahaan + kontak/notes minimal |
| 9 | Urutan kerja | MD dilengkapi sekarang; **coding HQ setelah** coding+uji EDGE dan Cabang |
| 10 | Private key | Hanya di mesin HQ vendor — **tidak** ikut paket buyer |

---

## 1. Master perusahaan (MVP)

| Topik | Keputusan |
| --- | --- |
| Wajib pilih saat generate | **Ya** — operator selalu pilih / buat perusahaan dulu agar tahu siapa yang minta |
| Field minimal | Nama perusahaan; kontak / notes (opsional, seadanya) |
| MID | Tempel **kode permintaan** dari CORE (terikat PC); satu perusahaan boleh punya **satu atau lebih** MID di riwayat issue (catat per baris) |
| Hapus perusahaan | Soft / later — MVP cukup aktif + riwayat |

---

## 2. Token & jenis lisensi

### 2.1 Claim arah (signed payload)

Melanjutkan pola runtime v2 (`nbf`, `exp`, `nonce`, `mid`) + perluasan:

| Field | CORE | EDGE | BRANCH |
| --- | --- | --- | --- |
| `kind` | `CORE` | `EDGE` | `BRANCH` |
| `mid` | Kode mesin CORE | Sama (MID CORE) | Sama (MID CORE) |
| `seat` | — | — | Integer **≥ 2** (= `kode_cabang` target `002`, `003`, …) |
| `nbf` / `exp` | Jendela **1 jam** (WIB) | Sama | Sama |
| `nonce` | Unik per issue | Unik per issue | Unik per issue |

Prefix UI / copy-paste buyer: arah `CORE-…` / `EDGE-…` / `BRANCH-…` (format exact string menyusul coding; verifikasi di CORE membaca `kind`).

### 2.2 Jendela & regenerate

| Topik | Keputusan |
| --- | --- |
| Masa berlaku token | **1 jam** sejak issue (sama arah CLI sekarang) |
| Kedaluwarsa / buyer lambat | HQ **Generate lagi** (nonce + nbf/exp baru) |
| Blacklist | **Tidak ada** |

### 2.3 CORE & EDGE — generate longgar

| Topik | Keputusan |
| --- | --- |
| Berapa kali issue | **Boleh banyak** untuk MID yang sama |
| Ikat PC | Hanya PC dengan `mid` cocok yang bisa redeem |
| Redeem di CORE | Aktif **sekali** per jenis (sudah UNLOCKED / EDGE aktif → token tambahan = no-op / “sudah aktif”, bukan error keras wajib) |
| Anti-double HQ | **Pencatatan riwayat** (bukan hard-block issue ke-2) |

### 2.4 BRANCH — ketat per seat

Selaras Cabang: satu redeem sukses = **+1 slot** Master Cabang; nonaktif ≠ refund.

| Topik | Keputusan |
| --- | --- |
| Arti `seat` | `seat=2` → lisensi untuk cabang **`002`**; `seat=3` → **`003`**; dst. |
| Redeem CORE | Hanya sukses jika `seat` = **slot berikutnya** yang akan terbit (belum ada slot itu). Contoh: hanya `001` → terima `seat=2`; sudah ada `002` → tolak `seat=2`, terima `seat=3` |
| Token `seat=3` sebelum `002` di-redeem | Boleh **sudah di-generate** di HQ; di PC **menunggu** sampai `002` ada, baru redeem `003` lolos |
| Nonaktif `002` | Seat 2 tetap terpakai; lanjut `seat=3` (bukan terbitkan ulang `002` sebagai seat baru) |

---

## 3. UI generate — BRANCH dropdown seat (pixel)

```text
Plg awal (belum pernah generate BRANCH untuk MID/perusahaan konteks):
  Dropdown seat:  [ 002 ]   ← merah = belum pernah di-generate

Setelah Generate seat 002 sukses:
  Dropdown seat:  [ 002 ]   ← hijau = sudah pernah di-generate (≥1 kali)
                  [ 003 ]   ← merah = kandidat berikutnya (belum generate)

Setelah Generate 003:
  002 hijau · 003 hijau · 004 merah muncul
  … dst
```

| Topik | Keputusan |
| --- | --- |
| Warna | **Merah** = seat itu **belum pernah** di-generate di HQ · **Hijau** = **sudah ≥1** issue untuk seat itu |
| Bukan artinya | Warna **bukan** status redeem di PC buyer (HQ tidak tahu redeem MVP) |
| Seat berikutnya | **Otomatis** muncul setelah seat sebelumnya pernah di-generate (awal hanya `002`) |
| Regenerate seat hijau | **Boleh** pilih `002` hijau lagi → issue token baru; **tambah baris riwayat** (bukan timpa baris lama) |
| Override loncat seat | **Tidak** — tidak bisa generate `004` sebelum `003` pernah di-generate di HQ |

Alur layar generate (hari-1):

1. Login HQ  
2. Pilih / buat **perusahaan**  
3. Tempel **kode permintaan (MID)** dari CORE  
4. Pilih **jenis**: CORE \| EDGE \| BRANCH  
5. Jika BRANCH → pilih **seat** di dropdown (warna merah/hijau)  
6. **Generate** → tampilkan token (copy) + catat riwayat + audit  

---

## 4. Riwayat & export (MVP)

| Topik | Keputusan |
| --- | --- |
| List riwayat | Filter: perusahaan, jenis, tanggal (± MID / seat) |
| Isi baris | Perusahaan, jenis, MID, seat (BRANCH), waktu issue, issuer (user HQ), notes opsional; **jangan** wajib simpan private key |
| Export | MVP **simple tapi jelas** — CSV atau Excel satu sheet (ikut filter aktif) |
| Laporan penjualan | Cukup export + filter; bukan dashboard KPI di MVP |

---

## 5. Skema data (arah, bukan DDL final)

| Entitas | Isi minimal |
| --- | --- |
| `hq_users` | Login internal |
| `hq_companies` | Nama, kontak/notes |
| `hq_license_issues` | company_id, kind, mid, seat (nullable), nonce (atau hash), nbf, exp, issued_at, issued_by, notes |
| Audit | Boleh = baris issue + field issuer; atau tabel audit terpisah later |

Unique keras di DB: **bukan** “satu CORE per MID”. Unik praktis: `nonce` unik. Indeks untuk query: (company, kind, mid, seat).

---

## 6. Dampak ke CORE / Cabang (saat coding bersama)

| Area | Efek |
| --- | --- |
| Verifier token | Baca `kind`; jalur CORE / EDGE / BRANCH terpisah |
| Tab Lisensi | Sudah CORE \| EDGE \| BRANCH — redeem BRANCH cek `seat` = next slot |
| Cabang §0 | Tetap: redeem sukses → +1 slot kode auto; HQ `seat` harus selaras nomor yang akan terbit |
| `tools/license` | Diganti atau dipanggil dari service HQ; private key hanya HQ |

---

## 7. Open / later (non-blocker domain v0.2)

- Stack exact (Spring Boot + React di folder `hq/` vs app tipis lain) — default arah **selaras monorepo** saat coding  
- Apakah satu perusahaan = satu MID “aktif” di UI ringkas (multi-MID = banyak baris riwayat) — detail UX tipis  
- Format string token ber-prefix exact + migrasi dari token v2 tanpa `kind`  
- **Package zip** (antrian spek aktif): (1) delta version X→Y · (2) full ke version Y · (3) init paket perusahaan baru — lihat `releases/patches/NOTES-FOR-CURSOR.md` (proses manual hari ini; generator HQ belum ada)  
- Hosting HQ (LAN vendor only)

---

## 8. Urutan kerja

1. MD HQ **v0.2** (dokumen ini) — lisensi  
2. (Opsional) MD fitur **package zip** di HQ / companion  
3. Coding EDGE → Cabang → **HQ**  

---

## 100. Riwayat versi

| Ver | Tanggal | Ringkas |
| --- | --- | --- |
| 0.1 | 2026-11-17 | Stub: nama Xentrix HQ; issue CORE/EDGE/BRANCH; audit + DB tracking internal |
| 0.2 | 2026-11-20 | Web app monorepo; master perusahaan seadanya; tanpa blacklist; CORE/EDGE generate longgar; BRANCH `seat` ketat + dropdown merah/hijau + seat berikutnya otomatis; token 1 jam + regenerate = baris baru; export MVP; claim `kind`/`seat` |
