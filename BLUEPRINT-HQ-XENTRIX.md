# Blueprint — Xentrix HQ

> **Status:** Domain **v0.3** — lisensi issue (v0.2) + **package zip** (delta / full); coding **paling akhir** (setelah EDGE + Cabang)  
> **Tanggal:** 20 November 2026  
> **Apa ini:** Tool **internal PT Xentrix** untuk generate / lacak kode lisensi **dan** paket update/install (bukan aplikasi buyer)  
> **Nama produk:** **Xentrix HQ**  
> **Companion:** `BLUEPRINT-CORE-XENTRIX.md` · `BLUEPRINT-EDGE-XENTRIX.md` · `BLUEPRINT-CABANG-XENTRIX.md`  
> **Playbook coding:** `PLAYBOOK-IMPLEMENTASI-XENTRIX.md` (Section 17 — paling akhir setelah EDGE + Cabang)  
> **Patch proses hari ini:** `releases/patches/NOTES-FOR-CURSOR.md` · `releases/patches/README.md` · `scripts/package-prod.sh`  
> **Runtime lisensi hari ini:** `tools/license/issue-license.py` — digantikan / dilapis oleh HQ saat coding

---

## 0. Keputusan terkunci (ringkas)

| No | Topik | Keputusan |
| --- | --- | --- |
| 1 | Audiens | **Internal only** (laptop/jaringan vendor). Bukan di-host publik untuk customer |
| 2 | Bentuk produk | **Web app kecil** di **monorepo** (bukan CLI-only; CLI lama boleh tetap untuk lab) |
| 3 | Auth | Login **sederhana**, akun **terpisah total** dari user CORE buyer |
| 4 | Audit | Wajib **audit / riwayat**: lisensi **dan** request package zip |
| 5 | Jenis lisensi | **CORE** · **EDGE** · **BRANCH** (prefix tampilan / claim `kind`) |
| 6 | Hubungan ke buyer | Buyer paste lisensi di CORE; terima zip manual. HQ **tidak** push ke PC customer (MVP) |
| 7 | Blacklist / revoke | **Tidak** di MVP — generate + pencatatan |
| 8 | Master pelanggan | **Seadanya**: nama + kontak/notes; **wajib** pilih perusahaan saat issue lisensi **dan** request package |
| 9 | Package zip | **Dua jenis** hari-1: **Delta** (pilih versi patch) · **Full** (pilih versi Y). Init perusahaan baru = **Full** + instruksi/`Xentrix-init.bat` — **bukan** jenis ketiga |
| 10 | Urutan kerja | Coding HQ **setelah** coding+uji EDGE dan Cabang |
| 11 | Private key | Hanya di mesin HQ vendor — **tidak** ikut paket buyer |

---

## 1. Master perusahaan (MVP)

| Topik | Keputusan |
| --- | --- |
| Wajib pilih saat generate lisensi | **Ya** |
| Wajib pilih saat request package | **Ya** |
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

Alur layar generate lisensi (hari-1):

1. Login HQ  
2. Pilih / buat **perusahaan**  
3. Tempel **kode permintaan (MID)** dari CORE  
4. Pilih **jenis**: CORE \| EDGE \| BRANCH  
5. Jika BRANCH → pilih **seat** di dropdown (warna merah/hijau)  
6. **Generate** → tampilkan token (copy) + catat riwayat + audit  

---

## 4. Riwayat & export lisensi (MVP)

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
| `hq_package_requests` | company_id, kind (`DELTA` \| `FULL`), version_label (To), from_version (opsional; Update From→To), issued_at, issued_by, notes, path/nama artefak zip (opsional) |
| `hq_package_archives` | (arah) katalog arsip tersedia: jenis, version_label, `from` tertanam (delta), lokasi file di mesin HQ |
| Audit | Boleh = baris issue/request + issuer; atau tabel audit terpisah later |

Unique praktis lisensi: `nonce` unik. Indeks: (company, kind, mid, seat). Package: indeks (company, kind, version_label, issued_at).

---

## 6. Package zip — terkunci v0.3

Referensi proses manual: `releases/patches/NOTES-FOR-CURSOR.md`, `releases/patches/README.md`, `scripts/package-prod.sh`.  
**Generator live git-diff di tiap request HQ = tidak.** Diff/docs dibuat **sekali saat bump versi**; HQ hanya **memilih arsip → zip/unduh + catat DB**.

### 6.1 Dua jenis saja (hari-1)

| Jenis | UI operator | Artefak | Buyer |
| --- | --- | --- | --- |
| **Update (From→To)** | Perusahaan + **From** + **To** | Server resolve: satu tangga cocok manifest → **Delta**; loncat → **satu Full @ To** (bukan rantai delta) | Delta: `Xentrix-update.bat` · Loncat Full: `Xentrix-init.bat` |
| **Full** | Perusahaan + **pilih versi Y** | Zip full @ Y dari arsip/build | Pasang baru / repair → `Xentrix-init.bat` (jangan timpa `.env` bila overlay) |

**Bukan jenis ketiga:** “Init perusahaan baru” = pakai **Full** + instruksi init. Jangan tombol/SKU terpisah di MVP. Unduhan Full ke buyer tetap **`Xentrix.zip`** (label From→To di UI/riwayat/instruksi, bukan nama file).

### 6.2 Update From→To — detail

| Topik | Keputusan |
| --- | --- |
| Pilihan UI | **From** (versi buyer sekarang) + **To** (tujuan) dari katalog arsip |
| Resolve otomatis | Jika ada Delta `to` dengan `manifest.from` berisi From → unduh **Delta**; selain itu (loncat) → **Full @ To** bila arsip full ada |
| `from` di artefak Delta | Tetap dari `manifest.json` arsip saat bump — operator tidak mengarang payload |
| Contoh satu tangga | Buyer `1.0.8` → To `1.0.9` → satu zip `Xentrix-update-1.0.9.zip` |
| Contoh loncat | Buyer `1.0.8` → To `1.0.12` → **satu** zip Full (`Xentrix.zip`); **jangan** rantai 09…12 |
| Riwayat DB | Simpan `from_version` + `version_label` (To) + kind ter-resolve (`DELTA`/`FULL`) |
| Isi zip Delta | Selaras README patch: `manifest.json` + `payload/` (tanpa `.env` / `installers/`) + bat + `Update-Server.ps1` |

### 6.3 Full — detail

| Topik | Keputusan |
| --- | --- |
| Kapan | Perusahaan baru; instalasi rusak; atau operator sengaja kirim full. Loncat versi biasanya lewat **Update From→To** (resolve ke Full), atau Full langsung |
| Pilihan UI | Perusahaan + versi **Y** yang ada full-arsip / bisa di-package |
| Init vs repair | **Satu** jenis zip Full; beda = instruksi / bat di sisi buyer (`Xentrix-init.bat` vs prosedur overlay). Apply **tidak** menimpa `.env` / data |
| Sumber | Arah: hasil `package-prod` / snapshot full per versi Y disimpan di arsip HQ (sama prinsip: buat saat rilis, bukan diff tiap request) |

### 6.4 Saat bump versi (di luar request buyer)

Wajib (selaras NOTES / rule Cursor):

1. Naikkan `VERSION` + `app.version`  
2. **Sekali** buat patch berurutan prev→new (git diff tag/versi → `payload/` + docs/manifest)  
3. Simpan arsip **permanen** (jangan hapus patch lama)  
4. (Disarankan) simpan juga **full snapshot @ new** untuk tombol Full  
5. Katalog arsip HQ mengenali versi baru (delta + full)

### 6.5 UI request package (hari-1)

1. Login HQ  
2. Pilih **perusahaan** (wajib)  
3. Pilih jenis: **Update (From→To)** \| **Full**  
4. Update → dropdown **From** + **To** (preview Delta vs Full) · Full → dropdown **versi Y**  
5. Generate / unduh zip (satu artefak; Full = `Xentrix.zip`)  
6. Catat `hq_package_requests` (perusahaan, kind ter-resolve, from, to, siapa, kapan)

### 6.6 Riwayat package

| Topik | Keputusan |
| --- | --- |
| DB | Wajib — jelas arsip/request mana saja per perusahaan |
| Filter | Perusahaan, jenis (DELTA/FULL), versi, tanggal, issuer |
| Export | Boleh ikut pola export sederhana (later OK jika lisensi dulu) |

---

## 7. Dampak ke CORE / Cabang / releases (saat coding)

| Area | Efek |
| --- | --- |
| Verifier token | Baca `kind`; jalur CORE / EDGE / BRANCH terpisah |
| Tab Lisensi | Redeem BRANCH cek `seat` = next slot |
| Cabang §0 | Redeem sukses → +1 slot; HQ `seat` selaras nomor terbit |
| `tools/license` | Dilapis service HQ; private key hanya HQ |
| `releases/patches` | Tetap sumber kebenaran struktur patch; HQ membaca arsip, bukan mengganti kontrak buyer update.bat |

---

## 8. Open / later (non-blocker v0.3)

- Stack exact (folder `hq/` Spring+React vs tipis) — default **selaras monorepo**  
- Format string token ber-prefix exact + migrasi token v2 tanpa `kind`  
- Nama file zip exact (`Xentrix-update-1.0.5.zip` dll.) — ikut README kecuali diubah saat coding  
- Hosting HQ (LAN vendor only)  
- Otomasi penuh “bump → tulis arsip” dari satu tombol HQ (boleh tetap checklist Cursor + skrip dulu)

---

## 9. Urutan kerja

1. MD HQ **v0.2** lisensi + **v0.3** package (dokumen ini)  
2. Coding EDGE → Cabang → **HQ** (lisensi + package dari arsip)

---

## 100. Riwayat versi

| Ver | Tanggal | Ringkas |
| --- | --- | --- |
| 0.1 | 2026-11-17 | Stub: nama Xentrix HQ; issue CORE/EDGE/BRANCH; audit + DB tracking internal |
| 0.2 | 2026-11-20 | Web app monorepo; master perusahaan seadanya; tanpa blacklist; CORE/EDGE generate longgar; BRANCH `seat` ketat + dropdown merah/hijau; token 1 jam + regenerate = baris baru; export MVP; claim `kind`/`seat` |
| 0.3 | 2026-11-20 | **Package zip:** Delta (pilih versi patch saja, `from` di manifest arsip) + Full (versi Y); init = Full+instruksi; loncat = Full bukan rantai; arsip dibuat saat bump (bukan git-diff tiap request); wajib perusahaan; riwayat request di DB; hari-1 dua jenis |
