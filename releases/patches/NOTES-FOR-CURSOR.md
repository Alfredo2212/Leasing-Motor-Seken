# Notes for Cursor — version bump & patch ladder

Pakai file ini setiap kali user bilang **naik versi**, **release**, **patch**, atau **Xentrix-update**.

## Tujuan

1. Tiap rilis menghasilkan **satu patch berurutan** (`prev → new`).
2. Arsip patch **tetap lengkap** supaya buyer yang stuck di versi lama bisa naik bertahap:
   - stuck `1.0.4` → kasih patch `1.0.5`, lalu `1.0.6`
3. Loncat jauh tanpa rantai = **full package** + `Xentrix-init.bat` (bukan pengganti arsip patch).

## Skeleton folder rilis (contoh ke 1.0.6)

```text
releases/patches/
  _template/                          ← jangan timpa; selalu copy
  archive/                            ← simpan zip / folder jadi (opsional di git / di HQ)
    Xentrix-update-1.0.5.zip          ← from 1.0.4 → 1.0.5
    Xentrix-update-1.0.6.zip          ← from 1.0.5 → 1.0.6
  staging/
    1.0.6/
      manifest.json
      payload/
      Xentrix-update.bat
      scripts/Update-Server.ps1
```

`staging/` boleh di-gitignore isinya yang besar; yang penting prosesnya diikuti. Zip final boleh hanya disimpan di mesin HQ.

## Checklist Cursor (salin & centang di chat)

Saat diminta bump ke `X.Y.Z` (contoh `1.0.6`), prev = versi di `VERSION` / `app.version` sekarang (contoh `1.0.5`):

- [ ] Baca `VERSION` + `app.version` — pastikan sama sebelum & sesudah bump
- [ ] Set keduanya ke versi **baru**
- [ ] Copy `releases/patches/_template/` → `releases/patches/staging/<to>/`
- [ ] `manifest.json`: `"from": ["<prev>"]`, `"to": "<to>"`
- [ ] Isi `payload/` dari hasil `./scripts/package-prod.sh`: `app/backend/app.jar` (jar tipis, kelas aplikasi) + `app/web/dist/`. Bukan sumber Java/frontend. `app/backend/lib/` + `app/backend/Dockerfile` wajib pada Delta pertama ke jar tipis, dan lagi hanya jika dependency atau cara start berubah. `images/*.tar` hanya jika runtime berubah.
- [ ] Pastikan bat + `Update-Server.ps1` ikut di staging (dari template / `Xentrix/`)
- [ ] Ingatkan user: **zip** staging (tanpa `__MACOSX`) dan **simpan arsip** patch prev→new di HQ
- [ ] Ingatkan: buyer stuck di versi lebih lama butuh **semua** patch di antaranya (bukan hanya patch terakhir)
- [ ] Jangan sarankan `Xentrix-init.bat` untuk update berurutan

## Packaging ke buyer yang stuck

| Situasi buyer | Kirim |
| --- | --- |
| `1.0.5`, mau `1.0.6` | 1 zip: update `1.0.6` |
| `1.0.4`, mau `1.0.6` | 2 zip berurutan: `1.0.5` lalu `1.0.6` (masing-masing `Xentrix-update.bat`) |
| Sangat ketinggalan / rusak | Full `package-prod` + unduh HQ sebagai `Xentrix.zip` + `Xentrix-init.bat` |

**Full (init / loncat / repair):** arsip disk = `Xentrix-full-{ver}.zip` (root folder `Xentrix/` di dalam zip). Unduhan HQ = **`Xentrix.zip`**. Buyer extract ke `C:\` (OK to all replace). `.env` tidak di zip. `installers/` (WSL + Docker) **ikut** supaya init pertama lengkap. Lalu `Xentrix-init.bat`. Update rutin = Delta, bukan Full.

Instruksi buyer per zip **Delta**:

1. Extract ke `C:\Xentrix\updates\<to>\`
2. Jalankan `C:\Xentrix\Xentrix-update.bat` (atau bat di folder patch)
3. Tunggu sukses → folder patch terhapus → baru extract zip berikutnya bila rantai

## Generator otomatis

**Belum ada.** Diff payload masih manual / HQ. Jangan bilang “otomatis tercreate” hanya karena nomor versi diganti.

Kalau user minta generator: skrip terpisah (git diff tag/versi → `payload/`) — buat hanya jika diminta eksplisit.

## Referensi

- Cara apply & zip: `releases/patches/README.md`
- Rule Cursor: `.cursor/rules/xentrix-version-patches.mdc`
- Apply di Windows: `Xentrix/scripts/Update-Server.ps1`
