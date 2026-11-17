# Patch pembaruan Xentrix (berurutan)

Update rutin memakai **`Xentrix-update.bat`**, bukan `Xentrix-init.bat`.

Loncat versi (mis. 1.0.4 → 1.0.6) = **paket penuh** + init. Patch di folder ini hanya **satu langkah** (`from` → `to`).

## Struktur zip yang dikirim ke buyer

```text
updates/1.0.6/                 ← extract ke C:\Xentrix\updates\1.0.6\
  manifest.json
  payload/                     ← hanya file yang berubah vs versi from
    backend/...
    frontend/...
    ...
  Xentrix-update.bat           ← cadangan (jika belum ada di C:\Xentrix)
  scripts/
    Update-Server.ps1
```

Atau extract folder patch di mana saja, lalu double-click `Xentrix-update.bat` di dalamnya (target install: folder bat / induk / `C:\Xentrix`).

## manifest.json

```json
{
  "from": ["1.0.5"],
  "to": "1.0.6",
  "notes": "Perbaikan …"
}
```

- `from`: versi yang **wajib** terpasang sekarang (biasanya satu nilai).
- `to`: versi setelah sukses.
- Samakan string dengan isi `VERSION` di PC buyer (`1.0.5`, bukan `v1.0.5`).

## Yang tidak boleh masuk payload

- `.env`
- `installers/`
- volume Docker / data upload

Skrip update **menolak** menimpa `.env` dan `installers\` meski ada di payload.

## Alur buyer

1. Extract patch ke `C:\Xentrix\updates\<to>\` (disarankan).
2. Double-click **`C:\Xentrix\Xentrix-update.bat`** (atau bat di dalam folder patch).
3. Tunggu rebuild Docker.
4. Jika sukses: folder patch di `updates\<to>\` **dihapus otomatis**. Jika gagal: folder tetap ada.

## Membuat patch (manual / HQ)

1. Salin `_template/` → `updates-staging/1.0.6/` (atau nama `to`).
2. Edit `manifest.json` (`from` / `to`).
3. Masukkan **hanya file yang berubah** ke `payload/` dengan path relatif sama seperti di `C:\Xentrix\` (contoh `payload/backend/src/...`).
4. Sertakan `Xentrix-update.bat` + `scripts/Update-Server.ps1` dari kerangka `Xentrix/` di repo.
5. Zip **isi** folder (hindari `__MACOSX` / `.DS_Store` di Mac).

Contoh zip di macOS:

```bash
cd updates-staging/1.0.6
zip -r ../../Xentrix-update-1.0.6.zip . -x "*.DS_Store" -x "**/.DS_Store" -x "__MACOSX/*"
```
