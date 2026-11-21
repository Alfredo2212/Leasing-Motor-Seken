# PHASE 17.3 — Checklist package zip dari arsip

Sources: HQ §6; releases/patches/NOTES-FOR-CURSOR.md; README patches  
Prasyarat: 17.1  
Out of scope: tombol bump otomatis penuh dari HQ

| # | Item | Status | Bukti |
| --- | --- | --- | --- |
| 1 | UI Delta (pilih versi patch) + Full (pilih Y) | [x] | tab Package di `hq/frontend` |
| 2 | Init = Full + instruksi; loncat = Full bukan rantai delta | [x] | `FULL_INSTRUCTION` |
| 3 | Tidak git-diff live; baca arsip/staging | [x] | `HqPackageArchiveCatalog` |
| 4 | Catat `hq_package_requests`; wajib perusahaan | [x] | V5 + service |
| 5 | Delta zip: manifest+payload; skip `.env` | [x] | `HqZipSupport` + unit test |
| 6 | Full instruksi jangan timpa `.env` | [x] | smoke-17.3 [3] |

**Arsip lab:** letakkan `Xentrix-update-*.zip` / `Xentrix-full-*.zip` di `releases/patches/archive/` atau isi `staging/<ver>/`.

**Ditandatangani oleh smoke:** `scripts/smoke-17.3.sh`  
**Cek balik MD:** HQ §6; NOTES-FOR-CURSOR.md  
**Tanggal:** 2026-11-21
